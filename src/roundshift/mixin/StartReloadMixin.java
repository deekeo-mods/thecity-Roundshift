package roundshift.mixin;

import com.tacz.guns.entity.shooter.ShooterDataHolder;
import com.tacz.guns.item.ModernKineticGunItem;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.MagazinesBridge;

/** 0.7.7: 크리에이티브에서 고른 탄창의 종류를 총에 적음(TaCZ: Magazines가 있을 때만) */
@Mixin(value = ModernKineticGunItem.class, remap = false)
public abstract class StartReloadMixin {
    @Inject(method = "startReload", at = @At("HEAD"), remap = false)
    private void roundshift$creative(ShooterDataHolder data, ItemStack gun, LivingEntity shooter, CallbackInfoReturnable<Boolean> cir) {
        MagazinesBridge.onCreativeReload(shooter, gun);
    }
}
