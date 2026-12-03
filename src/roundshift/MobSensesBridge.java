package roundshift;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

import java.lang.reflect.Method;

/**
 * 0.2.7: 팩의 소음 시스템(Mob Senses)에 소리 알리기. Mob Senses가 없으면 바닐라 진동 이벤트만.
 * <ul>
 *   <li>아음속: 따로 할 일 없음 — Mob Senses는 총 아이템 데이터에 "subsonic" 글자가 있으면 소음기 총으로 봄(총소리 44 → 16칸).
 *       고른 탄 id(roundshift:subsonic_…)가 총 데이터에 들어가므로 자동으로 조용해짐</li>
 *   <li>+P: 쏠 때 쏜 자리에 "explode"(48칸) 소리를 하나 더 냄 → 일반 총소리(44칸)보다 멀리 들림</li>
 *   <li>유인 유탄: 박힌 막대에서 1.5초마다 "bell_ring"(40칸) 소리</li>
 * </ul>
 * Mob Senses 코드는 넣지 않고, 공개 메서드 ServerHearing.onGameEvent를 이름으로 찾아 부름(버전마다 패키지가 달라 여러 이름을 시도).
 */
public final class MobSensesBridge {
    private static final String[] BANDS = {"neoforge_1_21", "neoforge_1_21_5", "neoforge_1_21_8", "neoforge_1_21_10", "neoforge_1_21_11", "neoforge_26"};
    private static Method onGameEvent;
    private static boolean looked;

    private MobSensesBridge() {}

    private static Method find() {
        if (looked) return onGameEvent;
        looked = true;
        if (!net.neoforged.fml.ModList.get().isLoaded("mobsenses")) return null;
        for (String b : BANDS) {
            try {
                Class<?> c = Class.forName("com.kasper.mobsenses.b." + b + ".server.ServerHearing");
                onGameEvent = c.getMethod("onGameEvent", ServerLevel.class, String.class, double.class, double.class, double.class, Entity.class, BlockState.class);
                Roundshift.LOG.info("[roundshift] Mob Senses 소음 연결: {}", b);
                return onGameEvent;
            } catch (ReflectiveOperationException | LinkageError ignored) {
            }
        }
        Roundshift.LOG.info("[roundshift] Mob Senses 소음 연결 못 함(바닐라 진동 이벤트만 씀)");
        return null;
    }

    private static Method settings, gunshot, silenced;

    /** Mob Senses 설정의 {총소리 거리, 소음기 거리}. 못 읽으면 기본값 {44, 16} */
    public static double[] gunRanges() {
        try {
            if (settings == null) {
                Class<?> ms = Class.forName("com.kasper.mobsenses.MobSenses");
                settings = ms.getMethod("settings");
                Class<?> ss = settings.getReturnType();
                gunshot = ss.getMethod("gunshotRange");
                silenced = ss.getMethod("gunshotSilencedRange");
            }
            Object st = settings.invoke(null);
            return new double[]{(double) gunshot.invoke(st), (double) silenced.invoke(st)};
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            return new double[]{44, 16};
        }
    }

    /** 0.2.11: 지금 소리 방식으로 소리 하나. mobsenses = Mob Senses 이벤트, vanilla = 바닐라 진동, off = 없음 */
    public static void emit(ServerLevel level, String event, Vec3 at, Entity source) {
        switch (RoundConfig.noise()) {
            case MOBSENSES -> noise(level, event, at, source);
            case VANILLA -> {
                var ge = switch (event) {
                    case "explode" -> net.minecraft.world.level.gameevent.GameEvent.EXPLODE;
                    case "bell_ring" -> net.minecraft.world.level.gameevent.GameEvent.NOTE_BLOCK_PLAY;
                    default -> net.minecraft.world.level.gameevent.GameEvent.PROJECTILE_SHOOT;
                };
                level.gameEvent(source, ge, at);
            }
            case OFF -> {}
        }
    }

    /** 소리 하나. 성공하면 true */
    public static boolean noise(ServerLevel level, String event, Vec3 at, Entity source) {
        if (RoundConfig.noise() != RoundConfig.NoiseMode.MOBSENSES) return false;
        Method m = find();
        if (m == null) return false;
        try {
            m.invoke(null, level, event, at.x, at.y, at.z, source, null);
            return true;
        } catch (ReflectiveOperationException | RuntimeException e) {
            Roundshift.LOG.warn("[roundshift] Mob Senses 소리 실패: {}", e.toString());
            onGameEvent = null;
            return false;
        }
    }
}
