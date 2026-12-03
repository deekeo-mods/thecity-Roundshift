package roundshift.mixin;

import com.tacz.guns.entity.EntityKineticBullet;
import com.tacz.guns.util.TacHitResult;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.AreaZones;

/** 0.2.1: 총알이 블록·몹에 맞은 자리를 적어 둠 → 0.2.3: 총알이 실제로 사라질 때 마지막 자리에서 범위 효과(AreaZones) */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletHitMixin {
    @Inject(method = "onHitBlock", at = @At("HEAD"), remap = false)
    private void roundshift$block(BlockHitResult hit, Vec3 start, Vec3 end, CallbackInfo ci) {
        try { AreaZones.noteHit((net.minecraft.world.entity.Entity) (Object) this, hit.getLocation()); } catch (RuntimeException ignored) {}
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"), remap = false)
    private void roundshift$entity(TacHitResult hit, Vec3 start, Vec3 end, CallbackInfo ci) {
        try {
            // 0.2.2: TaCZ는 쏜 사람 자신에게 닿은 것도 여기로 넘기고 안에서 무시함 → 쏜 사람(과 탄 것)은 건너뜀
            net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this, hitE = hit.getEntity();
            net.minecraft.world.entity.Entity owner = ((net.minecraft.world.entity.projectile.Projectile) self).getOwner();
            if (hitE == null || owner != null && (hitE == owner || hitE.isPassengerOfSameVehicle(owner) || owner.hasPassenger(hitE))) return;
            AreaZones.noteHit(self, hit.getLocation());
        } catch (RuntimeException ignored) {}
    }
}
