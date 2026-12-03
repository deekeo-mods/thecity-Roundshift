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
import com.tacz.guns.resource.modifier.AttachmentCacheProperty;

/** TaCZ 부착물 계산에 변형탄 수치를 보이지 않는 부착물처럼 넣음 */
@Mixin(value = AttachmentCacheProperty.class, remap = false)
public abstract class CacheMixin {
    @Shadow @Final private Map<String, CacheValue> cacheValues;
    @Shadow @Final private Map<String, List<?>> cacheModifiers;

    @Inject(method = "eval", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/AttachmentDataUtils;getAllAttachmentData(Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;Ljava/util/function/Consumer;)V", shift = At.Shift.AFTER), remap = false)
    private void roundshift$addAmmo(ItemStack gun, GunData data, CallbackInfo ci) {
        RoundData.applyToCache(gun, cacheValues, cacheModifiers);
    }
}
