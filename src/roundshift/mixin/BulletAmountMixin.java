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
import com.tacz.guns.item.ModernKineticGunScriptAPI;

/** 한 번에 나가는 총알 수(펠릿): 종류 데이터 bullet_amount가 있으면 그 값(슬러그 1발, 산탄 여러 발) */
@Mixin(value = ModernKineticGunScriptAPI.class, remap = false)
public abstract class BulletAmountMixin {
    @Shadow private ItemStack itemStack;

    @Redirect(method = "shootOnce", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BulletData;getBulletAmount()I"), remap = false)
    private int roundshift$amount(BulletData data) {
        return itemStack == null ? data.getBulletAmount() : RoundData.bulletAmount(itemStack, data.getBulletAmount());
    }
}
