package roundshift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.common.NeoForge;
import org.joml.Matrix4f;
import roundshift.RoundData;

/**
 * 0.5.1(D 12-12: 예광이 점 줄이라 볼품없음, 현실처럼 레이저 한 줄): 예광탄 총알 뒤에 빛나는 줄(가운데 밝은 심 + 바깥 은은한 빛)을 그림.
 * 총알이 날아간 길이만큼(최대 TAIL칸) 꼬리가 생기고, 내 눈앞 2칸 안은 안 그려서 화면을 안 가림. 색 = 종류 데이터 color(없으면 주황빛 빨강)
 */
public final class TracerRender {
    private static final double TAIL = 7.0;

    private TracerRender() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, TracerRender::render);
    }

    private static void render(RenderLevelStageEvent ev) {
        if (ev.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Camera cam = ev.getCamera();
        Vec3 cp = cam.getPosition();
        float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = null;
        Matrix4f m = new PoseStack().last().pose();
        for (Entity en : mc.level.entitiesForRendering()) {
            if (!(en instanceof EntityKineticBullet b) || !b.isTracerAmmo()) continue;
            Vec3 head = new Vec3(en.xo + (en.getX() - en.xo) * pt, en.yo + (en.getY() - en.yo) * pt, en.zo + (en.getZ() - en.zo) * pt);
            if (head.distanceToSqr(cp) > 256 * 256) continue;
            Vec3 v = en.getDeltaMovement();
            double speed = v.length();
            if (speed < 1e-3) continue;
            Vec3 dir = v.scale(1 / speed);
            double len = Math.min(TAIL, speed * (en.tickCount + pt));
            Vec3 tail = head.subtract(dir.scale(len));
            // 내 눈앞 2칸은 비움(쏠 때 화면 가림 방지)
            double tc = tail.subtract(cp).dot(dir), hc = head.subtract(cp).dot(dir);
            if (hc < 2.0) continue;
            if (tc < 2.0 && tail.distanceTo(cp) < 3.0) tail = tail.add(dir.scale(2.0 - tc));
            int col = color(b);
            if (vc == null) vc = buf.getBuffer(RenderType.lightning());
            ribbon(vc, m, head.subtract(cp), tail.subtract(cp), 0.09f, col, 50, 0);
            ribbon(vc, m, head.subtract(cp), tail.subtract(cp), 0.035f, col, 160, 30);
            ribbon(vc, m, head.subtract(cp), tail.subtract(cp), 0.012f, 0xFFFFFF, 230, 80);
        }
        if (vc != null) buf.endBatch(RenderType.lightning());
    }

    private static int color(EntityKineticBullet b) {
        try {
            if (b.getOwner() instanceof Player p) {
                ResourceLocation v = RoundData.variantOf(p.getMainHandItem());
                RoundData.Kind k = v == null ? null : RoundData.kindOf(v);
                if (k != null && k.tracer() && k.raw() != null && k.raw().has("tracer_color")) return k.raw().get("tracer_color").getAsInt();
            }
        } catch (RuntimeException ignored) {}
        return 0xFF5A28;
    }

    /** 카메라를 향한 납작한 띠. 머리 쪽 알파 a, 꼬리 쪽 알파 aTail(꼬리로 갈수록 흐려짐) */
    private static void ribbon(VertexConsumer vc, Matrix4f m, Vec3 h, Vec3 t, float w, int col, int a, int aTail) {
        Vec3 d = h.subtract(t);
        Vec3 side = d.cross(h.add(t).scale(0.5));
        if (side.lengthSqr() < 1e-9) return;
        side = side.normalize().scale(w);
        int r = (col >> 16) & 255, g = (col >> 8) & 255, bl = col & 255;
        float[][] q = {
                {(float) (t.x - side.x), (float) (t.y - side.y), (float) (t.z - side.z), aTail},
                {(float) (t.x + side.x), (float) (t.y + side.y), (float) (t.z + side.z), aTail},
                {(float) (h.x + side.x), (float) (h.y + side.y), (float) (h.z + side.z), a},
                {(float) (h.x - side.x), (float) (h.y - side.y), (float) (h.z - side.z), a}};
        for (int i = 0; i < 4; i++) vc.addVertex(m, q[i][0], q[i][1], q[i][2]).setColor(r, g, bl, (int) q[i][3]);
        for (int i = 3; i >= 0; i--) vc.addVertex(m, q[i][0], q[i][1], q[i][2]).setColor(r, g, bl, (int) q[i][3]);   // 뒷면
    }
}
