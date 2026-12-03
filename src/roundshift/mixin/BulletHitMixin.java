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

/** 0.2.1: 총알이 블록·몹에 맞은 자리 → 범위 효과(최루·연막·유인·공포/속박 유탄) */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletHitMixin {
    @Inject(method = "onHitBlock", at = @At("HEAD"), remap = false)
    private void roundshift$block(BlockHitResult hit, Vec3 start, Vec3 end, CallbackInfo ci) {
        try { AreaZones.onImpact((net.minecraft.world.entity.Entity) (Object) this, hit.getLocation()); } catch (RuntimeException ignored) {}
    }

    @Inject(method = "onHitEntity", at = @At("HEAD"), remap = false)
    private void roundshift$entity(TacHitResult hit, Vec3 start, Vec3 end, CallbackInfo ci) {
        try { AreaZones.onImpact((net.minecraft.world.entity.Entity) (Object) this, hit.getEntity().position()); } catch (RuntimeException ignored) {}
    }
}
