package roundshift.mixin;

import net.minecraft.client.KeyMapping;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** 0.7.8: 휠 키(꾹)와 TaCZ 장전 키는 기본이 같은 R(짧게/꾹으로 나뉨) → 이 둘끼리만 조작 설정의 빨간 겹침 표시를 안 함 */
@Mixin(KeyMapping.class)
public abstract class KeyMappingMixin {
    @Inject(method = "same", at = @At("HEAD"), cancellable = true)
    private void roundshift$sharedKey(KeyMapping other, CallbackInfoReturnable<Boolean> cir) {
        if (roundshift.client.WheelKeys.sharedPair((KeyMapping) (Object) this, other)) cir.setReturnValue(false);
    }
}
