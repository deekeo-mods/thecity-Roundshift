package roundshift.mixin;

import com.tacz.guns.inventory.GunSmithTableMenu;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.Roundshift;
import roundshift.Unlocks;

/** 0.3.8 (D 12-10): 해금 표를 켰을 때 랭크가 모자라면 서버에서 변형탄 제작을 막음(화면에서 숨긴 것을 우회해도) */
@Mixin(value = GunSmithTableMenu.class, remap = false)
public abstract class CraftLockMixin {
    @Inject(method = "doCraft", at = @At("HEAD"), cancellable = true, remap = false)
    private void roundshift$lock(ResourceLocation recipeId, Player player, CallbackInfo ci) {
        try {
            if (recipeId != null && recipeId.getNamespace().equals(Roundshift.ID) && !Unlocks.canCraft(player, recipeId)) ci.cancel();
        } catch (RuntimeException ignored) {}
    }
}
