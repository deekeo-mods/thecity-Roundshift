package roundshift.mixin.magazines;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창을 손에 들고 한 발씩 넣기(서버) */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.network.LoadOneFromHandPacket", remap = false)
public abstract class HandLoadMixin {
    @ModifyExpressionValue(method = "lambda$handle$0", at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/magazine/MagazineFamilySystem;getAmmoTypeForFamily(Ljava/lang/String;)Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private static ResourceLocation roundshift$hand(ResourceLocation base, IPayloadContext ctx) {
        Player p = ctx.player();
        return MagazinesBridge.acceptInHand(base, p.getMainHandItem(), p);
    }
}
