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
 * 0.5.0: boss_effect_scale(기본 0.4) · boss_immune(몹id/종류, 기본 minecraft:wither/venom) · miniboss_tag(기본 thecity_miniboss, 비면 꺼짐)
 * 0.7.0: extra_calibers = auto(기본) | on | off — Roundshift가 직접 넣는 기본 탄(10mm·9x39·6.5 크리드무어)과 그 변형탄.
 *   auto = 그 탄을 쓰는 총이 하나라도 있을 때만 보임, on = 늘 보임, off = 늘 숨김(D 12-14)
 * 0.3.0: base_ammo_icons = true(기본) | false — true면 TaCZ 기본 탄(구경 데이터의 base)의 인벤토리 아이콘을 Roundshift 그림으로, false면 TaCZ 원래 그림(D 12-09)
 */
public final class RoundConfig {
    public enum NoiseMode { MOBSENSES, VANILLA, OFF }
    public enum ExtraMode { AUTO, ON, OFF }

    private static NoiseMode noise;
    private static boolean baseIcons = true;
    private static String unlockPrefix = "";
    private static double bossScale = 0.4;
    private static java.util.Set<String> bossImmune = java.util.Set.of();
    private static String minibossTag = "";
    private static ExtraMode extra = ExtraMode.AUTO;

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

    /** 0.5.0: 보스(c:bosses)가 받는 효과 배율(시간·취약·처형 세기). 0~1 */
    public static synchronized double bossEffectScale() {
        if (noise == null) load();
        return bossScale;
    }

    /** 0.5.0: 면역 표 "몹id/종류" (예: minecraft:wither/venom) */
    public static synchronized java.util.Set<String> bossImmune() {
        if (noise == null) load();
        return bossImmune;
    }

    /** 0.5.0: 이 엔티티 태그가 있는 몹은 전격 묶임이 짧음(미니보스). 비면 안 씀 */
    public static synchronized String minibossTag() {
        if (noise == null) load();
        return minibossTag;
    }

    /** 0.7.0: Roundshift 기본 탄(새 구경) 보이기 방식 */
    public static synchronized ExtraMode extraCalibers() {
        if (noise == null) load();
        return extra;
    }

    private static final String EXTRA_LINES = "# extra_calibers: ammo that Roundshift adds itself (10mm Auto, 9x39, 6.5 Creedmoor) and their variants.\n"
            + "#   auto = shown only when at least one gun uses that ammo (default), on = always shown, off = always hidden\n"
            + "extra_calibers=auto\n";

    private static final String IMMUNE_DEFAULT = "minecraft:wither/venom,minecraft:wither_skeleton/venom";

    private static final String BOSS_LINES = "# boss_effect_scale: bosses (tag c:bosses) are not immune to round effects, they get them scaled by this (duration, vulnerable bonus, execute bonus, max-health part of bleed burst / venom / fire zone). 0..1\n"
            + "boss_effect_scale=0.4\n"
            + "# boss_immune: comma separated entity/kind pairs that are fully immune (any mob, not only bosses), e.g. minecraft:wither/venom\n"
            + "boss_immune=minecraft:wither/venom,minecraft:wither_skeleton/venom\n"
            + "# miniboss_tag: entities with this entity tag get the short shock bind (miniboss_seconds). empty = off\n"
            + "miniboss_tag=thecity_miniboss\n";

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
                if (!pr.containsKey("extra_calibers"))
                    Files.writeString(p, "\n" + EXTRA_LINES, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
                if (!pr.containsKey("boss_effect_scale")) {
                    Files.writeString(p, "\n" + BOSS_LINES, StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.APPEND);
                    try (Reader r = Files.newBufferedReader(p, StandardCharsets.UTF_8)) { pr.load(r); }
                }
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
                        + UNLOCK_LINES
                        + BOSS_LINES
                        + EXTRA_LINES);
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
        try { bossScale = Math.max(0, Math.min(1, Double.parseDouble(pr.getProperty("boss_effect_scale", "0.4").trim()))); }
        catch (NumberFormatException ex) { bossScale = 0.4; }
        java.util.Set<String> im = new java.util.HashSet<>();
        String imv = pr.getProperty("boss_immune", IMMUNE_DEFAULT).trim();
        if (imv.equals("minecraft:wither/venom")) imv = IMMUNE_DEFAULT;   // 0.5.0 기본값 그대로면 0.5.1 기본값으로(위더 스켈레톤 추가, D 12-12)
        for (String x : imv.split(",")) if (!x.isBlank()) im.add(x.trim().toLowerCase(Locale.ROOT));
        bossImmune = java.util.Set.copyOf(im);
        minibossTag = pr.getProperty("miniboss_tag", "thecity_miniboss").trim();
        extra = switch (pr.getProperty("extra_calibers", "auto").trim().toLowerCase(Locale.ROOT)) {
            case "on", "true" -> ExtraMode.ON;
            case "off", "false" -> ExtraMode.OFF;
            default -> ExtraMode.AUTO;
        };
        baseIcons = !"false".equalsIgnoreCase(pr.getProperty("base_ammo_icons", "true").trim());
        Roundshift.LOG.info("[roundshift] 소리 방식: {} (설정 noise_mode={}, Mob Senses {}), 기본탄 그림: {}, 해금 표: {}, 새 구경: {}", noise, v, ms ? "있음" : "없음", baseIcons ? "Roundshift" : "TaCZ",
                unlockPrefix.isEmpty() ? "꺼짐" : unlockPrefix + "N", extra);
    }
}
