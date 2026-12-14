package roundshift;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.TimelessAPI;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.3.7 (D 12-10): 변형탄의 기본 탄(TaCZ 기본 팩·다른 총기팩)이 게임에 없으면 그 구경 변형탄을 숨김
 * (창작 탭·JEI·휠·작업대). 기본 탄 목록 = 서버에서 받은 구경 데이터, 없으면 jar 안 기본 데이터.
 * TaCZ가 아직 총기팩을 안 읽었으면(탄 목록이 비었으면) 숨기지 않음.
 * 0.7.0 (D 12-14): 기본 탄이 Roundshift 것(roundshift:…)인 구경 = 새 구경. 설정 extra_calibers에 따라
 * auto = 그 탄을 쓰는 총이 있을 때만, on = 늘, off = 숨김. 숨기면 기본 탄(TaCZ 탄 탭·작업대)도 같이 숨김.
 */
public final class BaseAmmoCheck {
    private static final Map<String, List<ResourceLocation>> DEFAULTS = new ConcurrentHashMap<>();
    private static volatile Set<ResourceLocation> gunAmmo = Set.of();
    private static volatile long gunAmmoAt = 0;
    private static volatile int gunCount = -1;

    private BaseAmmoCheck() {}

    public static boolean present(String caliber) {
        try {
            if (TimelessAPI.getAllCommonAmmoIndex().isEmpty()) return true;
            List<ResourceLocation> bases = bases(caliber);
            if (bases.isEmpty()) return true;
            if (isExtra(bases)) return extraShown(bases);
            for (ResourceLocation b : bases) if (TimelessAPI.getCommonAmmoIndex(b).isPresent()) return true;
            return false;
        } catch (Throwable t) {
            return true;
        }
    }

    /** 0.7.0: 이 TaCZ 탄이 Roundshift 새 구경 기본 탄인데 지금 숨김이면 true(TaCZ 탄 탭·작업대에서 뺄 때) */
    public static boolean hiddenBase(ResourceLocation ammo) {
        if (ammo == null || !ammo.getNamespace().equals(Roundshift.ID)) return false;
        String cal = RoundData.baseCaliber(ammo);
        if (cal == null) {
            for (Variants.V v : Variants.ALL) if (bases(v.caliber()).contains(ammo)) { cal = v.caliber(); break; }
        }
        return cal != null && !present(cal);
    }

    /** 0.7.0: Roundshift가 기본 탄을 넣는 새 구경인지(설명칸 문구용) */
    public static boolean extra(String caliber) {
        List<ResourceLocation> b = bases(caliber);
        return !b.isEmpty() && isExtra(b);
    }

    private static List<ResourceLocation> bases(String caliber) {
        var cal = RoundData.caliberById(caliber);
        return cal != null ? cal.bases() : DEFAULTS.computeIfAbsent(caliber, BaseAmmoCheck::load);
    }

    private static boolean isExtra(List<ResourceLocation> bases) {
        for (ResourceLocation b : bases) if (!b.getNamespace().equals(Roundshift.ID)) return false;
        return true;
    }

    private static boolean extraShown(List<ResourceLocation> bases) {
        RoundConfig.ExtraMode m = RoundConfig.extraCalibers();
        if (m == RoundConfig.ExtraMode.OFF) return false;
        boolean loaded = false;
        for (ResourceLocation b : bases) if (TimelessAPI.getCommonAmmoIndex(b).isPresent()) loaded = true;
        if (!loaded) return false;
        if (m == RoundConfig.ExtraMode.ON) return true;
        Set<ResourceLocation> used = usedAmmo();
        if (used == null) return true;   // 총 목록을 아직 못 읽음 → 숨기지 않음
        for (ResourceLocation b : bases) if (used.contains(b)) return true;
        return false;
    }

    /** 총들이 쓰는 탄 id 모음. 2초마다(또는 총 수가 바뀌면) 다시 셈. 총이 하나도 없으면 null */
    private static Set<ResourceLocation> usedAmmo() {
        var all = TimelessAPI.getAllCommonGunIndex();
        if (all.isEmpty()) return null;
        long now = System.currentTimeMillis();
        if (all.size() != gunCount || now - gunAmmoAt > 2000) {
            Set<ResourceLocation> s = new HashSet<>();
            for (var e : all) {
                try { s.add(e.getValue().getGunData().getAmmoId()); } catch (RuntimeException ignored) {}
            }
            gunAmmo = s;
            gunCount = all.size();
            gunAmmoAt = now;
        }
        return gunAmmo;
    }

    private static List<ResourceLocation> load(String c) {
        List<ResourceLocation> out = new ArrayList<>();
        try (InputStream in = BaseAmmoCheck.class.getResourceAsStream("/data/roundshift/roundshift_calibers/" + c + ".json")) {
            if (in == null) return out;
            JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
            for (var b : o.getAsJsonArray("base")) { ResourceLocation r = ResourceLocation.tryParse(b.getAsString()); if (r != null) out.add(r); }
        } catch (Exception ignored) {}
        return out;
    }
}
