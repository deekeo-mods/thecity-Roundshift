package roundshift.mixin;

import com.tacz.guns.network.message.ClientMessageAmmoStorageInteract;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;
import roundshift.RoundData;

/** 0.7.4: 총을 들고 탄통에 상호작용 키 = "지금 총의 탄 한 묶음 꺼내기" → 변형탄이 골라져 있으면 그 변형탄을 꺼냄 */
@Mixin(value = ClientMessageAmmoStorageInteract.class, remap = false)
public abstract class AmmoStoragePickupMixin {
    @ModifyVariable(method = "lambda$handle$2", at = @At("STORE"), ordinal = 0, remap = false)
    private static ResourceLocation roundshift$selected(ResourceLocation ammo, IPayloadContext context, ClientMessageAmmoStorageInteract message) {
        ResourceLocation variant = RoundData.variantOf(context.player().getMainHandItem());
        return variant != null ? variant : ammo;
    }
}
