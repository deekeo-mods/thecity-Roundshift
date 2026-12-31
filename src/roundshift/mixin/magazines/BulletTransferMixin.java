package roundshift.mixin.magazines;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 인벤토리에서 한 발씩 넣기(서버) */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.network.BulletTransferPacket", remap = false)
public abstract class BulletTransferMixin {
    @ModifyExpressionValue(method = "handleLoad", at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private static ResourceLocation roundshift$cursor(ResourceLocation base, ServerPlayer player, AbstractContainerMenu menu) {
        return MagazinesBridge.accept(base, menu.getCarried());
    }
}
