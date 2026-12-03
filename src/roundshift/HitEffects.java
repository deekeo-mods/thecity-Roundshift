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
 *   <li>상태이상(effects): 맞은 몹에 걸기. 효과가 게임에 없으면 fallback(있을 때만). 0.2.4부터 MPE 효과 탄은 MPE가 없으면 아예 꺼짐(Variants.V.enabled). 보스(c:bosses)는 안 걸림</li>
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
        if (k == null || k.effects().isEmpty()) return;
        if (target.getType().is(Tags.EntityTypes.BOSSES)) return;
        for (RoundData.Eff f : k.effects()) {
            Holder<MobEffect> h = holder(f.id());
            if (h == null) h = holder(f.fallback());
            if (h == null) continue;
            target.addEffect(new MobEffectInstance(h, f.ticks(), f.amp()), e.getSource().getEntity());
        }
    }

    private static Holder<MobEffect> holder(ResourceLocation id) {
        if (id == null) return null;
        return BuiltInRegistries.MOB_EFFECT.getHolder(id).map(r -> (Holder<MobEffect>) r).orElse(null);
    }
}
