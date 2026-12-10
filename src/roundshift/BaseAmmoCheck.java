package roundshift;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.TimelessAPI;
import net.minecraft.resources.ResourceLocation;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.3.7 (D 12-10): 변형탄의 기본 탄(TaCZ 기본 팩·다른 총기팩)이 게임에 없으면 그 구경 변형탄을 숨김
 * (창작 탭·JEI·휠·작업대). 기본 탄 목록 = 서버에서 받은 구경 데이터, 없으면 jar 안 기본 데이터.
 * TaCZ가 아직 총기팩을 안 읽었으면(탄 목록이 비었으면) 숨기지 않음.
 */
public final class BaseAmmoCheck {
    private static final Map<String, List<ResourceLocation>> DEFAULTS = new ConcurrentHashMap<>();

    private BaseAmmoCheck() {}

    public static boolean present(String caliber) {
        try {
            if (TimelessAPI.getAllCommonAmmoIndex().isEmpty()) return true;
            var cal = RoundData.caliberById(caliber);
            List<ResourceLocation> bases = cal != null ? cal.bases() : DEFAULTS.computeIfAbsent(caliber, BaseAmmoCheck::load);
            if (bases.isEmpty()) return true;
            for (ResourceLocation b : bases) if (TimelessAPI.getCommonAmmoIndex(b).isPresent()) return true;
            return false;
        } catch (Throwable t) {
            return true;
        }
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
