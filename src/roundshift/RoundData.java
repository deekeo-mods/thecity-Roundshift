package roundshift;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.resource.index.CommonGunIndex;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import java.io.BufferedReader;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.2.0: 변형탄 데이터와 "총에 지금 무슨 탄이 들어 있나".
 * <ul>
 *   <li>구경 데이터 {@code data/<ns>/roundshift_calibers/<구경>.json} = {"base": [TaCZ 기본 탄 id…], "variants": [변형탄 아이템 id…]}</li>
 *   <li>종류 데이터 {@code data/<ns>/roundshift_kinds/<종류>.json} = {"modifiers": {TaCZ 부착물 수치 형식}, "caliber_modifiers": {"구경": {…}},
 *       "bullet_amount": n, "effects": [{"id","fallback","seconds","amplifier"}], "pierce_falloff": 0.7, "property": true, "tracer": true}</li>
 *   <li>고른 탄은 총 아이템 데이터 {@value #TAG}에 저장(없으면 기본 탄)</li>
 *   <li>사격 수치는 TaCZ 부착물 계산에 '보이지 않는 부착물'로 넣음 → 개조 화면·설명칸·사격이 같은 값</li>
 * </ul>
 * thecity_compat 0.5.x의 탄 바꿔 끼우기(우리 코드)를 옮겨 와서 데이터 형식만 새로 만든 것.
 */
public final class RoundData {
    public static final String TAG = "RoundshiftAmmo";

    public record Caliber(String id, List<ResourceLocation> bases, List<ResourceLocation> variants) {}
    public record Eff(ResourceLocation id, ResourceLocation fallback, int ticks, int amp) {}
    public record Kind(String id, JsonObject modifiers, JsonObject caliberModifiers, Integer bulletAmount, List<Eff> effects, float falloff, boolean property, JsonObject area, JsonObject caliberArea, String shotNoise, double suppressorNoise, double aloneNoise, JsonObject fragment, int fireTicks, boolean tracer, JsonObject raw) {}
    // 0.4.0: tracer = 쏜 총알에 TaCZ 예광 궤적 켜기, raw = 종류 데이터 전체(0.5 자체 효과용 칸: stack·kill_speed·vulnerable·chain·execute)

    private static volatile Map<String, String> rawCal = Map.of(), rawKind = Map.of();
    private static volatile Map<ResourceLocation, Caliber> byBase = Map.of();
    private static volatile Map<String, Kind> kinds = Map.of();
    private static volatile Map<String, Caliber> byId = Map.of();
    /** 0.3.8: 변형탄 → 해금 랭크(구경 데이터 unlock · unlock_variants). 없으면 0 */
    private static volatile Map<ResourceLocation, Integer> unlock = Map.of();
    /** 변형탄 id → 부착물 수치(TaCZ가 읽은 값). 처음 쓸 때 만듦 */
    private static final Map<ResourceLocation, Map<String, Object>> PARSED = new ConcurrentHashMap<>();
    private static final ThreadLocal<Boolean> SKIP = ThreadLocal.withInitial(() -> false);

    private RoundData() {}

    public static void init(IEventBus modBus) {
        modBus.addListener(RegisterPayloadHandlersEvent.class, RoundData::registerPayloads);
        NeoForge.EVENT_BUS.addListener(AddReloadListenerEvent.class, e -> e.addListener((ResourceManagerReloadListener) RoundData::reload));
        NeoForge.EVENT_BUS.addListener(OnDatapackSyncEvent.class, e -> {
            DataPayload p = new DataPayload(rawCal, rawKind);
            if (e.getPlayer() != null) PacketDistributor.sendToPlayer(e.getPlayer(), p);
            else e.getRelevantPlayers().forEach(pl -> PacketDistributor.sendToPlayer(pl, p));
        });
    }

    private static void registerPayloads(RegisterPayloadHandlersEvent e) {
        var r = e.registrar("1");
        r.playToServer(SelectPayload.TYPE, SelectPayload.CODEC, RoundData::onSelect);
        r.playToClient(DataPayload.TYPE, DataPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> build(p.cal(), p.kind())));
        Unlocks.registerPayload(r);
        Effects.registerPayload(r);
    }

    // ------------------------------------------------------------------ 데이터 읽기

    private static void reload(ResourceManager rm) {
        Map<String, String> c = new TreeMap<>(), k = new TreeMap<>();
        rm.listResources("roundshift_calibers", p -> p.getPath().endsWith(".json")).forEach((id, res) -> c.put(stem(id), read(res)));
        rm.listResources("roundshift_kinds", p -> p.getPath().endsWith(".json")).forEach((id, res) -> k.put(stem(id), read(res)));
        build(c, k);
    }

    private static String stem(ResourceLocation id) {
        String p = id.getPath();
        return p.substring(p.lastIndexOf('/') + 1, p.length() - 5);
    }

    private static String read(Resource r) {
        try (BufferedReader br = r.openAsReader()) {
            StringBuilder b = new StringBuilder();
            char[] buf = new char[8192];
            int n;
            while ((n = br.read(buf)) > 0) b.append(buf, 0, n);
            return b.toString();
        } catch (Exception e) {
            return "{}";
        }
    }

    static synchronized void build(Map<String, String> cal, Map<String, String> kind) {
        Map<ResourceLocation, Caliber> bb = new HashMap<>();
        Map<String, Caliber> bi = new HashMap<>();
        Map<String, Kind> kk = new HashMap<>();
        Map<ResourceLocation, Integer> ul = new HashMap<>();
        for (var en : cal.entrySet()) {
            try {
                JsonObject o = JsonParser.parseString(en.getValue()).getAsJsonObject();
                List<ResourceLocation> bases = ids(o.get("base")), vars = new ArrayList<>();
                for (ResourceLocation v : ids(o.get("variants"))) if (BuiltInRegistries.ITEM.containsKey(v)) vars.add(v);
                Caliber c = new Caliber(en.getKey(), List.copyOf(bases), List.copyOf(vars));
                for (ResourceLocation b : bases) bb.put(b, c);
                int rank = o.has("unlock") ? o.get("unlock").getAsInt() : 0;
                for (ResourceLocation v : vars) ul.put(v, rank);
                if (o.has("unlock_variants")) for (var uv : o.getAsJsonObject("unlock_variants").entrySet()) {
                    ResourceLocation v = ResourceLocation.tryParse(uv.getKey());
                    if (v != null) ul.put(v, uv.getValue().getAsInt());
                }
                bi.put(en.getKey(), c);
            } catch (RuntimeException ex) {
                Roundshift.LOG.warn("[roundshift] 구경 데이터 '{}' 읽기 실패: {}", en.getKey(), ex.toString());
            }
        }
        for (var en : kind.entrySet()) {
            try {
                JsonObject o = JsonParser.parseString(en.getValue()).getAsJsonObject();
                List<Eff> effs = new ArrayList<>();
                if (o.has("effects")) for (JsonElement e : o.getAsJsonArray("effects")) {
                    JsonObject eo = e.getAsJsonObject();
                    effs.add(new Eff(ResourceLocation.tryParse(eo.get("id").getAsString()),
                            eo.has("fallback") ? ResourceLocation.tryParse(eo.get("fallback").getAsString()) : null,
                            Math.round((eo.has("seconds") ? eo.get("seconds").getAsFloat() : 3f) * 20),
                            eo.has("amplifier") ? eo.get("amplifier").getAsInt() : 0));
                }
                kk.put(en.getKey(), new Kind(en.getKey(),
                        o.has("modifiers") ? o.getAsJsonObject("modifiers") : new JsonObject(),
                        o.has("caliber_modifiers") ? o.getAsJsonObject("caliber_modifiers") : new JsonObject(),
                        o.has("bullet_amount") ? o.get("bullet_amount").getAsInt() : null,
                        List.copyOf(effs),
                        o.has("pierce_falloff") ? o.get("pierce_falloff").getAsFloat() : 1f,
                        o.has("property") && o.get("property").getAsBoolean(),
                        o.has("area") ? o.getAsJsonObject("area") : null,
                        o.has("caliber_area") ? o.getAsJsonObject("caliber_area") : new JsonObject(),
                        o.has("shot_noise") ? o.get("shot_noise").getAsString() : null,
                        o.has("suppressor_noise") ? o.get("suppressor_noise").getAsDouble() : 1.0,
                        o.has("alone_noise") ? o.get("alone_noise").getAsDouble() : 0.0,
                        o.has("fragment") ? o.getAsJsonObject("fragment") : null,
                        o.has("fire_seconds") ? (int) Math.round(o.get("fire_seconds").getAsDouble() * 20) : 0,
                        o.has("tracer") && o.get("tracer").getAsBoolean(), o));
            } catch (RuntimeException ex) {
                Roundshift.LOG.warn("[roundshift] 종류 데이터 '{}' 읽기 실패: {}", en.getKey(), ex.toString());
            }
        }
        rawCal = Map.copyOf(cal);
        rawKind = Map.copyOf(kind);
        byBase = Map.copyOf(bb);
        byId = Map.copyOf(bi);
        kinds = Map.copyOf(kk);
        unlock = Map.copyOf(ul);
        PARSED.clear();
        Roundshift.LOG.info("[roundshift] 데이터: 구경 {}개(기본 탄 {}개), 종류 {}개", cal.size(), bb.size(), kk.size());
    }

    private static List<ResourceLocation> ids(JsonElement e) {
        List<ResourceLocation> out = new ArrayList<>();
        if (e == null) return out;
        if (e.isJsonArray()) for (JsonElement x : e.getAsJsonArray()) { ResourceLocation r = ResourceLocation.tryParse(x.getAsString()); if (r != null) out.add(r); }
        else { ResourceLocation r = ResourceLocation.tryParse(e.getAsString()); if (r != null) out.add(r); }
        return out;
    }

    // ------------------------------------------------------------------ 묻기

    /** 0.3.8: 이 변형탄을 만들려면 필요한 해금 랭크(0 = 퍽 없이) */
    public static int unlockRank(ResourceLocation variant) { return unlock.getOrDefault(variant, 0); }

    /** 변형탄 아이템이면 그 정보 */
    public static Variants.V variantInfo(ResourceLocation id) {
        if (id == null || !BuiltInRegistries.ITEM.containsKey(id)) return null;
        return BuiltInRegistries.ITEM.get(id) instanceof Roundshift.AmmoVariantItem a ? a.v : null;
    }

    public static Kind kind(String id) { return kinds.get(id); }

    /** 0.3.1: 구경 id → 구경 데이터(서버에서 받기 전이면 null) */
    public static Caliber caliberById(String id) { return byId.get(id); }

    /** 0.3.0: TaCZ 기본 탄 id → 구경 id(구경 데이터 base에 있을 때만) */
    public static String baseCaliber(ResourceLocation ammo) {
        Caliber c = ammo == null ? null : byBase.get(ammo);
        return c == null ? null : c.id();
    }

    /**
     * 0.2.1: TaCZ가 탄 정보(한 묶음 개수 등)를 찾을 때. 변형탄은 TaCZ 탄 목록에 없어서 탄 빼기·버리기가 아무것도 안 하고 끝났음
     * (→ 탄창 속 탄이 새 종류로 바뀌어 버림) → 변형탄이면 그 구경 기본 탄의 정보를 돌려줌
     */
    public static java.util.Optional<com.tacz.guns.resource.index.CommonAmmoIndex> ammoIndex(ResourceLocation id) {
        Variants.V v = variantInfo(id);
        if (v != null) {
            Caliber c = byId.get(v.caliber());
            if (c != null) for (ResourceLocation b : c.bases()) {
                var i = TimelessAPI.getCommonAmmoIndex(b);
                if (i.isPresent()) return i;
            }
        }
        return TimelessAPI.getCommonAmmoIndex(id);
    }

    public static Kind kindOf(ResourceLocation variant) {
        Variants.V v = variantInfo(variant);
        return v == null ? null : kinds.get(v.kind());
    }

    /** 0.2.1: 떨어진 곳 범위 효과(구경별 caliber_area가 있으면 그것) */
    public static JsonObject areaFor(ResourceLocation variant) {
        Variants.V v = variantInfo(variant);
        Kind k = v == null ? null : kinds.get(v.kind());
        if (k == null) return null;
        if (k.caliberArea().has(v.caliber())) return k.caliberArea().getAsJsonObject(v.caliber());
        return k.area();
    }

    public static boolean isProperty(ResourceLocation variant) {
        Kind k = kindOf(variant);
        return k != null && k.property();
    }

    /** 이 총의 원래(기본) 탄. 총이 아니면 null */
    public static ResourceLocation mainAmmo(ItemStack gun) {
        if (gun == null || !(gun.getItem() instanceof IGun ig)) return null;
        return TimelessAPI.getCommonGunIndex(ig.getGunId(gun)).map(i -> i.getGunData().getAmmoId()).orElse(null);
    }

    public static Caliber caliber(ItemStack gun) {
        ResourceLocation m = mainAmmo(gun);
        return m == null ? null : byBase.get(m);
    }

    /** 끼울 수 있는 탄: [기본 탄, 변형탄…]. 변형탄이 없으면 빈 목록 */
    public static List<ResourceLocation> options(ItemStack gun) {
        ResourceLocation m = mainAmmo(gun);
        Caliber c = m == null ? null : byBase.get(m);
        if (c == null || c.variants().isEmpty()) return List.of();
        List<ResourceLocation> out = new ArrayList<>(1 + c.variants().size());
        out.add(m);
        // 0.2.4: 필요한 모드가 없는 탄(More Potion Effects 효과를 쓰는 속성탄 등)은 빼기
        for (ResourceLocation v : c.variants()) { Variants.V i = variantInfo(v); if (i == null || i.enabled()) out.add(v); }
        return out;
    }

    public static ResourceLocation selected(ItemStack gun) {
        CustomData cd = gun.get(DataComponents.CUSTOM_DATA);
        if (cd == null) return null;
        var t = cd.copyTag();
        return t.contains(TAG) ? ResourceLocation.tryParse(t.getString(TAG)) : null;
    }

    /** 지금 이 총이 쓰는 탄(고른 변형탄이 이 구경 것이면 그것, 아니면 기본 탄) */
    public static ResourceLocation effectiveAmmo(ItemStack gun) {
        ResourceLocation m = mainAmmo(gun);
        if (m == null) return null;
        ResourceLocation s = selected(gun);
        if (s == null || s.equals(m)) return m;
        Caliber c = byBase.get(m);
        return c != null && c.variants().contains(s) ? s : m;
    }

    /** 변형탄이 들어 있으면 그 id, 기본 탄이면 null */
    public static ResourceLocation variantOf(ItemStack gun) {
        ResourceLocation m = mainAmmo(gun), e = effectiveAmmo(gun);
        return m == null || e == null || e.equals(m) ? null : e;
    }

    /** 총에 진짜 소음기가 있나(TaCZ 'silence' 수치의 소음기 소리 켜짐 — 부착물·내장 소음기) */
    public static boolean hasSuppressor(ItemStack gun) {
        if (!(gun.getItem() instanceof IGun ig)) return false;
        CommonGunIndex idx = TimelessAPI.getCommonGunIndex(ig.getGunId(gun)).orElse(null);
        if (idx == null) return false;
        var c = new com.tacz.guns.resource.modifier.AttachmentCacheProperty();
        c.eval(gun, idx.getGunData());
        Object s = c.getCache("silence");
        return s instanceof it.unimi.dsi.fastutil.Pair<?, ?> p && Boolean.TRUE.equals(p.right());
    }

    /**
     * 0.2.10: Mob Senses 총소리 거리 배율(MobSensesGunshotMixin·MobSensesHudMixin).
     * Mob Senses는 총 데이터에 "subsonic" 글자만 있어도 소음기 총(16칸)으로 침 → 아음속탄일 때:
     * 진짜 소음기 있음 = 소음기 거리 × suppressor_noise(0.5 → 8칸) / 없음 = 일반 총소리 × alone_noise(0.65 → 약 29칸)가 되게 배율을 돌려줌
     */
    public static double noiseMultiplier(ItemStack gun, double gunshotRange, double silencedRange) {
        if (RoundConfig.noise() != RoundConfig.NoiseMode.MOBSENSES) return 1.0; // 0.2.11: mobsenses 방식일 때만
        Kind k = kindOf(variantOf(gun));
        if (k == null || (k.suppressorNoise() >= 1.0 && k.aloneNoise() <= 0)) return 1.0;
        if (hasSuppressor(gun)) return k.suppressorNoise();
        if (k.aloneNoise() > 0 && silencedRange > 0) return gunshotRange * k.aloneNoise() / silencedRange;
        return 1.0;
    }

    public static int bulletAmount(ItemStack gun, int orig) {
        Kind k = kindOf(variantOf(gun));
        return k != null && k.bulletAmount() != null && k.bulletAmount() > 0 ? k.bulletAmount() : orig;
    }

    static void setSelected(ItemStack gun, ResourceLocation id) {
        CustomData.update(DataComponents.CUSTOM_DATA, gun, t -> {
            if (id == null) t.remove(TAG);
            else t.putString(TAG, id.toString());
        });
    }

    // ------------------------------------------------------------------ 사격 수치(TaCZ 부착물 계산에 넣기)

    /** 종류 수치 + 구경별 덮어쓰기 → 한 JSON */
    private static String modifiersJson(ResourceLocation variant) {
        Variants.V v = variantInfo(variant);
        Kind k = v == null ? null : kinds.get(v.kind());
        if (k == null) return null;
        JsonObject o = k.modifiers().deepCopy();
        if (k.caliberModifiers().has(v.caliber())) {
            for (var en : k.caliberModifiers().getAsJsonObject(v.caliber()).entrySet()) o.add(en.getKey(), en.getValue().deepCopy());
        }
        return o.size() == 0 ? null : o.toString();
    }

    @SuppressWarnings({"unchecked", "rawtypes"})
    public static void applyToCache(ItemStack gun, Map<String, com.tacz.guns.api.modifier.CacheValue> values, Map<String, List<?>> mods) {
        if (SKIP.get() || gun == null || mods == null) return;
        ResourceLocation v = variantOf(gun);
        if (v == null) return;
        try {
            Map<String, Object> props = PARSED.computeIfAbsent(v, id -> {
                String j = modifiersJson(id);
                return j == null ? Map.of() : parse(j);
            });
            props.forEach((id, val) -> {
                List l = mods.get(id);
                if (l != null) l.add(val);
            });
        } catch (RuntimeException e) {
            Roundshift.LOG.warn("[roundshift] 탄 수치를 부착물 계산에 넣다가 실패", e);
        }
    }

    /** JSON → TaCZ 부착물 수치(부착물 파일을 읽을 때와 같은 방법) */
    private static Map<String, Object> parse(String json) {
        Map<String, Object> out = new HashMap<>();
        JsonObject m = JsonParser.parseString(json).getAsJsonObject();
        for (var en : com.tacz.guns.resource.modifier.AttachmentPropertyManager.getModifiers().entrySet()) {
            try {
                var mod = en.getValue();
                boolean has = m.has(mod.getId());
                if (!has) for (String o : mod.getOptionalFieldList()) if (m.has(o)) { has = true; break; }
                if (!has) continue;
                var prop = mod.readJson(json);
                if (prop != null && prop.getValue() != null) out.put(en.getKey(), prop.getValue());
            } catch (RuntimeException e) {
                Roundshift.LOG.warn("[roundshift] 탄 수치 '{}' 읽기 실패: {}", en.getKey(), e.toString());
            }
        }
        return out;
    }

    /** 탄을 바꾼 뒤 TaCZ 부착물 계산을 다시 하게 함 */
    public static void refresh(LivingEntity who, ItemStack gun) {
        try { com.tacz.guns.resource.modifier.AttachmentPropertyManager.postChangeEvent(who, gun); } catch (RuntimeException ignored) {}
    }

    /** 설명칸 수치: TaCZ 값 + (탄 넣고 계산 − 탄 없이 계산) */
    public static double tooltipDelta(ItemStack gun, com.tacz.guns.resource.pojo.data.gun.GunData data, String key, double orig) {
        if (variantOf(gun) == null || data == null) return orig;
        Double with = cacheNumber(gun, data, key, false), without = cacheNumber(gun, data, key, true);
        if (with == null || without == null) return orig;
        return orig + (with - without);
    }

    private static Double cacheNumber(ItemStack gun, com.tacz.guns.resource.pojo.data.gun.GunData data, String key, boolean skip) {
        SKIP.set(skip);
        try {
            var c = new com.tacz.guns.resource.modifier.AttachmentCacheProperty();
            c.eval(gun, data);
            Object v = c.getCache(key);
            if (v instanceof Number n) return n.doubleValue();
            if (v instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof com.tacz.guns.resource.pojo.data.gun.ExtraDamage.DistanceDamagePair p) return (double) p.getDamage();
            return null;
        } catch (RuntimeException e) {
            return null;
        } finally {
            SKIP.set(false);
        }
    }

    /**
     * 0.5.1(D 12-12 check): TaCZ 폭발 수치는 "켜기"만 됨(총 데이터 폭발 OR 부착물 explode) → 종류 데이터 "explode": false는 무시됐음.
     * 그래서 연막·최루·유인·조명 유탄도 기본 40mm 폭발(40~50)이 그대로 터졌음 → 이 함수로 확인해서 총알·설명칸·휠에서 직접 끔
     */
    public static boolean noExplode(ResourceLocation variant) {
        Kind k = variant == null ? null : kindOf(variant);
        if (k == null || k.modifiers() == null || !k.modifiers().has("explosion")) return false;
        JsonObject x = k.modifiers().getAsJsonObject("explosion");
        return x.has("explode") && !x.get("explode").getAsBoolean();
    }

    /** 0.4.1: 변형탄이 끼워져 있으면 그 탄을 넣고 계산한 폭발 데이터(설명칸용), 기본 탄이면 null */
    public static com.tacz.guns.resource.pojo.data.gun.ExplosionData variantExplosion(ItemStack gun) {
        if (variantOf(gun) == null || !(gun.getItem() instanceof IGun ig)) return null;
        CommonGunIndex idx = TimelessAPI.getCommonGunIndex(ig.getGunId(gun)).orElse(null);
        if (idx == null) return null;
        var c = new com.tacz.guns.resource.modifier.AttachmentCacheProperty();
        c.eval(gun, idx.getGunData());
        return c.getCache("explosion") instanceof com.tacz.guns.resource.pojo.data.gun.ExplosionData x ? x : null;
    }

    /** 휠에 보여 줄 수치 {피해, 방어 무시, 관통, 헤드샷, 펠릿 수, 폭발 피해(-1 = 안 터짐), 폭발 반경}. 못 구하면 null */
    public static double[] preview(ItemStack gun, ResourceLocation ammo) {
        try {
            ResourceLocation main = mainAmmo(gun);
            if (main == null || ammo == null || !(gun.getItem() instanceof IGun ig)) return null;
            CommonGunIndex idx = TimelessAPI.getCommonGunIndex(ig.getGunId(gun)).orElse(null);
            if (idx == null) return null;
            ItemStack copy = gun.copy();
            setSelected(copy, ammo.equals(main) ? null : ammo);
            var c = new com.tacz.guns.resource.modifier.AttachmentCacheProperty();
            c.eval(copy, idx.getGunData());
            double dmg = -1;
            Object d = c.getCache("damage");
            if (d instanceof List<?> l && !l.isEmpty() && l.get(0) instanceof com.tacz.guns.resource.pojo.data.gun.ExtraDamage.DistanceDamagePair p) dmg = p.getDamage();
            double ai = c.getCache("armor_ignore") instanceof Number n ? n.doubleValue() : 0;
            double pi = c.getCache("pierce") instanceof Number n ? n.doubleValue() : 1;
            double hs = c.getCache("head_shot") instanceof Number n ? n.doubleValue() : 1;
            double ed = -1, er = 0;
            if (c.getCache("explosion") instanceof com.tacz.guns.resource.pojo.data.gun.ExplosionData x && x.isExplode() && !noExplode(ammo)) { ed = x.getDamage(); er = x.getRadius(); }
            // 0.4.1(D 12-12): TaCZ 총 피해 값은 "한 번 쏠 때 전체" → 펠릿이 여러 개면 나눠서 한 알 피해로(설명칸 5.25 ×8과 같게)
            int pel = Math.max(1, bulletAmount(copy, idx.getBulletData().getBulletAmount()));
            if (dmg > 0 && pel > 1) dmg /= pel;
            return new double[]{dmg, Math.max(0, Math.min(1, ai)), pi, hs, pel, ed, er};
        } catch (RuntimeException e) {
            return null;
        }
    }

    // ------------------------------------------------------------------ 서버: 탄 바꾸기

    private static void onSelect(SelectPayload p, IPayloadContext ctx) {
        ctx.enqueueWork(() -> {
            if (!(ctx.player() instanceof ServerPlayer sp)) return;
            ResourceLocation want = ResourceLocation.tryParse(p.ammo());
            ItemStack gun = sp.getMainHandItem();
            if (want == null || !(gun.getItem() instanceof AbstractGunItem agi)) return;
            if (!options(gun).contains(want)) return;
            if (MagazinesBridge.magazineOnly(gun)) return; // 0.7.7: 탄창 총의 탄은 끼운 탄창이 정함
            ResourceLocation main = mainAmmo(gun), cur = effectiveAmmo(gun);
            if (want.equals(cur)) return;
            // 탄창(+약실)에 남은 탄을 지금 종류로 돌려줌(TaCZ 탄 빼기 그대로 — 탄박스가 있으면 탄박스로)
            agi.unloadAmmo(gun, sp, true, Integer.MAX_VALUE);
            setSelected(gun, want.equals(main) ? null : want);
            refresh(sp, gun);
        });
    }

    // ------------------------------------------------------------------ 패킷

    public record SelectPayload(String ammo) implements CustomPacketPayload {
        public static final Type<SelectPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "select"));
        public static final StreamCodec<FriendlyByteBuf, SelectPayload> CODEC = StreamCodec.of((b, v) -> b.writeUtf(v.ammo()), b -> new SelectPayload(b.readUtf()));
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    public record DataPayload(Map<String, String> cal, Map<String, String> kind) implements CustomPacketPayload {
        public static final Type<DataPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "data"));
        public static final StreamCodec<FriendlyByteBuf, DataPayload> CODEC = StreamCodec.of(
                (b, v) -> { w(b, v.cal()); w(b, v.kind()); }, b -> new DataPayload(r(b), r(b)));
        private static void w(FriendlyByteBuf b, Map<String, String> m) {
            b.writeVarInt(m.size());
            m.forEach((k, v) -> { b.writeUtf(k); b.writeUtf(v, 262144); });
        }
        private static Map<String, String> r(FriendlyByteBuf b) {
            int n = b.readVarInt();
            Map<String, String> m = new TreeMap<>();
            for (int i = 0; i < n; i++) m.put(b.readUtf(), b.readUtf(262144));
            return m;
        }
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
