package roundshift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.RenderLivingEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import roundshift.Effects;
import roundshift.RoundData;
import net.minecraft.resources.ResourceLocation;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.5.0: Roundshift 효과(출혈·맹독·취약·둔화·감전)를 몹 머리 위에 작은 아이콘으로. 출혈은 단계 숫자.
 * 몹의 효과는 원래 손님(클라이언트)에게 안 보내져서 서버가 따로 보냄(Effects.IconPayload). 32칸 안만 그림
 */
public final class EffectIcons {
    private record Ic(int idx, int amp, long end) {}

    private static final Map<Integer, List<Ic>> MAP = new HashMap<>();
    private static final int EXECUTE = 99;
    private static final String[] NAMES = {"bleed", "venom", "vulnerable", "slowed", "shocked", "stack"};
    private static final Map<Integer, ResourceLocation> TEX = new HashMap<>();

    /** 아이콘 그림(효과 그림 파일을 그대로 씀 — 누적·처형 표시도 같은 폴더) */
    private static ResourceLocation tex(int idx) {
        return TEX.computeIfAbsent(idx, i -> ResourceLocation.fromNamespaceAndPath("roundshift",
                "textures/mob_effect/" + (i == EXECUTE ? "execute" : NAMES[i]) + ".png"));
    }

    private static boolean executeReady(Minecraft mc, LivingEntity e) {
        try {
            ResourceLocation v = RoundData.variantOf(mc.player.getMainHandItem());
            RoundData.Kind k = v == null ? null : RoundData.kindOf(v);
            if (k == null || k.raw() == null || !k.raw().has("execute")) return false;
            var x = k.raw().getAsJsonObject("execute");
            float below = x.has("below") ? x.get("below").getAsFloat() : 0.25f;
            return e.getHealth() <= e.getMaxHealth() * below && e.distanceToSqr(mc.player) < 64 * 64;
        } catch (RuntimeException ex) { return false; }
    }

    private EffectIcons() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(RenderLivingEvent.Post.class, EffectIcons::render);
        NeoForge.EVENT_BUS.addListener(ClientPlayerNetworkEvent.LoggingOut.class, e -> MAP.clear());
    }

    public static void receive(int entity, int[] d) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        long now = mc.level.getGameTime();
        List<Ic> l = new ArrayList<>();
        for (int i = 0; i + 2 < d.length; i += 3) if (d[i] >= 0 && d[i] <= Effects.ICON_STACK) l.add(new Ic(d[i], d[i + 1], now + d[i + 2]));
        if (l.isEmpty()) MAP.remove(entity); else MAP.put(entity, l);
    }

    private static void render(RenderLivingEvent.Post<?, ?> ev) {
        LivingEntity e = ev.getEntity();
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null || !e.isAlive()) { MAP.remove(e.getId()); return; }
        long now = mc.level.getGameTime();
        List<Ic> stored = MAP.get(e.getId());
        if (stored != null) { stored.removeIf(i -> i.end() <= now); if (stored.isEmpty()) MAP.remove(e.getId()); }
        List<Ic> l = stored == null ? new ArrayList<>() : new ArrayList<>(stored);
        // 0.5.1(D 12-12: 처형이 되는지 모르겠음): 처형탄을 끼운 총을 들고 있으면, 처형 기준 아래로 체력이 내려간 몹 머리 위에 해골 표시
        if (e != mc.player && executeReady(mc, e)) l.add(0, new Ic(EXECUTE, 0, now + 1));
        if (l.isEmpty()) return;
        if (e.distanceToSqr(mc.player) > 32 * 32) return;
        if (e == mc.player && mc.options.getCameraType().isFirstPerson()) return;
        PoseStack ps = ev.getPoseStack();
        ps.pushPose();
        double y = e.getBbHeight() + 0.45 + ((e.hasCustomName() || e instanceof Player) ? 0.3 : 0);
        ps.translate(0, y, 0);
        ps.mulPose(mc.getEntityRenderDispatcher().cameraOrientation());
        ps.scale(0.025f, -0.025f, 0.025f);
        int size = 10, gap = 2, n = l.size();
        float x = -(n * size + (n - 1) * gap) / 2f;
        Matrix4f m = ps.last().pose();
        Font font = mc.font;
        int light = LightTexture.FULL_BRIGHT;
        for (Ic ic : l) {
            VertexConsumer vc = ev.getMultiBufferSource().getBuffer(RenderType.text(tex(ic.idx())));
            float x0 = x, x1 = x + size, y0 = 0, y1 = size;
            vc.addVertex(m, x0, y0, 0).setColor(255, 255, 255, 255).setUv(0, 0).setLight(light);
            vc.addVertex(m, x0, y1, 0).setColor(255, 255, 255, 255).setUv(0, 1).setLight(light);
            vc.addVertex(m, x1, y1, 0).setColor(255, 255, 255, 255).setUv(1, 1).setLight(light);
            vc.addVertex(m, x1, y0, 0).setColor(255, 255, 255, 255).setUv(1, 0).setLight(light);
            String t = ic.idx() == Effects.ICON_STACK ? "+" + ic.amp() + "%" : (ic.idx() == 0 && ic.amp() > 0 ? String.valueOf(ic.amp() + 1) : null);
            if (t != null) {
                ps.pushPose();
                if (ic.idx() == Effects.ICON_STACK) ps.translate(x0 - 1, y1 + 1, -0.01); else ps.translate(x1 - 2, y1 - 4, -0.01);
                ps.scale(0.6f, 0.6f, 0.6f);
                font.drawInBatch(t, 0, 0, 0xFFFFFFFF, true, ps.last().pose(), ev.getMultiBufferSource(), Font.DisplayMode.NORMAL, 0, light);
                ps.popPose();
            }
            x += size + gap;
        }
        ps.popPose();
    }
}
