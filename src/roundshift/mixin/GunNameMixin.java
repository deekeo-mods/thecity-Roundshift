package roundshift.mixin;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.modifier.CacheValue;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.RoundData;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;

/** 총 이름 뒤에 [변형탄 종류] (기본 탄이면 안 붙임) */
@Mixin(value = AbstractGunItem.class, remap = false)
public abstract class GunNameMixin {
    @Inject(method = "getName", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$tag(ItemStack stack, CallbackInfoReturnable<Component> cir) {
        try {
            ResourceLocation v = RoundData.variantOf(stack);
            roundshift.Variants.V info = RoundData.variantInfo(v);
            if (info == null) return;
            Component tag = Component.literal(" [").append(Component.translatable("roundshift.kind." + info.kind())).append("]").withStyle(ChatFormatting.YELLOW);
            cir.setReturnValue(cir.getReturnValue().copy().append(tag));
        } catch (RuntimeException ignored) {
        }
    }
}
