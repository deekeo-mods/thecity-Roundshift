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
import com.tacz.guns.api.item.builder.AmmoItemBuilder;

/** TaCZ가 탄 아이템을 만들 때(탄 빼기·버리기·탄박스에서 꺼내기·설명칸 그림) id가 변형탄이면 우리 아이템으로 */
@Mixin(value = AmmoItemBuilder.class, remap = false)
public abstract class AmmoBuilderMixin {
    @Shadow private int count;
    @Shadow private ResourceLocation ammoId;

    @Inject(method = "build", at = @At("HEAD"), cancellable = true, remap = false)
    private void roundshift$variant(CallbackInfoReturnable<ItemStack> cir) {
        if (ammoId != null && RoundData.variantInfo(ammoId) != null)
            cir.setReturnValue(new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(ammoId), Math.max(1, count)));
    }
}
