package roundshift.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.RoundData;

/**
 * 0.2.8(D 12-03 20:53): 아음속탄 + 소음기 = 더 조용하게. 0.2.10: 아음속탄만이면 소음기 총이 아니라 '조금 조용한 총'(RoundData.noiseMultiplier).
 * Mob Senses는 총소리를 '소음기 총이냐 아니냐'로만 나눔(아음속탄도 소음기로 침) → 둘 다일 때 총소리 거리에 종류 데이터
 * "suppressor_noise"(아음속 0.5)를 곱함(16칸 → 8칸). Mob Senses가 없거나 바뀌어서 못 찾으면 아무것도 안 함(원래대로 16칸).
 * 대상은 Mob Senses 1.21.1용(neoforge_1_21) ServerHearing.detectPlayerGunshots의 MobSenses.gameEvent 호출, 10번째 값(거리 배율).
 */
@Pseudo
@Mixin(targets = "com.kasper.mobsenses.b.neoforge_1_21.server.ServerHearing", remap = false)
public abstract class MobSensesGunshotMixin {
    private static final ThreadLocal<Double> ROUNDSHIFT$MUL = ThreadLocal.withInitial(() -> 1.0);

    @Inject(method = "detectPlayerGunshots", at = @At("HEAD"), remap = false, require = 0)
    private static void roundshift$check(ServerLevel level, String dim, Player player, CallbackInfo ci) {
        double m = 1.0;
        if (!ROUNDSHIFT$SEEN) { ROUNDSHIFT$SEEN = true; roundshift.Roundshift.LOG.info("[roundshift] Mob Senses 총소리 계산에 연결됨(서버)"); }
        try {
            double[] r = roundshift.MobSensesBridge.gunRanges();
            m = RoundData.noiseMultiplier(player.getMainHandItem(), r[0], r[1]);
            if (m != 1.0 && ROUNDSHIFT$LOG < 3) {
                ROUNDSHIFT$LOG++;
                roundshift.Roundshift.LOG.info("[roundshift] 총소리(서버): 탄 {}, 소음기 {}, Mob Senses 총소리 {}·소음기 {}칸 → 배율 {}",
                        RoundData.variantOf(player.getMainHandItem()), RoundData.hasSuppressor(player.getMainHandItem()), r[0], r[1], m);
            }
        } catch (RuntimeException e) {
            if (ROUNDSHIFT$LOG < 3) { ROUNDSHIFT$LOG++; roundshift.Roundshift.LOG.warn("[roundshift] 총소리 배율 실패", e); }
        }
        ROUNDSHIFT$MUL.set(m);
    }

    @ModifyArg(method = "detectPlayerGunshots", remap = false, require = 0, index = 9,
            at = @At(value = "INVOKE", target = "Lcom/kasper/mobsenses/MobSenses;gameEvent(Ljava/lang/String;Ljava/lang/String;DDDLcom/kasper/mobsenses/NoiseModel$Posture;Lcom/kasper/mobsenses/AcousticMaterial;Ljava/lang/String;ZDLjava/util/UUID;)V"))
    private static double roundshift$quieter(double mul) {
        return mul * ROUNDSHIFT$MUL.get();
    }

    private static int ROUNDSHIFT$LOG;
    private static boolean ROUNDSHIFT$SEEN;
}
