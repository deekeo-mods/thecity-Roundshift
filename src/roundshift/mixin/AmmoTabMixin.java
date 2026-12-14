package roundshift.mixin;

import com.tacz.guns.item.AmmoItem;
import net.minecraft.core.NonNullList;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.BaseAmmoCheck;

/** 0.7.0 (D 12-14): 숨김인 새 구경 기본 탄(roundshift:10mm 등)을 TaCZ 탄 창작 탭에서 뺌 → JEI 목록에서도 빠짐 */
@Mixin(value = AmmoItem.class, remap = false)
public abstract class AmmoTabMixin {
    @Inject(method = "fillItemCategory", at = @At("RETURN"), remap = false)
    private static void roundshift$hideExtra(CallbackInfoReturnable<NonNullList<ItemStack>> cir) {
        try {
            NonNullList<ItemStack> l = cir.getReturnValue();
            l.removeIf(s -> s.getItem() instanceof AmmoItem a && BaseAmmoCheck.hiddenBase(a.getAmmoId(s)));
        } catch (RuntimeException ignored) {}
    }
}
