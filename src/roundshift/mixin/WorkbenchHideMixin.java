package roundshift.mixin;

import com.tacz.guns.client.gui.GunSmithTableScreen;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.BaseAmmoCheck;
import roundshift.Roundshift;
import roundshift.Unlocks;
import roundshift.Variants;

import java.util.List;
import java.util.Map;

/** 0.3.7 (D 12-10): 꺼진 변형탄(필요한 모드·기본 탄 총기팩이 없음)의 제작법을 TaCZ 작업대 화면에서 뺌.
 *  0.3.8: 해금 표를 켰을 때 랭크가 모자란 변형탄도 뺌 */
@Mixin(value = GunSmithTableScreen.class, remap = false)
public abstract class WorkbenchHideMixin {
    @Shadow @Final private Map<ResourceLocation, List<ResourceLocation>> recipes;

    @Inject(method = "classifyRecipes", at = @At("TAIL"), remap = false)
    private void roundshift$hide(CallbackInfo ci) {
        try {
            for (List<ResourceLocation> l : recipes.values()) {
                l.removeIf(id -> {
                    if (!id.getNamespace().equals(Roundshift.ID)) return false;
                    // 0.7.0: 새 구경 기본 탄 제작법(ammo_<구경>) — 그 구경이 숨김이면 뺌
                    if (id.getPath().startsWith("ammo_")) return !BaseAmmoCheck.present(id.getPath().substring(5));
                    if (!Unlocks.clientOpen(id)) return true;
                    for (Variants.V v : Variants.ALL) if (v.id().equals(id.getPath())) return !v.enabled();
                    return false;
                });
            }
        } catch (RuntimeException ignored) {}
    }
}
