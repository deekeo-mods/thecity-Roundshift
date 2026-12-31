package roundshift.mixin.magazines;

import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창 설명칸의 탄 이름: 변형탄이면 우리 이름 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.magazine.MagazineFamilySystem", remap = false)
public abstract class AmmoNameMixin {
    @Inject(method = "getAmmoDisplayName", at = @At("HEAD"), cancellable = true, remap = false)
    private static void roundshift$name(ResourceLocation id, CallbackInfoReturnable<String> cir) {
        if (id != null && roundshift.RoundData.variantInfo(id) != null) cir.setReturnValue(net.minecraft.ChatFormatting.stripFormatting(BuiltInRegistries.ITEM.get(id).getDescription().getString()));
    }
}
