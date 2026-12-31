package roundshift.mixin.magazines;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 클립 총에서 탄 빼기: 지금 든 종류로 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.network.UnloadGunMagPacket", remap = false)
public abstract class UnloadGunMixin {
    @ModifyVariable(method = "giveAmmo", at = @At("HEAD"), argsOnly = true, remap = false)
    private static ResourceLocation roundshift$kind(ResourceLocation id, ServerPlayer player) {
        return MagazinesBridge.unloaded(player.getMainHandItem(), id);
    }
}
