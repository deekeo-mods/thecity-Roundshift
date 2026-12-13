package roundshift;

import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import net.minecraft.ChatFormatting;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeMap;

/**
 * 0.4.1(D 12-12): /roundshift check — 깔린 모든 총 × 그 총에 끼울 수 있는 모든 탄의 수치를 계산해서
 * 게임 폴더 roundshift-check.csv(엑셀로 열림)에 쓰고, 이상한 값만 채팅에 보여 줌. 게임 안에서 직접 쏴 볼 것을 줄이려고 만듦.
 * 계산은 휠 수치와 같은 방법(RoundData.preview = TaCZ 부착물 계산에 탄 수치를 넣은 값)
 */
public final class CheckCommand {
    private CheckCommand() {}

    /** 피해가 원래 작게 설계된 종류(유탄 효과용) */
    private static final Set<String> LOW = Set.of("tear_gas", "smoke", "decoy", "flare");

    public static void init() {
        NeoForge.EVENT_BUS.addListener(RegisterCommandsEvent.class, e -> e.getDispatcher().register(
                Commands.literal("roundshift").requires(s -> s.hasPermission(2))
                        .then(Commands.literal("check").executes(c -> run(c.getSource())))));
    }

    private static int run(CommandSourceStack src) {
        List<String> rows = new ArrayList<>(), problems = new ArrayList<>();
        rows.add("총,구경,탄,종류,한 알 피해,펠릿,한 번 쏠 때 전체,기본 탄 대비,방어 무시,관통,헤드샷,폭발 피해,폭발 반경,문제");
        int guns = 0, combos = 0, noVariant = 0;
        TreeMap<String, ResourceLocation> sorted = new TreeMap<>();
        for (var en : TimelessAPI.getAllCommonGunIndex()) sorted.put(en.getKey().toString(), en.getKey());
        for (ResourceLocation gid : sorted.values()) {
            ItemStack gun;
            try { gun = GunItemBuilder.create().setId(gid).build(); } catch (RuntimeException e) { problems.add(gid + ": 총을 못 만듦"); continue; }
            guns++;
            List<ResourceLocation> opts = RoundData.options(gun);
            if (opts.isEmpty()) { noVariant++; continue; }
            RoundData.Caliber cal = RoundData.caliber(gun);
            double[] base = RoundData.preview(gun, opts.get(0));
            double baseTotal = base == null ? -1 : base[0] * base[4];
            for (ResourceLocation a : opts) {
                combos++;
                double[] st = RoundData.preview(gun, a);
                Variants.V info = RoundData.variantInfo(a);
                String kindId = info == null ? "기본" : info.kind();
                RoundData.Kind k = info == null ? null : RoundData.kind(info.kind());
                List<String> bad = new ArrayList<>();
                double total = -1, ratio = -1;
                if (st == null) bad.add("계산 실패");
                else {
                    total = st[0] * st[4];
                    ratio = baseTotal > 0 ? total / baseTotal : -1;
                    boolean low = LOW.contains(kindId);
                    if (total <= 0 && !low) bad.add("피해 0");
                    if (info != null && ratio > 2.5) bad.add(String.format(Locale.ROOT, "피해 너무 큼(x%.2f)", ratio));
                    if (info != null && !low && ratio >= 0 && ratio < 0.3 && !hasExplosion(k)) bad.add(String.format(Locale.ROOT, "피해 너무 작음(x%.2f)", ratio));
                    if (hasExplosion(k) && st[5] < 0) bad.add("폭발이 안 켜짐");
                    // 0.6.1(D 12-13): 고폭을 일부러 올려서(50 → 75) 고정 기준 60에 걸림 → 기본 탄 폭발보다 2배 넘게 클 때만(기본 탄이 안 터지면 60)
                    double baseX = base == null ? -1 : base[5];
                    if (st[5] > 60 && (baseX <= 0 || st[5] > baseX * 2))
                        bad.add(String.format(Locale.ROOT, "폭발 피해 큼(%.0f, 기본 %.0f)", st[5], Math.max(0, baseX)));
                    if (k != null && k.bulletAmount() != null && k.bulletAmount() > 0 && (int) st[4] != k.bulletAmount()) bad.add("펠릿 수 다름");
                }
                String prob = String.join(" / ", bad);
                if (!bad.isEmpty()) problems.add(gid + " + " + a.getPath() + ": " + prob);
                rows.add(String.join(",", csv(gid.toString()), csv(cal == null ? "" : cal.id()), csv(a.toString()), csv(kindId),
                        st == null ? "" : f(st[0]), st == null ? "" : String.valueOf((int) st[4]), total < 0 ? "" : f(total), ratio < 0 ? "" : f(ratio),
                        st == null ? "" : Math.round(st[1] * 100) + "%", st == null ? "" : String.valueOf((int) st[2]), st == null ? "" : f(st[3]),
                        st == null || st[5] < 0 ? "" : f(st[5]), st == null || st[5] < 0 ? "" : f(st[6]), csv(prob)));
            }
        }
        Path out = net.neoforged.fml.loading.FMLPaths.GAMEDIR.get().resolve("roundshift-check.csv");
        try {
            Files.write(out, ("﻿" + String.join("\r\n", rows) + "\r\n").getBytes(StandardCharsets.UTF_8));
        } catch (Exception e) {
            src.sendFailure(Component.literal("[Roundshift] 파일 쓰기 실패: " + e));
        }
        final int g = guns, c = combos, nv = noVariant, pr = problems.size();
        src.sendSuccess(() -> Component.literal("[Roundshift] 총 " + g + "개(변형탄 없는 총 " + nv + ") · 탄 조합 " + c + "개 · 문제 " + pr + "개 → " + out.getFileName()), false);
        for (int i = 0; i < Math.min(10, problems.size()); i++) {
            String line = problems.get(i);
            src.sendSuccess(() -> Component.literal(" - " + line).withStyle(ChatFormatting.YELLOW), false);
        }
        if (problems.size() > 10) src.sendSuccess(() -> Component.literal(" … 나머지는 파일에").withStyle(ChatFormatting.GRAY), false);
        for (String p : problems) Roundshift.LOG.info("[roundshift] check: {}", p);
        return problems.size();
    }

    private static boolean hasExplosion(RoundData.Kind k) {
        if (k == null || k.modifiers() == null || !k.modifiers().has("explosion")) return false;
        var x = k.modifiers().getAsJsonObject("explosion");
        return x.has("explode") && x.get("explode").getAsBoolean();
    }

    private static String f(double v) {
        return String.format(Locale.ROOT, "%.2f", v);
    }

    private static String csv(String s) {
        return s.contains(",") || s.contains("\"") ? "\"" + s.replace("\"", "\"\"") + "\"" : s;
    }
}
