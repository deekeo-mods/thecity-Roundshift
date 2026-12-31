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
import com.tacz.guns.util.GunAmmoUnloadHelper;

/** 탄 빼기: 지금 들어 있는 탄 종류로 돌려줌 */
@Mixin(value = GunAmmoUnloadHelper.class, remap = false)
public abstract class UnloadMixin {
    @Redirect(method = "unloadAmmo", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/GunData;getAmmoId()Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private static ResourceLocation roundshift$loaded(GunData data, LivingEntity shooter, ItemStack gun, AbstractGunItem item, CommonGunIndex index, boolean barrel, int amount) {
        ResourceLocation eff = RoundData.effectiveAmmo(gun);
        return eff != null ? eff : data.getAmmoId();
    }

    /** 0.7.7: TaCZ: Magazines의 탄창도 탄박스로 보여서, 뺀 탄을 탄창에 넘치게 넣어 사라지지 않게 건너뜀 */
    @Redirect(method = "returnToAmmoBoxes", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/item/IAmmoBox;isAllTypeCreative(Lnet/minecraft/world/item/ItemStack;)Z"), remap = false)
    private static boolean roundshift$notMagazine(com.tacz.guns.api.item.IAmmoBox box, ItemStack s) {
        return box.isAllTypeCreative(s) || roundshift.MagazinesBridge.isMagazine(s);
    }

    /** 0.2.1: 변형탄도 탄 정보를 찾게(없으면 탄 빼기가 그냥 끝남) */
    @Redirect(method = "unloadAmmo", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/TimelessAPI;getCommonAmmoIndex(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"), remap = false)
    private static java.util.Optional<com.tacz.guns.resource.index.CommonAmmoIndex> roundshift$index(ResourceLocation id) {
        return RoundData.ammoIndex(id);
    }
}
