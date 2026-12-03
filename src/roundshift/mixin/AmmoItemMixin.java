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
import com.tacz.guns.item.AmmoItem;

/** TaCZ 기본 탄: 총에 변형탄이 골라져 있으면 장전에 안 쓰임(기본 탄일 때만 씀) */
@Mixin(value = AmmoItem.class, remap = false)
public abstract class AmmoItemMixin {
    public boolean isAmmoOfGun(ItemStack gun, ItemStack ammo) {
        if (!(gun.getItem() instanceof IGun) || !(ammo.getItem() instanceof IAmmo iAmmo)) return false;
        ResourceLocation want = RoundData.effectiveAmmo(gun);
        return want != null && want.equals(iAmmo.getAmmoId(ammo));
    }
}
