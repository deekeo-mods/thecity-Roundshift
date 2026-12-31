package roundshift.mixin.magazines;

import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 짧은 R: 지금 총에 든 종류의 탄창 먼저. 탄이 남아 있으면 다른 종류로는 안 바꿈(바꾸려면 R 꾹) */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.item.MagazineReloadSource", remap = false)
public abstract class ReloadSourceMixin {
    @Shadow(remap = false)
    public static ItemStack extract(IItemHandler inv, ItemStack gun, int slot, int minAmmo) { throw new AssertionError(); }

    @Inject(method = "extract", at = @At("HEAD"), cancellable = true, remap = false)
    private static void roundshift$sameKindFirst(IItemHandler inv, ItemStack gun, int slot, int minAmmo, CallbackInfoReturnable<ItemStack> cir) {
        if (slot >= 0 || MagazinesBridge.strict()) return;
        MagazinesBridge.strict(true);
        ItemStack same;
        try { same = extract(inv, gun, slot, minAmmo); } finally { MagazinesBridge.strict(false); }
        if (!same.isEmpty() || minAmmo > 0) cir.setReturnValue(same);
    }

    @Inject(method = "createFullMagazineForGun", at = @At("RETURN"), remap = false)
    private static void roundshift$gunKind(ItemStack gun, CallbackInfoReturnable<ItemStack> cir) {
        MagazinesBridge.fillWithGunAmmo(gun, cir.getReturnValue());
    }
}
