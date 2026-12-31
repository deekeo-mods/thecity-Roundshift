package roundshift.mixin.magazines;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창 채우기(클라이언트). 크리에이티브는 여기서 바로 채움 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.client.MagazineLoadingHandler", remap = false)
public abstract class LoadingHandlerMixin {
    @ModifyExpressionValue(method = {"creativeTransferInventoryRound", "isSessionStillValid"}, at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private static ResourceLocation roundshift$cursor(ResourceLocation base, LocalPlayer player) {
        var menu = Minecraft.getInstance().screen instanceof AbstractContainerScreen<?> s ? s.getMenu() : player.containerMenu;
        return MagazinesBridge.accept(base, menu.getCarried());
    }

    @ModifyExpressionValue(method = {"creativeLoadOneInHand", "hasCompatibleAmmo"}, at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private static ResourceLocation roundshift$hand(ResourceLocation base, LocalPlayer player) {
        return MagazinesBridge.acceptInHand(base, player.getMainHandItem(), player);
    }
}
