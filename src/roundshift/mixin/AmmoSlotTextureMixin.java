package roundshift.mixin;

import com.tacz.guns.client.resource.index.ClientAmmoIndex;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.client.BaseAmmoIcons;

/** 0.3.0: 기본 탄 칸 그림 → Roundshift 그림(설정 base_ammo_icons, BaseAmmoIcons) */
@Mixin(value = ClientAmmoIndex.class, remap = false)
public abstract class AmmoSlotTextureMixin {
    @Inject(method = "getSlotTextureLocation", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$slot(CallbackInfoReturnable<ResourceLocation> cir) {
        try {
            ResourceLocation r = BaseAmmoIcons.replace(cir.getReturnValue());
            if (r != cir.getReturnValue()) cir.setReturnValue(r);
        } catch (RuntimeException ignored) {}
    }
}
