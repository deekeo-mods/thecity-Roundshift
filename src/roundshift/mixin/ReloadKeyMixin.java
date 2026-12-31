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
import com.tacz.guns.client.input.ReloadKey;

/** R 누름: 변형탄이 있는 총이면 꾹/짧게를 우리가 가름(roundshift.client.WheelClient) */
@Mixin(value = ReloadKey.class, remap = false, priority = 900) // 0.7.7: 휠을 쓰는 총에서는 TaCZ: Magazines보다 먼저
public abstract class ReloadKeyMixin {
    @Inject(method = "onReloadPress", at = @At("HEAD"), cancellable = true, remap = false)
    private static void roundshift$hold(CallbackInfoReturnable<Boolean> cir) {
        if (roundshift.client.WheelClient.interceptReloadPress()) cir.setReturnValue(true);
    }
}
