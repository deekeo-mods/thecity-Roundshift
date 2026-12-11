package roundshift.mixin;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.modifier.CacheValue;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.RoundData;
import java.util.List;
import java.util.Map;
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** 쏠 때 총알 엔티티에 변형탄 id를 적어 둠(맞았을 때 효과·관통 감쇠용, HitEffects) */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletMixin {
    @Shadow(remap = false) private boolean isTracerAmmo;

    @Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;ZLcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/resource/pojo/data/gun/BulletData;)V",
            at = @At("RETURN"), remap = false)
    private void roundshift$tag(EntityType<? extends Projectile> type, Level level, LivingEntity shooter, ItemStack gun,
                                ResourceLocation a, ResourceLocation b, ResourceLocation c, boolean d,
                                GunData gunData, BulletData bulletData, CallbackInfo ci) {
        if (level == null || level.isClientSide() || gun == null) return;
        ResourceLocation v = RoundData.variantOf(gun);
        if (v == null) return;
        ((net.minecraft.world.entity.Entity) (Object) this).getPersistentData().putString(roundshift.HitEffects.AMMO, v.toString());
        // 0.2.7: 종류 데이터 "shot_noise"(예: +P = "explode") → 쏜 자리에 소리 하나 더(한 틱에 한 번)
        roundshift.RoundData.Kind k = RoundData.kindOf(v);
        // 0.4.0(D 12-11): 예광탄 = TaCZ 예광 궤적 켜기(이 값은 생성 패킷으로 클라이언트에 감 → 궤적 색은 총 데이터 tracer 색)
        if (k != null && k.tracer()) isTracerAmmo = true;
        if (k != null && k.shotNoise() != null && shooter != null && level instanceof net.minecraft.server.level.ServerLevel sl
                && shooter.getPersistentData().getLong("roundshift_noise_t") != level.getGameTime()) {
            shooter.getPersistentData().putLong("roundshift_noise_t", level.getGameTime());
            roundshift.MobSensesBridge.emit(sl, k.shotNoise(), shooter.position(), shooter);
        }
    }
}
