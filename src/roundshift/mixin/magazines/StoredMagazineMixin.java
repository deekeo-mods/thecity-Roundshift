package roundshift.mixin.magazines;

import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창이 총에 끼워지는 곳: 총의 탄 = 탄창의 탄 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.capability.GunMagazineCapability", remap = false)
public abstract class StoredMagazineMixin {
    @Shadow(remap = false) @Final private ItemStack gunStack;

    @Inject(method = "setStoredMagazine", at = @At("HEAD"), remap = false)
    private void roundshift$sync(ItemStack mag, CallbackInfo ci) {
        MagazinesBridge.onStore(gunStack, mag);
    }
}
