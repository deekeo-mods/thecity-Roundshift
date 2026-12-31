package roundshift.mixin.magazines;

import com.tacz.guns.resource.index.CommonAmmoIndex;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

import java.util.Optional;

/** 탄박스 칸 계산: 변형탄도 그 구경 기본 탄의 묶음 크기로 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.item.AmmoBoxMagazineStorage", remap = false)
public abstract class BoxSlotsMixin {
    @Redirect(method = {"bulletSlotsUsed", "bulletSlotFill"}, at = @At(value = "INVOKE", target = "Lcom/tacz/guns/api/TimelessAPI;getCommonAmmoIndex(Lnet/minecraft/resources/ResourceLocation;)Ljava/util/Optional;"), remap = false)
    private static Optional<CommonAmmoIndex> roundshift$index(ResourceLocation id) { return roundshift.RoundData.ammoIndex(id); }
}
