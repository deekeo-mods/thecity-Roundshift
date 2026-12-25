package roundshift.mixin;

import com.tacz.guns.resource.index.CommonAmmoIndex;
import com.tacz.guns.util.AmmoStorageHelper;
import net.minecraft.resources.ResourceLocation;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;
import roundshift.RoundData;

import java.util.Optional;

/** 0.7.4: TaCZ 탄통(탄약 보관함 블록)이 변형탄도 받게. TaCZ 탄 목록에 있는 탄만 받아서 변형탄은 거절됐음 → 그 구경 기본 탄 정보로 판정·묶음 크기·정렬 */
@Mixin(value = AmmoStorageHelper.class, remap = false)
public abstract class AmmoStorageMixin {
    @Redirect(method = {"isValidAmmo", "getSort", "getStackSize"}, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/TimelessAPI;getCommonAmmoIndex(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"), remap = false)
    private static Optional<CommonAmmoIndex> roundshift$index(ResourceLocation id) {
        return RoundData.ammoIndex(id);
    }
}
