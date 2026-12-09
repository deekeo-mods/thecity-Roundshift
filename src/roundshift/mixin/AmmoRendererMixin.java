package roundshift.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.client.renderer.item.AmmoItemRenderer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.client.BaseAmmoIcons;

/** 0.3.0: TaCZ 탄 아이템을 그리는 동안 그 탄 id를 적어 둠(기본탄 그림 바꾸기용, BaseAmmoIcons) */
@Mixin(value = AmmoItemRenderer.class, remap = false)
public abstract class AmmoRendererMixin {
    @Inject(method = "renderByItem", at = @At("HEAD"), remap = false)
    private void roundshift$begin(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay, CallbackInfo ci) {
        BaseAmmoIcons.current = ctx == ItemDisplayContext.GUI && stack.getItem() instanceof IAmmo a ? a.getAmmoId(stack) : null;
    }

    @Inject(method = "renderByItem", at = @At("RETURN"), remap = false)
    private void roundshift$end(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buf, int light, int overlay, CallbackInfo ci) {
        BaseAmmoIcons.current = null;
    }
}
