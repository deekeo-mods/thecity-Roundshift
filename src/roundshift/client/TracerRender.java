package roundshift.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.tacz.guns.entity.EntityKineticBullet;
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
 * 0.5.2(D 12-12: 레이저가 내 머리 쪽으로 반대로 나옴, 탄낙을 안 따라감): 속도 방향으로 꼬리를 그리지 않고,
 * 손님 쪽에서 총알이 실제로 지나간 자리를 틱마다 적어 두고 그 길을 따라 띠를 그림 → 쏜 곳보다 뒤로 안 나가고 탄낙 곡선도 그대로.
 * 0.5.1(D 12-12: 예광이 점 줄이라 볼품없음, 현실처럼 레이저 한 줄): 예광탄 총알 뒤에 빛나는 줄(가운데 밝은 심 + 바깥 은은한 빛)을 그림.
 * 총알이 날아간 길이만큼(최대 TAIL칸) 꼬리가 생기고, 내 눈앞 2칸 안은 안 그려서 화면을 안 가림. 색 = 종류 데이터 color(없으면 주황빛 빨강)
 */
public final class TracerRender {
    private static final double TAIL = 7.0;

    private TracerRender() {}

    /** 총알 id → 지나간 자리(오래된 것부터). 처음 본 자리 = 쏜 곳 근처 */
    private static final java.util.Map<Integer, java.util.ArrayDeque<Vec3>> PATH = new java.util.HashMap<>();
    /** 0.5.4(D 12-12: 레이저가 입에서 나감): 총알을 처음 본 자리(= 쏜 사람 눈). 여기서 START_GAP칸 안은 안 그림 */
    private static final java.util.Map<Integer, Vec3> START = new java.util.HashMap<>();
    private static final double START_GAP = 3.5;

    public static void init() {
        NeoForge.EVENT_BUS.addListener(RenderLevelStageEvent.class, TracerRender::render);
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.client.event.ClientTickEvent.Post.class, e -> tick());
    }

    private static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) { PATH.clear(); return; }
        java.util.Set<Integer> seen = new java.util.HashSet<>();
        for (Entity en : mc.level.entitiesForRendering()) {
            if (!(en instanceof EntityKineticBullet b) || !b.isTracerAmmo()) continue;
            seen.add(en.getId());
            var q = PATH.computeIfAbsent(en.getId(), k -> new java.util.ArrayDeque<>());
            START.putIfAbsent(en.getId(), en.position());
            Vec3 p = en.position();
            if (q.isEmpty() || q.peekLast().distanceToSqr(p) > 1e-4) q.addLast(p);
            while (q.size() > 12) q.pollFirst();
        }
        PATH.keySet().retainAll(seen);
        START.keySet().retainAll(seen);
    }

    private static void render(RenderLevelStageEvent ev) {
        if (ev.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || PATH.isEmpty()) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null) return;
        Vec3 cp = ev.getCamera().getPosition();
        float pt = ev.getPartialTick().getGameTimeDeltaPartialTick(false);
        MultiBufferSource.BufferSource buf = mc.renderBuffers().bufferSource();
        VertexConsumer vc = null;
        Matrix4f m = new PoseStack().last().pose();
        for (var en2 : PATH.entrySet()) {
            Entity en = mc.level.getEntity(en2.getKey());
            if (!(en instanceof EntityKineticBullet b) || en2.getValue().isEmpty()) continue;
            Vec3 head = new Vec3(en.xo + (en.getX() - en.xo) * pt, en.yo + (en.getY() - en.yo) * pt, en.zo + (en.getZ() - en.zo) * pt);
            if (head.distanceToSqr(cp) > 256 * 256) continue;
            // 머리 → 지나간 자리들을 거꾸로 따라가며 TAIL칸까지
            java.util.List<Vec3> pts = new java.util.ArrayList<>();
            pts.add(head);
            double left = TAIL;
            var it = en2.getValue().descendingIterator();
            Vec3 prev = head;
            Vec3 st = START.getOrDefault(en2.getKey(), en2.getValue().peekFirst());
            if (head.distanceTo(st) <= START_GAP) continue;
            while (it.hasNext() && left > 0) {
                Vec3 p = it.next();
                double d = p.distanceTo(prev);
                if (d < 1e-4) continue;
                if (d > left) { p = prev.add(p.subtract(prev).scale(left / d)); d = left; }
                // 쏜 자리 근처(START_GAP칸 안)로 들어가면 그 경계에서 끊음
                if (p.distanceTo(st) < START_GAP) {
                    double lo = 0, hi = 1;
                    for (int k2 = 0; k2 < 12; k2++) { double mid = (lo + hi) / 2; if (prev.add(p.subtract(prev).scale(mid)).distanceTo(st) < START_GAP) hi = mid; else lo = mid; }
                    Vec3 cut = prev.add(p.subtract(prev).scale(lo));
                    left -= cut.distanceTo(prev);
                    pts.add(cut);
                    break;
                }
                pts.add(p); left -= d; prev = p;
            }
            if (pts.size() < 2) continue;
            int col = color(b);
            if (vc == null) vc = buf.getBuffer(RenderType.lightning());
            double total = TAIL - left, acc = 0;
            for (int i = 0; i + 1 < pts.size(); i++) {
                Vec3 h = pts.get(i), t = pts.get(i + 1);
                double seg = h.distanceTo(t);
                // 내 눈앞 2칸 안은 안 그림(쏠 때 화면 가림 방지)
                if (h.distanceToSqr(cp) < 4 && t.distanceToSqr(cp) < 4) { acc += seg; continue; }
                float fa = (float) (1 - acc / Math.max(total, 1e-3)), fb = (float) (1 - (acc + seg) / Math.max(total, 1e-3));
                Vec3 hh = h.subtract(cp), tt = t.subtract(cp);
                ribbon(vc, m, hh, tt, 0.09f, col, (int) (50 * fa), (int) (50 * fb));
                ribbon(vc, m, hh, tt, 0.035f, col, (int) (170 * fa), (int) (170 * fb));
                ribbon(vc, m, hh, tt, 0.012f, 0xFFFFFF, (int) (235 * fa), (int) (235 * fb));
                acc += seg;
            }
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
