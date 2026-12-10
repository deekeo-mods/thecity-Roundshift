package roundshift;

import net.neoforged.fml.ModList;
import net.neoforged.fml.loading.FMLPaths;

import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Properties;

/**
 * 0.2.11: 설정 파일 config/roundshift.properties (D 12-03 22:14).
 * noise_mode = auto(기본) | mobsenses | vanilla | off
 * <ul>
 *   <li>auto: Mob Senses가 있으면 mobsenses, 없으면 vanilla — 한 번에 한 방식만 돌아가서 겹치지 않음</li>
 *   <li>mobsenses: 총소리 거리(아음속 29칸·아음속+소음기 8칸)·+P 큰 소리·유인 유탄 종소리를 Mob Senses로</li>
 *   <li>vanilla: 바닐라 진동(워든·스컬크가 반응) — +P는 쏠 때 폭발 진동, 유인 유탄은 소리 블록 진동. 아음속은 진동 없음</li>
 *   <li>off: Roundshift는 소리를 하나도 안 냄(유인 유탄이 몹을 직접 걷게 하는 것은 그대로)</li>
 * </ul>
 * 0.3.8: unlock_prefix = 비어 있음(기본, 해금 표 안 씀 = 전부 열림) | 플레이어 태그 앞부분(우리 팩: perk_ammocraft_).
 *   켜면 태그 접두사+N(N = 1·2·3…)을 가진 플레이어만 랭크 N 이하 변형탄을 만듦. 랭크 값은 구경 데이터 unlock(D 12-10)
 * 0.3.0: base_ammo_icons = true(기본) | false — true면 TaCZ 기본 탄(구경 데이터의 base)의 인벤토리 아이콘을 Roundshift 그림으로, false면 TaCZ 원래 그림(D 12-09)
 */
public final class RoundConfig {
    public enum NoiseMode { MOBSENSES, VANILLA, OFF }

    private static NoiseMode noise;
    private static boolean baseIcons = true;
    private static String unlockPrefix = "";

    private RoundConfig() {}

    public static synchronized NoiseMode noise() {
        if (noise == null) load();
        return noise;
    }

    /** 0.3.0: TaCZ 기본 탄 아이콘을 Roundshift 그림으로 바꿀지 */
    public static synchronized boolean baseAmmoIcons() {
        if (noise == null) load();
        return baseIcons;
    }

    /** 0.3.8: 해금 표 태그 접두사(빈 문자열 = 꺼짐) */
    public static synchronized String unlockPrefix() {
        if (noise == null) load();
        return unlockPrefix;
    }

    private static final String UNLOCK_LINES = "# unlock_prefix: empty = every variant can be crafted (default).\n"
            + "#   set a player tag prefix (e.g. perk_ammocraft_) to require tag <prefix>N for variants of unlock rank N (rank 0 = always)\n"
            + "unlock_prefix=\n";

    private static void load() {
        Path p = FMLPaths.CONFIGDIR.get().resolve("roundshift.properties");
        Properties pr = new Properties();
        try {
            if (Files.exists(p)) {
                try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) { pr.load(r); }
                if (!pr.containsKey("base_ammo_icons")) {
                    // 0.2.x 설정 파일에 새 줄 덧붙이기(다른 줄은 그대로)
                    Files.writeString(p, "\n# base_ammo_icons: true = draw TaCZ base ammo inventory icons in the Roundshift style, false = keep TaCZ icons\n"
                            + "base_ammo_icons=true\n", StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
                }
                if (!pr.containsKey("unlock_prefix"))
                    Files.writeString(p, "\n" + UNLOCK_LINES, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
            } else try (Writer w = Files.newBufferedWriter(p, StandardCharsets.UTF_8)) {
                w.write("# Roundshift\n"
                        + "# noise_mode: auto | mobsenses | vanilla | off\n"
                        + "#   auto      = use Mob Senses if installed, otherwise vanilla vibrations (never both)\n"
                        + "#   mobsenses = gunshot hearing ranges, +P louder shots, decoy grenade bell via Mob Senses\n"
                        + "#   vanilla   = vanilla vibrations (warden/sculk): +P shot = explosion vibration, decoy = note block vibration\n"
                        + "#   off       = Roundshift makes no noise of its own\n"
                        + "noise_mode=auto\n"
                        + "# base_ammo_icons: true = draw TaCZ base ammo inventory icons in the Roundshift style, false = keep TaCZ icons\n"
                        + "base_ammo_icons=true\n"
                        + UNLOCK_LINES);
            }
        } catch (Exception e) {
            Roundshift.LOG.warn("[roundshift] 설정 파일 읽기 실패, 기본값(auto) 사용: {}", e.toString());
        }
        String v = pr.getProperty("noise_mode", "auto").trim().toLowerCase(Locale.ROOT);
        boolean ms = ModList.get().isLoaded("mobsenses");
        noise = switch (v) {
            case "mobsenses" -> ms ? NoiseMode.MOBSENSES : NoiseMode.VANILLA;
            case "vanilla" -> NoiseMode.VANILLA;
            case "off" -> NoiseMode.OFF;
            default -> ms ? NoiseMode.MOBSENSES : NoiseMode.VANILLA;
        };
        unlockPrefix = pr.getProperty("unlock_prefix", "").trim();
        baseIcons = !"false".equalsIgnoreCase(pr.getProperty("base_ammo_icons", "true").trim());
        Roundshift.LOG.info("[roundshift] 소리 방식: {} (설정 noise_mode={}, Mob Senses {}), 기본탄 그림: {}, 해금 표: {}", noise, v, ms ? "있음" : "없음", baseIcons ? "Roundshift" : "TaCZ",
                unlockPrefix.isEmpty() ? "꺼짐" : unlockPrefix + "N");
    }
}
