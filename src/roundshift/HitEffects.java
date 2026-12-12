package roundshift;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

import java.util.Arrays;

/**
 * 0.2.0: 변형탄이 맞았을 때.
 * <ul>
 *   <li>총알 엔티티에 쏠 때 탄 id를 적어 둠(mixin/BulletMixin) → 여기서 읽음</li>
 *   <li>관통 감쇠(pierce_falloff): 같은 총알이 두 번째·세 번째 몹을 맞힐 때마다 피해 × 값(AP, D 12-03)</li>
 *   <li>0.3.0 분열(fragment, D 12-09): 맞은 몹 뒤쪽으로 원뿔 모양 파편 → 근처 몹에 작은 피해(유사 산탄). 파편 피해는 직접 맞는 엔티티가 없어서 다시 분열하지 않음</li>
 *   <li>상태이상(effects): 맞은 몹에 걸기 → 0.5.0부터 {@link Effects#apply}(자체 효과, 보스는 줄여서, 면역 표)</li>
 * </ul>
 */
public final class HitEffects {
    public static final String AMMO = "roundshift_ammo", HITS = "roundshift_hits";

    private HitEffects() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, HitEffects::incoming);
        NeoForge.EVENT_BUS.addListener(LivingDamageEvent.Post.class, HitEffects::after);
    }

    private static ResourceLocation ammoOf(Entity bullet) {
        if (bullet == null) return null;
        CompoundTag t = bullet.getPersistentData();
        return t.contains(AMMO) ? ResourceLocation.tryParse(t.getString(AMMO)) : null;
    }

    private static void incoming(LivingIncomingDamageEvent e) {
        Entity b = e.getSource().getDirectEntity();
        ResourceLocation id = ammoOf(b);
        if (id == null) return;
        RoundData.Kind k = RoundData.kindOf(id);
        if (k == null || k.falloff() >= 1f) return;
        // 몇 번째로 맞은 몹인가(같은 몹이 한 발에 피해를 두 번 받을 수 있어서 몹 번호로 셈)
        CompoundTag t = b.getPersistentData();
        int[] hit = t.getIntArray(HITS);
        int me = e.getEntity().getId(), order = -1;
        for (int i = 0; i < hit.length; i++) if (hit[i] == me) { order = i; break; }
        if (order < 0) {
            order = hit.length;
            hit = Arrays.copyOf(hit, hit.length + 1);
            hit[order] = me;
            t.putIntArray(HITS, hit);
        }
        if (order > 0) e.setAmount(e.getAmount() * (float) Math.pow(k.falloff(), order));
    }

    private static void after(LivingDamageEvent.Post e) {
        LivingEntity target = e.getEntity();
        if (target.level().isClientSide() || !target.isAlive()) return;
        ResourceLocation id = ammoOf(e.getSource().getDirectEntity());
        if (id == null) return;
        RoundData.Kind k = RoundData.kindOf(id);
        if (k == null) return;
        if (k.fragment() != null && !inFrag) {
            try { fragment(target, e.getSource().getDirectEntity(), k.fragment(), e.getOriginalDamage()); }
            catch (RuntimeException ex) { Roundshift.LOG.warn("[roundshift] 분열 파편 실패: {}", ex.toString()); }
        }
        // 0.3.7(D 12-10): 소이탄 불이 금방 꺼짐 → TaCZ ignite(짧게 붙음) 뒤에 fire_seconds만큼 이어서 탐(이미 더 오래 타면 그대로)
        if (k.fireTicks() > 0 && !target.fireImmune() && target.isAlive()) {
            target.setRemainingFireTicks(Math.max(target.getRemainingFireTicks(), k.fireTicks()));
        }
        if (k.raw() != null && k.raw().has("push")) {
            try { push(target, e.getSource().getDirectEntity(), k.raw().getAsJsonObject("push")); }
            catch (RuntimeException ex) { Roundshift.LOG.warn("[roundshift] 하드캐스트 밀기 실패: {}", ex.toString()); }
        }
        // 0.5.0: 자체 효과(출혈 중첩·맹독·취약·둔화) + 전격 연쇄. 보스는 줄여서(Effects)
        try {
            Effects.apply(target, k, e.getSource().getEntity());
            if (k.raw() != null && k.raw().has("chain")) Effects.chain(target, e.getSource().getDirectEntity(), k);
            Effects.executeAfter(target, k, e.getSource().getEntity());
        } catch (RuntimeException ex) { Roundshift.LOG.warn("[roundshift] 효과 실패: {}", ex.toString()); }
    }

    /** 0.5.0: 총알에 적어 둔 변형탄 id(Effects가 씀) */
    public static ResourceLocation ammoOfPublic(Entity bullet) { return ammoOf(bullet); }

    private static boolean inFrag;
    public static final net.minecraft.resources.ResourceKey<net.minecraft.world.damagesource.DamageType> FRAGMENT =
            net.minecraft.resources.ResourceKey.create(net.minecraft.core.registries.Registries.DAMAGE_TYPE, ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "fragment"));

    /**
     * 0.3.0 분열탄: 총알이 날아가던 방향(뒤쪽)으로 원뿔 모양 파편 count줄, 길이 range칸, 반각 cone도.
     * 줄마다 처음 닿는 살아 있는 몹 하나에 (총알 원래 피해 × damage). 블록에 막힘. 쏜 사람·플레이어·이미 맞은 몹은 제외
     */
    private static void fragment(LivingEntity target, Entity bullet, com.google.gson.JsonObject f, float baseDamage) {
        if (!(target.level() instanceof net.minecraft.server.level.ServerLevel sl) || bullet == null) return;
        int count = f.has("count") ? f.get("count").getAsInt() : 6;
        double range = f.has("range") ? f.get("range").getAsDouble() : 4.0;
        double cone = Math.toRadians(f.has("cone") ? f.get("cone").getAsDouble() : 35.0);
        float dmg = baseDamage * (f.has("damage") ? f.get("damage").getAsFloat() : 0.35f);
        if (count <= 0 || range <= 0 || dmg <= 0) return;
        net.minecraft.world.phys.Vec3 dir = bullet.getDeltaMovement();
        if (dir.lengthSqr() < 1e-6) dir = target.position().subtract(bullet.position());
        if (dir.lengthSqr() < 1e-6) return;
        dir = dir.normalize();
        net.minecraft.world.phys.Vec3 origin = target.getBoundingBox().getCenter().add(dir.scale(target.getBbWidth() * 0.5 + 0.05));
        // 방향에 수직인 두 축
        net.minecraft.world.phys.Vec3 up = Math.abs(dir.y) > 0.9 ? new net.minecraft.world.phys.Vec3(1, 0, 0) : new net.minecraft.world.phys.Vec3(0, 1, 0);
        net.minecraft.world.phys.Vec3 u = dir.cross(up).normalize(), v = dir.cross(u).normalize();
        Entity owner = bullet instanceof net.minecraft.world.entity.projectile.Projectile p ? p.getOwner() : null;
        net.minecraft.world.damagesource.DamageSource src = new net.minecraft.world.damagesource.DamageSource(
                sl.registryAccess().registryOrThrow(net.minecraft.core.registries.Registries.DAMAGE_TYPE).getHolderOrThrow(FRAGMENT), null, owner);
        java.util.Set<Integer> done = new java.util.HashSet<>();
        done.add(target.getId());
        net.minecraft.util.RandomSource r = sl.random;
        int hits = 0;
        for (int i = 0; i < count; i++) {
            double a = cone * Math.sqrt(r.nextDouble()), ph = r.nextDouble() * Math.PI * 2;
            net.minecraft.world.phys.Vec3 d = dir.scale(Math.cos(a)).add(u.scale(Math.cos(ph) * Math.sin(a))).add(v.scale(Math.sin(ph) * Math.sin(a)));
            net.minecraft.world.phys.Vec3 end = origin.add(d.scale(range));
            var bh = sl.clip(new net.minecraft.world.level.ClipContext(origin, end, net.minecraft.world.level.ClipContext.Block.COLLIDER, net.minecraft.world.level.ClipContext.Fluid.NONE, bullet));
            if (bh.getType() != net.minecraft.world.phys.HitResult.Type.MISS) end = bh.getLocation();
            final Entity own = owner;
            var eh = net.minecraft.world.entity.projectile.ProjectileUtil.getEntityHitResult(sl, bullet, origin, end,
                    new net.minecraft.world.phys.AABB(origin, end).inflate(0.5),
                    en -> en instanceof LivingEntity le && le.isAlive() && en != own && !(en instanceof net.minecraft.world.entity.player.Player) && !done.contains(en.getId()), 0.3f);
            if (eh != null) end = eh.getLocation();
            // 파편 줄 표시
            double len = end.distanceTo(origin);
            for (double t = 0.4; t < len; t += 0.6) {
                net.minecraft.world.phys.Vec3 pt = origin.add(d.scale(t));
                sl.sendParticles(net.minecraft.core.particles.ParticleTypes.CRIT, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
            if (eh != null && eh.getEntity() instanceof LivingEntity le) {
                done.add(le.getId());
                le.invulnerableTime = 0;
                inFrag = true;
                try { if (le.hurt(src, dmg)) hits++; } finally { inFrag = false; }
            }
        }
        if (DEBUG_LOGS > 0) {
            DEBUG_LOGS--;
            Roundshift.LOG.info("[roundshift] 분열: 파편 {}줄, 피해 {}씩, 맞은 몹 {}", count, String.format("%.2f", dmg), hits);
        }
    }

    private static int DEBUG_LOGS = 3;

    private static Holder<MobEffect> holder(ResourceLocation id) {
        if (id == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).map(r -> (Holder<MobEffect>) r).orElse(null);
    }

    /**
     * 0.4.1(D 12-12) 하드캐스트: TaCZ 넉백은 넉백 저항(철골램 100%)에 막힘 → 저항만큼 따로 밀어 줌.
     * 보통 좀비(저항 0)는 TaCZ 넉백 그대로, 철골램은 strength만큼. 보스는 boss_scale배 + boss_cooldown초에 한 번
     */
    private static void push(LivingEntity target, Entity bullet, com.google.gson.JsonObject p) {
        if (bullet == null || !target.isAlive()) return;
        double res = target.getAttributeValue(net.minecraft.world.entity.ai.attributes.Attributes.KNOCKBACK_RESISTANCE);
        if (res <= 0) return;
        double str = (p.has("strength") ? p.get("strength").getAsDouble() : 0.9) * Math.min(1.0, res);
        // 0.4.1(D 12-12): 산탄 8알이 각각 밀어서 100칸 날아감 → 한 몹은 0.25초에 한 번만(보스는 boss_cooldown초), 속도는 더하지 않고 정해 줌
        boolean boss = target.getType().is(Tags.EntityTypes.BOSSES);
        long now = target.level().getGameTime();
        int cd = boss ? (int) Math.round((p.has("boss_cooldown") ? p.get("boss_cooldown").getAsDouble() : 1.0) * 20) : 5;
        if (target.getPersistentData().contains(PUSH_T) && now - target.getPersistentData().getLong(PUSH_T) < cd) return;
        target.getPersistentData().putLong(PUSH_T, now);
        if (boss) str *= p.has("boss_scale") ? p.get("boss_scale").getAsDouble() : 0.5;
        net.minecraft.world.phys.Vec3 d = bullet.getDeltaMovement();
        d = new net.minecraft.world.phys.Vec3(d.x, 0, d.z);
        if (d.lengthSqr() < 1e-6) return;
        d = d.normalize().scale(str);
        net.minecraft.world.phys.Vec3 v = target.getDeltaMovement();
        target.setDeltaMovement(d.x, Math.max(v.y, Math.min(0.2, str * 0.25)), d.z);
        target.hurtMarked = true;
    }

    private static final String PUSH_T = "roundshift_push_t";
}
