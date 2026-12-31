package roundshift.mixin.magazines;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 탄창 고르기 화면: 변형탄이 든 탄창에 종류 이름표 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.client.MagazineSelectorOverlay", remap = false)
public abstract class SelectorLabelMixin {
    @Redirect(method = "onRenderOverlay", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiGraphics;renderItem(Lnet/minecraft/world/item/ItemStack;II)V"), remap = false)
    private static void roundshift$label(GuiGraphics g, ItemStack s, int x, int y) {
        g.renderItem(s, x, y);
        roundshift.client.AmmoLabels.magazine(g, s, x, y);
    }
}
