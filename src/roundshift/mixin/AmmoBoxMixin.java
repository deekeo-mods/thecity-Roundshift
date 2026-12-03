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
import com.tacz.guns.item.AmmoBoxItem;

/** 탄박스: 총에 지금 들어가는 탄(기본 또는 변형)과 같은 탄이 든 상자만 */
@Mixin(value = AmmoBoxItem.class, remap = false)
public abstract class AmmoBoxMixin {
    public boolean isAmmoBoxOfGun(ItemStack gun, ItemStack box) {
        if (!(gun.getItem() instanceof IGun) || !(box.getItem() instanceof IAmmoBox iBox)) return false;
        if (iBox.isAllTypeCreative(box)) return true;
        ResourceLocation id = iBox.getAmmoId(box);
        if (id == null || id.equals(DefaultAssets.EMPTY_AMMO_ID)) return false;
        ResourceLocation want = RoundData.effectiveAmmo(gun);
        return want != null && want.equals(id);
    }

    /** 0.2.1: 탄박스에 변형탄을 넣고 뺄 때도 탄 정보를 찾게(그 구경 기본 탄 정보) */
    @Redirect(method = {"overrideStackedOnOther", "getBarWidth"}, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/TimelessAPI;getCommonAmmoIndex(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"), remap = false)
    private java.util.Optional<com.tacz.guns.resource.index.CommonAmmoIndex> roundshift$index(ResourceLocation id) {
        return RoundData.ammoIndex(id);
    }
}
