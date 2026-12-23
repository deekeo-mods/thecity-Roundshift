package roundshift;

import com.google.gson.JsonObject;
import io.netty.buffer.ByteBuf;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.damagesource.DamageType;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.Tags;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.joml.Vector3f;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * 0.5.0: Roundshift 자체 효과(D 12-11, MPE 안 씀). 바닐라 효과 임시(0.4.x)를 바꿈.
 * <ul>
 *   <li>출혈 roundshift:bleed — 1초마다 피해, <b>중첩</b>: 이미 출혈이면 단계 +1(최대 dot.max_level) + 시간 처음부터</li>
 *   <li>맹독 roundshift:venom — 1초마다 피해, 직접 피해라 언데드에게도 들어감</li>
 *   <li>취약 roundshift:vulnerable — 받는 모든 피해 +bonus(종류 데이터 vulnerable)</li>
 *   <li>둔화 roundshift:slowed — 이동 속도 ↓(공격 속도 ↓는 그 속성이 있는 몹·사람만)</li>
 *   <li>감전 roundshift:shocked — 전격탄 묶임: 못 움직이고 못 때림. 풀린 뒤 immune_seconds 동안 다시 안 걸림</li>
 *   <li>처형(종류 데이터 execute) · 누적(stack) · 기동(kill_speed) · 전격 연쇄(chain)는 효과 아이템 없이 여기서 계산</li>
 * </ul>
 * 보스(c:bosses)는 면역이 아니라 줄여서 받음(설정 boss_effect_scale), 면역은 설정 boss_immune 표에 적힌 것만.
 * 지속 피해는 맞은 몹의 무적 시간(invulnerableTime)을 건드리지 않음 → 총알 피해가 깎이지 않음.
 */
public final class Effects {
    public static final DeferredRegister<MobEffect> REG = DeferredRegister.create(Registries.MOB_EFFECT, Roundshift.ID);

    public static final DeferredHolder<MobEffect, MobEffect> BLEED = REG.register("bleed", () -> new Dot(0xA01020, "bleed"));
    public static final DeferredHolder<MobEffect, MobEffect> VENOM = REG.register("venom", () -> new Dot(0x7A2EA8, "venom"));
    public static final DeferredHolder<MobEffect, MobEffect> VULNERABLE = REG.register("vulnerable", () -> new Plain(0x8A8F3A));
    public static final DeferredHolder<MobEffect, MobEffect> SLOWED = REG.register("slowed", () -> new Plain(0xB7A0E6)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("slowed_move"), -0.35, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL)
            .addAttributeModifier(Attributes.ATTACK_SPEED, rl("slowed_attack"), -0.15, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
    public static final DeferredHolder<MobEffect, MobEffect> SHOCKED = REG.register("shocked", () -> new Shocked(0x35D6D0)
            .addAttributeModifier(Attributes.MOVEMENT_SPEED, rl("shocked_move"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));

    /** 머리 위 아이콘 순서(보내는 번호) */
    public static final List<DeferredHolder<MobEffect, MobEffect>> ICONS = List.of(BLEED, VENOM, VULNERABLE, SLOWED, SHOCKED);

    public static final ResourceKey<DamageType> BLEED_DMG = dmg("bleed"), VENOM_DMG = dmg("venom"), SHOCK_DMG = dmg("shock"), FIRE_DMG = dmg("fire_zone");

    private static final String BY = "roundshift_dot_by", DPS = "roundshift_dps_", VULN = "roundshift_vuln",
            SHOCK_OK = "roundshift_shock_ok", STK = "roundshift_stk", STK_T = "roundshift_stk_t", STK_BY = "roundshift_stk_by",
            STK_R = "roundshift_stk_r", STK_LV = "roundshift_stk_lv";
    /** 머리 위 아이콘 번호: 0~4 = ICONS, 5 = 누적(값 = 지금 +%) */
    public static final int ICON_STACK = 5;

    private Effects() {}

    private static ResourceLocation rl(String p) { return ResourceLocation.fromNamespaceAndPath(Roundshift.ID, p); }
    private static ResourceKey<DamageType> dmg(String p) { return ResourceKey.create(Registries.DAMAGE_TYPE, rl(p)); }

    public static void init(IEventBus modBus) {
        REG.register(modBus);
        NeoForge.EVENT_BUS.addListener(LivingIncomingDamageEvent.class, Effects::incoming);
        NeoForge.EVENT_BUS.addListener(LivingDeathEvent.class, Effects::death);
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Added.class, e -> { if (ours(e.getEffectInstance().getEffect())) dirty(e.getEntity()); });
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Remove.class, e -> { if (ours(e.getEffect())) dirty(e.getEntity()); });
        NeoForge.EVENT_BUS.addListener(MobEffectEvent.Expired.class, e -> { if (e.getEffectInstance() != null && ours(e.getEffectInstance().getEffect())) dirty(e.getEntity()); });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.StartTracking.class, e -> {
            if (e.getTarget() instanceof LivingEntity le && e.getEntity() instanceof ServerPlayer sp && hasAny(le))
                PacketDistributor.sendToPlayer(sp, state(le));
        });
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> flush());
    }

    // ------------------------------------------------------------------ 효과 종류

    private static class Plain extends MobEffect {
        Plain(int color) { super(MobEffectCategory.HARMFUL, color); }
    }

    /** 출혈·맹독: 1초마다 (단계 × 걸 때 적어 둔 초당 피해). 쏜 사람에게 처치가 돌아가게 쏜 사람을 적어 둠 */
    private static final class Dot extends MobEffect {
        private final String key;
        Dot(int color, String key) { super(MobEffectCategory.HARMFUL, color); this.key = key; }

        /** 0.5.1(D 12-12): 출혈은 0.5초마다(약하게 자주), 맹독은 1초마다 */
        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amp) { return duration % (key.equals("bleed") ? 10 : 20) == 0; }

        @Override
        public boolean applyEffectTick(LivingEntity e, int amp) {
            if (!(e.level() instanceof ServerLevel sl)) return true;
            CompoundTag t = e.getPersistentData();
            float per = t.contains(DPS + key) ? t.getFloat(DPS + key) : 1f;
            float amount = per * (amp + 1);
            if (amount <= 0) return true;
            Entity by = t.hasUUID(BY) ? sl.getEntity(t.getUUID(BY)) : null;
            hurtKeep(e, new DamageSource(sl.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE)
                    .getHolderOrThrow(key.equals("bleed") ? BLEED_DMG : VENOM_DMG), null, by), amount);
            if (key.equals("bleed"))
                sl.sendParticles(new DustParticleOptions(new Vector3f(0.6f, 0.02f, 0.02f), 1.0f), e.getX(), e.getY() + e.getBbHeight() * 0.6, e.getZ(),
                        2 + amp, e.getBbWidth() * 0.3, e.getBbHeight() * 0.25, e.getBbWidth() * 0.3, 0);
            return true;
        }
    }

    /** 감전(묶임): 길 찾기 멈춤 + 몸에서 전기 불꽃. 이동 속도는 속성으로 0 */
    private static final class Shocked extends MobEffect {
        Shocked(int color) { super(MobEffectCategory.HARMFUL, color); }

        @Override public boolean shouldApplyEffectTickThisTick(int duration, int amp) { return true; }

        @Override
        public boolean applyEffectTick(LivingEntity e, int amp) {
            if (e instanceof Mob m) {
                m.getNavigation().stop();
                m.setJumping(false);
                Vec3 v = m.getDeltaMovement();
                m.setDeltaMovement(v.x * 0.2, Math.min(v.y, 0), v.z * 0.2);
            }
            if (e.level() instanceof ServerLevel sl && e.tickCount % 4 == 0) {
                sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, e.getX(), e.getY() + e.getBbHeight() * 0.5, e.getZ(),
                        3, e.getBbWidth() * 0.4, e.getBbHeight() * 0.4, e.getBbWidth() * 0.4, 0.05);
                if (e.tickCount % 24 == 0)
                    sl.playSound(null, e.getX(), e.getY(), e.getZ(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.HOSTILE, 0.35f, 1.9f);
            }
            return true;
        }
    }

    /** 맞은 몹의 무적 시간을 그대로 두고 피해 주기(총알 피해가 깎이지 않게) */
    static void hurtKeep(LivingEntity e, DamageSource src, float amount) {
        int inv = e.invulnerableTime;
        e.invulnerableTime = 0;
        e.hurt(src, amount);
        e.invulnerableTime = inv;
    }

    // ------------------------------------------------------------------ 걸기

    public static boolean isBoss(LivingEntity e) { return e.getType().is(Tags.EntityTypes.BOSSES); }

    /** 설정 boss_immune 표에 이 몹 + 이 종류가 있는가 */
    public static boolean immune(LivingEntity e, String kind) {
        return RoundConfig.bossImmune().contains(BuiltInRegistries.ENTITY_TYPE.getKey(e.getType()) + "/" + kind);
    }

    static float num(JsonObject o, String key, float def) { return o.has(key) ? o.get(key).getAsFloat() : def; }

    /**
     * 0.7.2(설계방 12-23): 고정 피해 + 최대 체력 × share, 합친 값의 상한 cap(0 = 없음).
     * 보스(c:bosses)는 최대 체력 몫에 boss_effect_scale을 곱함(미니보스는 그대로 다 받음)
     */
    static float withHealth(LivingEntity e, float flat, float share, float cap) {
        float part = e.getMaxHealth() * share;
        if (isBoss(e)) part *= (float) RoundConfig.bossEffectScale();
        float v = flat + part;
        return cap > 0 ? Math.min(cap, v) : v;
    }

    private static int scaled(LivingEntity e, int ticks) {
        return isBoss(e) ? Math.max(10, Math.round(ticks * (float) RoundConfig.bossEffectScale())) : ticks;
    }

    /**
     * 변형탄 종류의 효과 걸기(맞은 몹·범위 안 몹). 출혈은 중첩, 취약은 bonus 적어 둠, 보스는 시간 줄임, 면역 표는 건너뜀.
     * 0.4.x의 바닐라 효과(effects에 minecraft:...)도 그대로 걸림
     */
    public static void apply(LivingEntity t, RoundData.Kind k, Entity owner) {
        if (t.level().isClientSide() || !t.isAlive() || immune(t, k.id())) return;
        JsonObject raw = k.raw() == null ? new JsonObject() : k.raw();
        boolean boss = isBoss(t);
        for (RoundData.Eff f : k.effects()) {
            Holder<MobEffect> h = holder(f.id());
            if (h == null) h = holder(f.fallback());
            if (h == null) continue;
            if (boss && h.is(MobEffects.GLOWING)) continue;   // 예광·조명 발광은 보스에게 안 씀(0.4와 같게)
            int amp = f.amp();
            if (isHolder(h, BLEED)) {
                // 0.5.1(D 12-12): 출혈 = 약한 지속 피해가 쌓이다가 burst_at 단계가 되면 팍 터짐(큰 피해 한 번, 출혈 지움)
                JsonObject dot = raw.has("dot") ? raw.getAsJsonObject("dot") : new JsonObject();
                int burstAt = dot.has("burst_at") ? dot.get("burst_at").getAsInt() : 0;
                int max = dot.has("max_level") ? dot.get("max_level").getAsInt() : 5;
                MobEffectInstance cur = t.getEffect(BLEED);
                if (cur != null) amp = cur.getAmplifier() + 1;
                if (burstAt > 0 && amp + 1 >= burstAt) {
                    // 0.7.2: 고정 + 최대 체력 몫(상한 burst_cap). 보스는 고정 몫도 줄임(0.5.1부터)
                    float flat = num(dot, "burst_damage", 15f);
                    if (boss) flat *= (float) RoundConfig.bossEffectScale();
                    float dmg = withHealth(t, flat, num(dot, "burst_max_health", 0f), num(dot, "burst_cap", 0f));
                    burst(t, dmg, owner, dot);
                    continue;
                }
                amp = Math.min(max - 1, amp);
            }
            if (raw.has("dot") && (isHolder(h, BLEED) || isHolder(h, VENOM))) {
                // per_tick = 효과가 한 번 돌 때 단계마다 피해(출혈 0.5초마다, 맹독 1초마다)
                // 0.7.2: 맹독은 + 최대 체력 몫(max_health, 상한 cap). 출혈 지속 피해는 고정 그대로
                JsonObject dot = raw.getAsJsonObject("dot");
                float per = withHealth(t, num(dot, "per_tick", 1f), num(dot, "max_health", 0f), num(dot, "cap", 0f));
                t.getPersistentData().putFloat(DPS + (isHolder(h, BLEED) ? "bleed" : "venom"), per);
                if (owner != null) t.getPersistentData().putUUID(BY, owner.getUUID());
            }
            t.addEffect(new MobEffectInstance(h, scaled(t, f.ticks()), amp), owner);
        }
        if (raw.has("vulnerable")) {
            JsonObject v = raw.getAsJsonObject("vulnerable");
            float bonus = v.has("bonus") ? v.get("bonus").getAsFloat() : 0.3f;
            if (boss) bonus *= (float) RoundConfig.bossEffectScale();
            int ticks = Math.round((v.has("seconds") ? v.get("seconds").getAsFloat() : 20f) * 20);
            float old = t.hasEffect(VULNERABLE) ? t.getPersistentData().getFloat(VULN) : 0f;
            t.getPersistentData().putFloat(VULN, Math.max(old, bonus));
            t.addEffect(new MobEffectInstance(VULNERABLE, scaled(t, ticks), 0), owner);
        }
    }

    /** 출혈 터짐: 출혈을 지우고 큰 피해 한 번 + 피 튀는 입자·소리 */
    private static void burst(LivingEntity t, float dmg, Entity owner, JsonObject dot) {
        t.removeEffect(BLEED);
        if (!(t.level() instanceof ServerLevel sl)) return;
        DamageSource src = new DamageSource(sl.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(BLEED_DMG), null, owner);
        hurtKeep(t, src, dmg);
        double y = t.getY() + t.getBbHeight() * 0.6;
        // 0.5.2(D 12-12): 터질 때 빨간 효과 크게 + 주변 몹에게 작은 범위 피해
        double r = dot.has("burst_radius") ? dot.get("burst_radius").getAsDouble() : 2.5;
        float splash = dmg * (dot.has("burst_splash") ? dot.get("burst_splash").getAsFloat() : 0.3f);
        var blood = new net.minecraft.core.particles.BlockParticleOption(ParticleTypes.BLOCK, net.minecraft.world.level.block.Blocks.REDSTONE_BLOCK.defaultBlockState());
        sl.sendParticles(blood, t.getX(), y, t.getZ(), 60, t.getBbWidth() * 0.4, t.getBbHeight() * 0.3, t.getBbWidth() * 0.4, 0.25);
        sl.sendParticles(new DustParticleOptions(new Vector3f(0.75f, 0.02f, 0.02f), 2.5f), t.getX(), y, t.getZ(), 50, t.getBbWidth() * 0.6, t.getBbHeight() * 0.4, t.getBbWidth() * 0.6, 0.1);
        for (int i = 0; i < 24; i++) {   // 바닥에 퍼지는 붉은 고리
            double a = Math.PI * 2 * i / 24;
            sl.sendParticles(new DustParticleOptions(new Vector3f(0.6f, 0.0f, 0.0f), 1.6f), t.getX() + Math.cos(a) * r, t.getY() + 0.2, t.getZ() + Math.sin(a) * r, 1, 0, 0, 0, 0);
        }
        sl.sendParticles(ParticleTypes.DAMAGE_INDICATOR, t.getX(), y, t.getZ(), 6, 0.3, 0.3, 0.3, 0.1);
        if (splash > 0 && r > 0)
            for (LivingEntity o : sl.getEntitiesOfClass(LivingEntity.class, t.getBoundingBox().inflate(r), x -> x != t && x != owner && x.isAlive()
                    && !(x instanceof Player) && x.distanceToSqr(t) <= r * r && (x instanceof Enemy || (x instanceof Mob m && owner != null && m.getTarget() == owner))))
                hurtKeep(o, src, splash);
        sl.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 0.5f);
        sl.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.SLIME_SQUISH, SoundSource.PLAYERS, 1.0f, 0.6f);
    }

    private static boolean isHolder(Holder<MobEffect> h, DeferredHolder<MobEffect, MobEffect> d) {
        return h.is(d.getKey());
    }

    private static Holder<MobEffect> holder(ResourceLocation id) {
        if (id == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).map(r -> (Holder<MobEffect>) r).orElse(null);
    }

    // ------------------------------------------------------------------ 피해 계산(취약·처형·누적·묶임)

    private static void incoming(LivingIncomingDamageEvent e) {
        LivingEntity t = e.getEntity();
        if (t.level().isClientSide()) return;
        // 묶인 몹은 못 때림(근접·쏜 화살 모두)
        if (e.getSource().getEntity() instanceof LivingEntity atk && atk != t && atk.hasEffect(SHOCKED)) { e.setCanceled(true); return; }
        Entity direct = e.getSource().getDirectEntity();
        ResourceLocation id = direct == null ? null : HitEffects.ammoOfPublic(direct);
        RoundData.Kind k = id == null ? null : RoundData.kindOf(id);
        if (k != null && k.raw() != null) {
            JsonObject raw = k.raw();
            if (raw.has("stack")) e.setAmount(e.getAmount() * stack(t, direct, raw.getAsJsonObject("stack")));
            if (raw.has("execute") && !immune(t, k.id())) {
                JsonObject x = raw.getAsJsonObject("execute");
                float below = x.has("below") ? x.get("below").getAsFloat() : 0.25f;
                float bonus = x.has("bonus") ? x.get("bonus").getAsFloat() : 1.5f;
                if (isBoss(t)) bonus *= (float) RoundConfig.bossEffectScale();
                // 0.5.2: 보통 몹은 맞고 나서 기준 아래면 바로 처형(executeAfter). 보스·사람은 처형 대신 이 추가 피해만
                if ((isBoss(t) || t instanceof Player) && t.getHealth() <= t.getMaxHealth() * below) {
                    e.setAmount(e.getAmount() * (1f + bonus));
                    if (t.level() instanceof ServerLevel sl) {
                        sl.sendParticles(ParticleTypes.ENCHANTED_HIT, t.getX(), t.getY() + t.getBbHeight() * 0.6, t.getZ(), 10, 0.3, 0.3, 0.3, 0.2);
                        sl.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 0.8f, 0.6f);
                    }
                }
            }
        }
        if (t.hasEffect(VULNERABLE)) {
            float b = t.getPersistentData().contains(VULN) ? t.getPersistentData().getFloat(VULN) : 0.3f;
            e.setAmount(e.getAmount() * (1f + b));
        }
    }

    public static final ResourceKey<DamageType> EXECUTE_DMG = dmg("execute");

    /**
     * 0.5.2(D 12-12): 처형 = 한 발 맞고 피해 계산이 끝난 뒤 체력이 기준(below) 아래면 그 자리에서 바로 처형(죽음) + 처형 효과.
     * 보스(c:bosses)·사람은 처형 안 됨(맞기 전 추가 피해만, incoming)
     */
    public static void executeAfter(LivingEntity t, RoundData.Kind k, Entity owner) {
        if (k.raw() == null || !k.raw().has("execute") || !t.isAlive() || isBoss(t) || t instanceof Player || immune(t, k.id())) return;
        if (!(t.level() instanceof ServerLevel sl)) return;
        JsonObject x = k.raw().getAsJsonObject("execute");
        float below = x.has("below") ? x.get("below").getAsFloat() : 0.25f;
        if (t.getHealth() > t.getMaxHealth() * below) return;
        double y = t.getY() + t.getBbHeight() * 0.6;
        sl.sendParticles(ParticleTypes.SOUL, t.getX(), y, t.getZ(), 18, t.getBbWidth() * 0.4, t.getBbHeight() * 0.3, t.getBbWidth() * 0.4, 0.06);
        sl.sendParticles(ParticleTypes.SWEEP_ATTACK, t.getX(), y, t.getZ(), 2, 0.2, 0.2, 0.2, 0);
        sl.sendParticles(new DustParticleOptions(new Vector3f(0.91f, 0.88f, 0.78f), 1.8f), t.getX(), y, t.getZ(), 30, t.getBbWidth() * 0.5, t.getBbHeight() * 0.4, t.getBbWidth() * 0.5, 0.05);
        sl.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.PLAYER_ATTACK_CRIT, SoundSource.PLAYERS, 1.0f, 0.5f);
        sl.playSound(null, t.getX(), t.getY(), t.getZ(), SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 2.0f, 0.8f);
        hurtKeep(t, new DamageSource(sl.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(EXECUTE_DMG), null, owner), t.getHealth() + 1000f);
    }

    /** 누적: 같은 사람이 같은 몹을 reset_seconds 안에 다시 맞히면 한 발마다 +per_hit(최대 max) */
    private static float stack(LivingEntity t, Entity bullet, JsonObject s) {
        float per = s.has("per_hit") ? s.get("per_hit").getAsFloat() : 0.1f, max = s.has("max") ? s.get("max").getAsFloat() : 0.5f;
        int reset = Math.round((s.has("reset_seconds") ? s.get("reset_seconds").getAsFloat() : 1f) * 20);
        Entity owner = bullet instanceof net.minecraft.world.entity.projectile.Projectile p ? p.getOwner() : null;
        int by = owner == null ? -1 : owner.getId();
        CompoundTag d = t.getPersistentData();
        long now = t.level().getGameTime();
        int n = (d.contains(STK) && d.getInt(STK_BY) == by && now - d.getLong(STK_T) <= reset) ? d.getInt(STK) + 1 : 0;
        // 산탄처럼 한 틱에 여러 알이 맞으면 한 번만 올림
        if (d.contains(STK_T) && d.getLong(STK_T) == now && d.getInt(STK_BY) == by) n = d.getInt(STK);
        d.putInt(STK, n); d.putLong(STK_T, now); d.putInt(STK_BY, by); d.putInt(STK_R, reset);
        d.putInt(STK_LV, Math.round(Math.min(max, n * per) * 100));
        dirty(t);   // 0.5.1: 머리 위 누적 표시
        return 1f + Math.min(max, n * per);
    }

    /** 기동: 이 탄으로 잡으면 쏜 사람 이동 속도 ↑ */
    private static void death(LivingDeathEvent e) {
        Entity direct = e.getSource().getDirectEntity();
        ResourceLocation id = direct == null ? null : HitEffects.ammoOfPublic(direct);
        RoundData.Kind k = id == null ? null : RoundData.kindOf(id);
        if (k == null || k.raw() == null || !k.raw().has("kill_speed")) return;
        if (!(e.getSource().getEntity() instanceof Player p)) return;
        JsonObject s = k.raw().getAsJsonObject("kill_speed");
        int ticks = Math.round((s.has("seconds") ? s.get("seconds").getAsFloat() : 2f) * 20);
        p.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SPEED, ticks, s.has("amplifier") ? s.get("amplifier").getAsInt() : 1, false, false, true));
    }

    // ------------------------------------------------------------------ 전격

    /** 묶을 수 있나(이미 묶였거나 풀린 뒤 다시 안 걸림 시간이면 false) */
    private static boolean canShock(LivingEntity e) {
        return !e.hasEffect(SHOCKED) && e.level().getGameTime() >= e.getPersistentData().getLong(SHOCK_OK);
    }

    private static boolean miniboss(LivingEntity e) {
        String tag = RoundConfig.minibossTag();
        return !tag.isEmpty() && e.getTags().contains(tag);
    }

    private static void bind(LivingEntity e, JsonObject c, Entity owner) {
        double sec = c.has("bind_seconds") ? c.get("bind_seconds").getAsDouble() : 7;
        double small = c.has("miniboss_seconds") ? c.get("miniboss_seconds").getAsDouble() : 2;
        if (isBoss(e)) sec = Math.min(small, sec * RoundConfig.bossEffectScale());
        else if (miniboss(e) || e instanceof Player) sec = small;
        int ticks = (int) Math.round(sec * 20);
        int free = (int) Math.round((c.has("immune_seconds") ? c.get("immune_seconds").getAsDouble() : 3) * 20);
        e.getPersistentData().putLong(SHOCK_OK, e.level().getGameTime() + ticks + free);
        e.addEffect(new MobEffectInstance(SHOCKED, ticks, 0), owner);
        if (e instanceof Mob m) m.setTarget(null);
    }

    /**
     * 전격 연쇄: 맞은 몹을 묶고, 거기서 가까운 안 묶인 적으로 번개가 targets-1번 튐(이미 묶였거나 다시 안 걸림 중인 몹은 건너뜀).
     * 튄 몹은 아주 작은 피해(damage) + 묶임. 보이는 곳(가림 없음)으로만 튐
     */
    public static void chain(LivingEntity hit, Entity bullet, RoundData.Kind k) {
        if (!(hit.level() instanceof ServerLevel sl) || k.raw() == null || !k.raw().has("chain")) return;
        JsonObject c = k.raw().getAsJsonObject("chain");
        int targets = c.has("targets") ? c.get("targets").getAsInt() : 5;
        double range = c.has("range") ? c.get("range").getAsDouble() : 6;
        float dmg = c.has("damage") ? c.get("damage").getAsFloat() : 1f;
        Entity owner = bullet instanceof net.minecraft.world.entity.projectile.Projectile p ? p.getOwner() : null;
        if (!immune(hit, k.id()) && canShock(hit)) bind(hit, c, owner);
        sl.playSound(null, hit.getX(), hit.getY(), hit.getZ(), SoundEvents.COPPER_BULB_TURN_ON, SoundSource.PLAYERS, 0.9f, 1.6f);
        Set<Integer> done = new HashSet<>();
        done.add(hit.getId());
        LivingEntity cur = hit;
        DamageSource src = new DamageSource(sl.registryAccess().registryOrThrow(Registries.DAMAGE_TYPE).getHolderOrThrow(SHOCK_DMG), null, owner);
        for (int i = 1; i < targets; i++) {
            final LivingEntity from = cur;
            final Entity own = owner;
            List<LivingEntity> near = sl.getEntitiesOfClass(LivingEntity.class, new AABB(from.position(), from.position()).inflate(range), en ->
                    en.isAlive() && en != own && !(en instanceof Player) && !done.contains(en.getId())
                            && (en instanceof Enemy || (en instanceof Mob m && own != null && m.getTarget() == own))
                            && en.distanceToSqr(from) <= range * range && canShock(en) && !immune(en, k.id()) && from.hasLineOfSight(en));
            LivingEntity next = null;
            double best = Double.MAX_VALUE;
            for (LivingEntity en : near) { double d = en.distanceToSqr(from); if (d < best) { best = d; next = en; } }
            if (next == null) break;
            done.add(next.getId());
            bolt(sl, mid(from), mid(next));
            hurtKeep(next, src, dmg);
            bind(next, c, owner);
            cur = next;
        }
    }

    private static Vec3 mid(Entity e) { return e.position().add(0, e.getBbHeight() * 0.55, 0); }

    private static final DustParticleOptions BOLT = new DustParticleOptions(new Vector3f(0.6f, 0.95f, 1.0f), 0.7f);

    /** 지그재그 번개 줄(작은 점들). 1.2칸마다 꺾임 */
    private static void bolt(ServerLevel sl, Vec3 a, Vec3 b) {
        Vec3 d = b.subtract(a);
        double len = d.length();
        if (len < 0.1) return;
        Vec3 dir = d.scale(1 / len);
        Vec3 up = Math.abs(dir.y) > 0.9 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
        Vec3 u = dir.cross(up).normalize(), v = dir.cross(u).normalize();
        int n = Math.max(2, (int) Math.ceil(len / 1.2));
        List<Vec3> pts = new ArrayList<>();
        pts.add(a);
        for (int i = 1; i < n; i++) {
            double j = 0.35;
            pts.add(a.add(dir.scale(len * i / n)).add(u.scale((sl.random.nextDouble() - 0.5) * 2 * j)).add(v.scale((sl.random.nextDouble() - 0.5) * 2 * j)));
        }
        pts.add(b);
        for (int i = 0; i + 1 < pts.size(); i++) {
            Vec3 p0 = pts.get(i), p1 = pts.get(i + 1);
            double l = p0.distanceTo(p1);
            for (double s = 0; s < l; s += 0.15) {
                Vec3 p = p0.add(p1.subtract(p0).scale(s / l));
                sl.sendParticles(BOLT, p.x, p.y, p.z, 1, 0, 0, 0, 0);
            }
            sl.sendParticles(ParticleTypes.ELECTRIC_SPARK, p1.x, p1.y, p1.z, 2, 0.05, 0.05, 0.05, 0.1);
        }
    }

    // ------------------------------------------------------------------ 머리 위 아이콘 보내기

    private static final Set<LivingEntity> DIRTY = new HashSet<>();

    private static boolean ours(Holder<MobEffect> h) {
        for (var d : ICONS) if (h.is(d.getKey())) return true;
        return false;
    }

    private static boolean hasAny(LivingEntity e) {
        for (var d : ICONS) if (e.hasEffect(d)) return true;
        return false;
    }

    private static void dirty(LivingEntity e) {
        if (!e.level().isClientSide()) synchronized (DIRTY) { DIRTY.add(e); }
    }

    private static void flush() {
        List<LivingEntity> l;
        synchronized (DIRTY) { if (DIRTY.isEmpty()) return; l = new ArrayList<>(DIRTY); DIRTY.clear(); }
        for (LivingEntity e : l) {
            if (e.isRemoved()) continue;
            IconPayload p = state(e);
            PacketDistributor.sendToPlayersTrackingEntity(e, p);
            if (e instanceof ServerPlayer sp) PacketDistributor.sendToPlayer(sp, p);
        }
    }

    /** 이 몹의 Roundshift 효과: [번호, 단계, 남은 틱]... */
    private static IconPayload state(LivingEntity e) {
        List<Integer> v = new ArrayList<>();
        for (int i = 0; i < ICONS.size(); i++) {
            MobEffectInstance m = e.getEffect(ICONS.get(i));
            if (m == null) continue;
            v.add(i); v.add(m.getAmplifier()); v.add(m.getDuration());
        }
        CompoundTag d = e.getPersistentData();
        if (d.contains(STK) && d.getInt(STK_LV) > 0) {
            long left = d.getInt(STK_R) - (e.level().getGameTime() - d.getLong(STK_T));
            if (left > 0) { v.add(ICON_STACK); v.add(d.getInt(STK_LV)); v.add((int) left); }
        }
        return new IconPayload(e.getId(), v.stream().mapToInt(Integer::intValue).toArray());
    }

    public record IconPayload(int entity, int[] data) implements CustomPacketPayload {
        public static final Type<IconPayload> TYPE = new Type<>(rl("icons"));
        public static final StreamCodec<ByteBuf, IconPayload> CODEC = StreamCodec.composite(
                ByteBufCodecs.VAR_INT, IconPayload::entity,
                ByteBufCodecs.VAR_INT.apply(ByteBufCodecs.list()).map(l -> l.stream().mapToInt(Integer::intValue).toArray(),
                        a -> java.util.Arrays.stream(a).boxed().toList()), IconPayload::data,
                IconPayload::new);
        @Override public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }

    static void registerPayload(PayloadRegistrar r) {
        r.playToClient(IconPayload.TYPE, IconPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> roundshift.client.EffectIcons.receive(p.entity(), p.data())));
    }

}
