package roundshift.mixin;

import com.tacz.guns.item.ModernKineticGunScriptAPI;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.MagazinesBridge;

/** 0.7.7: 장전할 때 탄이 실제로 들어가는 곳. TaCZ: Magazines가 있을 때만 일함(탄창 종류가 바뀌면 남은 탄 돌려주기) */
@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class ReloadScriptMixin {
    @Shadow private ItemStack itemStack;
    @Shadow private LivingEntity shooter;
    @Unique private MagazinesBridge.Before roundshift$before;

    @Inject(method = "consumeAmmoFromPlayer", at = @At("HEAD"), remap = false)
    private void roundshift$before(int need, CallbackInfoReturnable<Integer> cir) {
        roundshift$before = itemStack == null || shooter == null || shooter.level().isClientSide() ? null : MagazinesBridge.before(itemStack);
    }

    @Inject(method = "consumeAmmoFromPlayer", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$after(int need, CallbackInfoReturnable<Integer> cir) {
        MagazinesBridge.Before b = roundshift$before;
        roundshift$before = null;
        if (b == null) return;
        int got = cir.getReturnValueI(), now = MagazinesBridge.after(shooter, itemStack, b, got);
        if (now != got) cir.setReturnValue(now);
    }
}
