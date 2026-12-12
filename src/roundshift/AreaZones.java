package roundshift;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.FloatTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Display;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 0.2.1: 40mm 특수 유탄이 떨어진 곳의 범위 효과 (D 12-03 19:34: "최루·연막이 무슨 효과인지 모르겠다, 유인은 범위가 좁고 박혀서 계속 끌었으면").
 * 종류 데이터 "area": {"type", "radius", "seconds", "effects", "players", "lure_radius"}
 * <ul>
 *   <li>cloud(최루): 하얀 가스 구름, 안에 있는 몹(players=true면 사람도)에게 1초마다 효과</li>
 *   <li>smoke(연막): 짙은 연기, 안에 있는 몹은 눈이 가려지고 목표를 잃음, 밖의 몹도 연기 안의 목표를 놓침</li>
 *   <li>burst(공포·속박·소이 유탄): 떨어진 순간 범위 안에 한 번 효과(소이는 불, 0.3.7)</li>
 *   <li>lure(유인): 떨어진 자리에 막대(피뢰침 모양)가 박혀 삑삑 소리 → 범위 안 적대 몹이 그쪽으로 걸어감(가까이 붙은 목표가 없는 몹만)</li>
 * </ul>
 * 보스(c:bosses)는 효과 안 받음. 박힌 막대는 시간이 끝나면 사라지고, 서버를 껐다 켜서 남은 것도 지움.
 */
public final class AreaZones {
    public static final String MARKER_TAG = "roundshift_marker", DONE = "roundshift_area_done";

    private record Zone(ServerLevel level, Vec3 pos, String type, double radius, int end, List<RoundData.Eff> effects,
                        boolean players, double lureRadius, Entity owner, Entity marker, int fireTicks, RoundData.Kind kind) {}

    private static final List<Zone> ZONES = new ArrayList<>();
    private static final ParticleOptions GAS = new DustParticleOptions(new Vector3f(0.45f, 0.85f, 0.25f), 3.0f);
    private static int now;

    private AreaZones() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(net.neoforged.neoforge.event.entity.EntityLeaveLevelEvent.class, e -> onLeave(e.getEntity()));
        NeoForge.EVENT_BUS.addListener(EntityJoinLevelEvent.class, e -> {
            if (!e.getLevel().isClientSide() && e.getEntity().getTags().contains(MARKER_TAG) && e.loadedFromDisk())
                e.setCanceled(true); // 지난번에 남은 막대
        });
    }

    public static final String HIT = "roundshift_hit";

    /**
     * 0.2.3: 맞은 자리만 적어 둠(BulletHitMixin). 0.2.1~0.2.2는 맞자마자 범위 효과를 만들었는데, TaCZ가 '맞았다'고 넘겨 놓고 안에서 무시하는 것
     * (쏜 사람 근처의 무언가)에도 반응해서 쏜 자리 바로 앞에 구름·막대가 생겼음 → 총알이 진짜로 사라질 때(onLeave) 마지막으로 맞은 자리에서 만듦
     */
    public static void noteHit(Entity bullet, Vec3 at) {
        if (bullet.level().isClientSide() || !bullet.getPersistentData().contains(HitEffects.AMMO)) return;
        CompoundTag t = bullet.getPersistentData();
        t.putDouble(HIT + "x", at.x); t.putDouble(HIT + "y", at.y); t.putDouble(HIT + "z", at.z);
    }

    /** 총알이 월드에서 빠질 때(맞아서 없어짐·수명 끝). 청크가 내려가서 빠지는 건 제외 */
    private static void onLeave(Entity bullet) {
        if (bullet.level().isClientSide() || !bullet.getPersistentData().contains(HitEffects.AMMO)) return;
        Entity.RemovalReason r = bullet.getRemovalReason();
        if (r == null || r == Entity.RemovalReason.UNLOADED_TO_CHUNK || r == Entity.RemovalReason.UNLOADED_WITH_PLAYER || r == Entity.RemovalReason.CHANGED_DIMENSION) return;
        CompoundTag t = bullet.getPersistentData();
        Vec3 at = t.contains(HIT + "x") ? new Vec3(t.getDouble(HIT + "x"), t.getDouble(HIT + "y"), t.getDouble(HIT + "z")) : bullet.position();
        onImpact(bullet, at);
    }

    /** 범위 효과 만들기. 한 총알에 한 번만 */
    public static void onImpact(Entity bullet, Vec3 at) {
        if (!(bullet.level() instanceof ServerLevel sl)) return;
        CompoundTag t = bullet.getPersistentData();
        if (!t.contains(HitEffects.AMMO) || t.getBoolean(DONE)) return;
        ResourceLocation vid = ResourceLocation.tryParse(t.getString(HitEffects.AMMO));
        RoundData.Kind k = RoundData.kindOf(vid);
        JsonObject a = RoundData.areaFor(vid);
        if (k == null || a == null) return;
        t.putBoolean(DONE, true);
        Entity own = bullet instanceof net.minecraft.world.entity.projectile.Projectile pr ? pr.getOwner() : null;
        Roundshift.LOG.info("[roundshift] 범위 효과 {} 자리 {} (총알 {}틱, 쏜 사람에서 {}칸)", vid, at, bullet.tickCount,
                own == null ? "?" : String.format(java.util.Locale.ROOT, "%.1f", Math.sqrt(at.distanceToSqr(own.position()))));
        String type = a.has("type") ? a.get("type").getAsString() : "cloud";
        double r = a.has("radius") ? a.get("radius").getAsDouble() : 4;
        int ticks = Math.round((a.has("seconds") ? a.get("seconds").getAsFloat() : 8f) * 20);
        boolean players = a.has("players") && a.get("players").getAsBoolean();
        double lure = a.has("lure_radius") ? a.get("lure_radius").getAsDouble() : 40;
        Entity owner = bullet instanceof net.minecraft.world.entity.projectile.Projectile p ? p.getOwner() : null;
        Entity marker = type.equals("lure") ? spawnMarker(sl, at) : null;
        Zone z = new Zone(sl, at, type, r, now + Math.max(1, ticks), k.effects(), players, lure, owner, marker, k.fireTicks(), k);
        if (k.raw() != null && k.raw().has("flare")) FlareLights.start(sl, at, k.raw().getAsJsonObject("flare"));
        if (type.equals("burst")) {
            apply(z);
            puff(z, ParticleTypes.EXPLOSION, 3);
            puff(z, colored(k), 40);
            return;
        }
        ZONES.add(z);
        if (type.equals("lure")) sl.playSound(null, at.x, at.y, at.z, SoundEvents.TRIDENT_HIT_GROUND, SoundSource.PLAYERS, 1.5f, 0.8f);
    }

    private static void tick() {
        now++;
        for (Iterator<Zone> it = ZONES.iterator(); it.hasNext(); ) {
            Zone z = it.next();
            if (now >= z.end() || !z.level().isLoaded(BlockPos.containing(z.pos()))) {
                if (z.marker() != null) z.marker().discard();
                it.remove();
                continue;
            }
            int age = z.end() - now;
            switch (z.type()) {
                case "cloud" -> {
                    if (age % 4 == 0) puff(z, GAS, (int) (z.radius() * 8)); // 0.2.2: 초록 가스(D)
                    if (age % 20 == 0) apply(z);
                }
                case "smoke" -> {
                    if (age % 3 == 0) { puff(z, ParticleTypes.CAMPFIRE_COSY_SMOKE, (int) (z.radius() * 3)); puff(z, ParticleTypes.LARGE_SMOKE, (int) (z.radius() * 4)); }
                    if (age % 10 == 0) { apply(z); blind(z); }
                }
                case "lure" -> {
                    if (age % 10 == 0) z.level().sendParticles(new DustParticleOptions(new Vector3f(1f, 0.1f, 0.1f), 1.2f), z.pos().x, z.pos().y + 0.9, z.pos().z, 3, 0.05, 0.05, 0.05, 0);
                    if (age % 30 == 0) {
                        z.level().playSound(null, z.pos().x, z.pos().y, z.pos().z, SoundEvents.NOTE_BLOCK_PLING.value(), SoundSource.PLAYERS, 3.0f, 1.6f);
                        z.level().sendParticles(ParticleTypes.NOTE, z.pos().x, z.pos().y + 1.2, z.pos().z, 1, 0, 0, 0, 0);
                        MobSensesBridge.emit(z.level(), "bell_ring", z.pos(), z.marker());
                    }
                    if (age % 20 == 0) lure(z);
                }
                default -> {}
            }
        }
    }

    private static boolean immune(LivingEntity e) { return e.getType().is(Tags.EntityTypes.BOSSES); }

    /** 0.5.0: 보스도 범위 안 효과를 받음(Effects가 줄임). 연막 눈가림·유인은 보스 제외 그대로 */
    private static List<LivingEntity> inside(Zone z, double r) {
        AABB box = new AABB(z.pos(), z.pos()).inflate(r);
        return z.level().getEntitiesOfClass(LivingEntity.class, box, e -> e.isAlive() && e.position().distanceToSqr(z.pos()) <= r * r);
    }

    private static void apply(Zone z) {
        for (LivingEntity e : inside(z, z.radius())) {
            if (e instanceof Player p && (!z.players() || p.isCreative() || p.isSpectator())) continue;
            if (z.fireTicks() > 0 && !e.fireImmune())   // 0.3.7: 소이 유탄 = 떨어진 곳 범위 안 몹에 불
                e.setRemainingFireTicks(Math.max(e.getRemainingFireTicks(), z.fireTicks()));
            if (z.kind() != null) Effects.apply(e, z.kind(), z.owner());   // 0.5.0: 자체 효과·보스 줄이기
        }
    }

    /** 연막: 안에 있는 몹은 목표를 잃고, 밖의 몹은 연기 안에 있는 목표를 놓침 */
    private static void blind(Zone z) {
        double r2 = z.radius() * z.radius();
        for (Mob m : z.level().getEntitiesOfClass(Mob.class, new AABB(z.pos(), z.pos()).inflate(z.radius() + 32), x -> x.getTarget() != null)) {
            boolean mobIn = m.position().distanceToSqr(z.pos()) <= r2;
            boolean targetIn = m.getTarget().position().distanceToSqr(z.pos()) <= r2;
            if ((mobIn || targetIn) && !immune(m)) m.setTarget(null);
        }
    }

    /** 유인: 범위 안 적대 몹 중 가까이 붙은 목표(10칸 안)가 없는 몹을 막대 쪽으로 걷게 */
    private static void lure(Zone z) {
        double r = z.lureRadius();
        for (Mob m : z.level().getEntitiesOfClass(Mob.class, new AABB(z.pos(), z.pos()).inflate(r), x -> x instanceof Enemy && x.isAlive())) {
            if (immune(m) || m.position().distanceToSqr(z.pos()) > r * r) continue;
            LivingEntity t = m.getTarget();
            if (t != null && t.isAlive() && m.distanceToSqr(t) < 100) continue;
            if (t != null) m.setTarget(null);
            if (m.position().distanceToSqr(z.pos()) > 4) m.getNavigation().moveTo(z.pos().x, z.pos().y, z.pos().z, 1.1);
        }
    }

    private static void puff(Zone z, ParticleOptions p, int n) {
        double s = z.radius() * 0.55;
        z.level().sendParticles(p, z.pos().x, z.pos().y + 0.8, z.pos().z, n, s, 0.7, s, 0.01);
    }

    private static ParticleOptions colored(RoundData.Kind k) {
        if (k.fireTicks() > 0) return ParticleTypes.FLAME;   // 0.3.7 소이 유탄
        return switch (k.id()) {   // 0.4.0: 둔화 = 연보라, 조명 = 연노랑
            case "slow" -> new DustParticleOptions(new Vector3f(0.75f, 0.6f, 0.95f), 1.5f);
            case "flare" -> new DustParticleOptions(new Vector3f(1.0f, 0.95f, 0.6f), 2.0f);
            default -> new DustParticleOptions(new Vector3f(0.92f, 0.92f, 0.92f), 1.5f);
        };
    }

    /** 떨어진 자리에 기울어진 막대(피뢰침 모양, 보이기만 하는 엔티티) */
    private static Entity spawnMarker(ServerLevel sl, Vec3 at) {
        try {
            Display.BlockDisplay d = EntityType.BLOCK_DISPLAY.create(sl);
            if (d == null) return null;
            d.moveTo(at.x, at.y, at.z, 0, 0);
            CompoundTag tag = d.saveWithoutId(new CompoundTag());
            tag.put("block_state", NbtUtils.writeBlockState(Blocks.LIGHTNING_ROD.defaultBlockState()));
            CompoundTag tr = new CompoundTag();
            tr.put("translation", floats(-0.3f, -0.35f, -0.3f));
            float s = (float) Math.sin(Math.toRadians(-14)), c = (float) Math.cos(Math.toRadians(-14));
            tr.put("left_rotation", floats(s, 0, 0, c));
            tr.put("right_rotation", floats(0, 0, 0, 1));
            tr.put("scale", floats(0.6f, 1.1f, 0.6f));
            tag.put("transformation", tr);
            d.load(tag);
            d.addTag(MARKER_TAG);
            sl.addFreshEntity(d);
            return d;
        } catch (RuntimeException e) {
            Roundshift.LOG.warn("[roundshift] 유인 막대 만들기 실패: {}", e.toString());
            return null;
        }
    }

    private static ListTag floats(float... v) {
        ListTag l = new ListTag();
        for (float f : v) l.add(FloatTag.valueOf(f));
        return l;
    }

    private static Holder<MobEffect> holder(ResourceLocation id) {
        if (id == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).map(r -> (Holder<MobEffect>) r).orElse(null);
    }
}
