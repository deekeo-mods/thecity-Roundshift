package roundshift.mixin.magazines;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmoBox;
import net.minecraft.world.inventory.Slot;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창 아이템: 같은 구경 변형탄 받기 · 든 종류 지키기 · 빈 탄창은 종류 없음 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.item.MagazineItem", remap = false)
public abstract class MagazineItemMixin {
    @ModifyExpressionValue(method = "overrideStackedOnOther", at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private ResourceLocation roundshift$fromSlot(ResourceLocation base, ItemStack mag, Slot slot) {
        return MagazinesBridge.accept(base, slot.getItem());
    }

    @ModifyExpressionValue(method = "overrideOtherStackedOnMe", at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private ResourceLocation roundshift$fromCursor(ResourceLocation base, ItemStack mag, ItemStack held) {
        return MagazinesBridge.accept(base, held);
    }

    @Inject(method = "setAmmoId", at = @At("HEAD"), cancellable = true, remap = false)
    private void roundshift$keep(ItemStack mag, ResourceLocation id, CallbackInfo ci) {
        if (MagazinesBridge.keepLoaded((IAmmoBox) this, mag, id)) ci.cancel();
    }

    @Inject(method = "setAmmoCount", at = @At("RETURN"), remap = false)
    private void roundshift$clear(ItemStack mag, int count, CallbackInfo ci) {
        if (count <= 0) ((IAmmoBox) this).setAmmoId(mag, DefaultAssets.EMPTY_AMMO_ID);
    }

    /** 다 쓴 클립에 예전 종류가 남아 다른 탄을 못 넣던 것 */
    @Inject(method = "getAmmoId", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$empty(ItemStack mag, CallbackInfoReturnable<ResourceLocation> cir) {
        if (((IAmmoBox) this).getAmmoCount(mag) <= 0) cir.setReturnValue(DefaultAssets.EMPTY_AMMO_ID);
    }

    @Inject(method = "isAmmoBoxOfGun", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$sameKind(ItemStack gun, ItemStack mag, CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ() && MagazinesBridge.rejects(gun, mag)) cir.setReturnValue(false);
    }
}
