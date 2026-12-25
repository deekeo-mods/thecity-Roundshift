package roundshift.mixin;

import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.RoundData;

/**
 * 0.7.3: [TaCZ] Applied Ammo Box(선택 연동, 없으면 그냥 넘어감)의 무선 탄박스.
 * 그 모드는 손에 든 총의 기본 탄만 AE2 저장망에서 찾음 → 변형탄이 골라져 있으면 그 변형탄을 찾게.
 * 기본 탄일 때는 원래 코드 그대로.
 */
@Pseudo
@Mixin(targets = "com.nanaios.applied_ammo_box.item.WirelessAmmoBoxItem", remap = false)
public abstract class WirelessAmmoBoxMixin {
    @Inject(method = "updateAmmoId", at = @At("HEAD"), cancellable = true, remap = false, require = 0)
    private void roundshift$variant(ItemStack ammoBox, ItemStack gun, CallbackInfoReturnable<Boolean> cir) {
        ResourceLocation variant = RoundData.variantOf(gun);
        if (variant == null || !(ammoBox.getItem() instanceof IAmmoBox box)) return;
        boolean changed = !variant.equals(box.getAmmoId(ammoBox));
        if (changed) box.setAmmoId(ammoBox, variant);
        cir.setReturnValue(changed);
    }
}
