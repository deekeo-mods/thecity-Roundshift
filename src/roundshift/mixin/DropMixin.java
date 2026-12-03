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


/** 총 버릴 때 탄 떨구기: 지금 들어 있는 탄 종류로 */
@Mixin(value = AbstractGunItem.class, remap = false)
public abstract class DropMixin {
    @Redirect(method = "lambda$dropAllAmmo$4", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;getAmmoId()Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private ResourceLocation roundshift$loaded(GunData data, ItemStack gun, int count, Player player, CommonGunIndex index) {
        ResourceLocation eff = RoundData.effectiveAmmo(gun);
        return eff != null ? eff : data.getAmmoId();
    }

    /** 0.2.1: 변형탄도 탄 정보를 찾게 */
    @Redirect(method = "lambda$dropAllAmmo$4", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/TimelessAPI;getCommonAmmoIndex(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"), remap = false)
    private java.util.Optional<com.tacz.guns.resource.index.CommonAmmoIndex> roundshift$index(ResourceLocation id) {
        return RoundData.ammoIndex(id);
    }
}
