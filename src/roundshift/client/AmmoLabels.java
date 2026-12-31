package roundshift.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.IItemDecorator;
import net.neoforged.neoforge.client.event.RegisterItemDecorationsEvent;
import roundshift.RoundConfig;
import roundshift.RoundData;
import roundshift.Roundshift;

/**
 * 0.7.1 (D 12-21): 탄 이름표를 그림에 박지 않고 게임이 아이콘 위쪽에 작은 글씨로 씀.
 * 예전엔 이름표가 그림 아래쪽이라 개수 숫자(오른쪽 아래)와 겹쳐 안 보였음.
 * 변형탄 = "구경 종류"(종류는 종류 색), 기본 탄 = "구경"만. 칸 폭(16)에 안 들어가면 글씨를 더 작게(구경은 늘 원래 이름, 12-21 D).
 */
public final class AmmoLabels {
    private AmmoLabels() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterItemDecorationsEvent.class, e -> {
            IItemDecorator variant = (g, font, stack, x, y) -> {
                if (stack.getItem() instanceof Roundshift.AmmoVariantItem it)
                    draw(g, font, x, y, it.v.caliber(), it.v.kind());
                return false;
            };
            Roundshift.VARIANTS.values().forEach(h -> e.register(h.get(), variant));
            e.register(com.tacz.guns.init.ModItems.AMMO.get(), (g, font, stack, x, y) -> {
                ResourceLocation id = stack.getItem() instanceof com.tacz.guns.api.item.IAmmo a ? a.getAmmoId(stack) : null;
                String cal = RoundData.baseCaliber(id);
                // 우리 그림을 쓸 때만(새 구경 탄은 늘 우리 그림, TaCZ 기본 탄은 설정 base_ammo_icons가 켜져 있을 때)
                if (cal != null && (Roundshift.ID.equals(id.getNamespace()) || RoundConfig.baseAmmoIcons()))
                    draw(g, font, x, y, cal, null);
                return false;
            });
            // 0.7.7: 변형탄이 든 탄창(TaCZ: Magazines)에 종류 이름표
            net.minecraft.core.registries.BuiltInRegistries.ITEM.getOptional(ResourceLocation.fromNamespaceAndPath(roundshift.MagazinesBridge.MOD, "magazine"))
                    .ifPresent(i -> e.register(i, (g, font, stack, x, y) -> { magazine(g, stack, x, y); return false; }));
        });
    }

    /** 0.7.7: 탄창 그림 위에 든 변형탄의 종류(기본 탄이면 안 씀) */
    public static void magazine(GuiGraphics g, net.minecraft.world.item.ItemStack mag, int x, int y) {
        roundshift.Variants.V v = roundshift.MagazinesBridge.loadedVariant(mag);
        if (v != null) draw(g, Minecraft.getInstance().font, x, y, "", v.kind());
    }

    private static void draw(GuiGraphics g, Font font, int x, int y, String cal, String kind) {
        String[] c = LabelData.CAL.get(cal);
        Object[] k = kind == null ? null : LabelData.KIND.get(kind);
        if (c == null && k == null) return;
        String calTag = c == null ? "" : c[0];
        String kindTag = k == null ? "" : (String) k[0];
        int kindCol = k == null ? 0xFFFFFF : (Integer) k[1];

        // 글씨 크기: 화면 픽셀에 딱 맞게(GUI 배율 4 → 0.5, 3 → 2/3, 2 → 0.5) — 흐려지지 않게
        double gs = Minecraft.getInstance().getWindow().getGuiScale();
        float s = (float) (Math.max(1, Math.round(gs * 0.5)) / gs);
        // 12-21 D: 줄인 이름(TT·AE·54R…)은 알아보기 어려움 → 구경은 늘 원래 이름. 칸에 안 들어가면 글씨만 작게
        String a = calTag, b = kindTag;
        int w = width(font, a, b);
        if (w * s > 16) s = 16f / w;

        g.pose().pushPose();
        g.pose().translate(x, y, 200);   // 200 = 개수 숫자와 같은 높이(아이템 그림 위)
        g.pose().scale(s, s, 1);
        int px = 0;
        if (!a.isEmpty()) px = g.drawString(font, a, 0, 0, 0xFFFFFFFF, true) + (b.isEmpty() ? 0 : font.width(" ") - 1);
        if (!b.isEmpty()) g.drawString(font, b, a.isEmpty() ? 0 : px, 0, 0xFF000000 | kindCol, true);
        g.pose().popPose();
    }

    private static int width(Font font, String a, String b) {
        if (a.isEmpty()) return font.width(b);
        if (b.isEmpty()) return font.width(a);
        return font.width(a) + font.width(" ") + font.width(b);
    }
}
