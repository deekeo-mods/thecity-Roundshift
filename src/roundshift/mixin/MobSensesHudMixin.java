package roundshift.mixin;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * 0.2.9: Mob Senses 화면 소리 막대도 아음속탄 + 소음기를 반영.
 * 그 막대는 서버 계산이 아니라 클라이언트가 따로 계산함(StealthHudOverlay.sampleRemoteClientImpulses: 총소리 거리 → effectiveRange → 막대)
 * → 두 번째 effectiveRange(총소리) 호출의 거리 값에 같은 배율을 곱함. 못 찾으면 아무것도 안 함.
 */
@Pseudo
@Mixin(targets = "com.kasper.mobsenses.b.neoforge_1_21.client.StealthHudOverlay", remap = false)
public abstract class MobSensesHudMixin {
    private static int LOG;
    @ModifyArg(method = "sampleRemoteClientImpulses", remap = false, require = 0, index = 0,
            at = @At(value = "INVOKE", target = "Lcom/kasper/mobsenses/NoiseModel;effectiveRange(DLcom/kasper/mobsenses/Preset;D)D", ordinal = 1))
    private static double roundshift$hud(double range) {
        try {
            var p = net.minecraft.client.Minecraft.getInstance().player;
            if (p == null) return range;
            double[] r = roundshift.MobSensesBridge.gunRanges();
            double m = roundshift.RoundData.noiseMultiplier(p.getMainHandItem(), r[0], r[1]);
            if (m != 1.0 && LOG < 3) { LOG++; roundshift.Roundshift.LOG.info("[roundshift] 총소리(화면 막대): 배율 {}", m); }
            return range * m;
        } catch (RuntimeException e) {
            return range;
        }
    }
}
