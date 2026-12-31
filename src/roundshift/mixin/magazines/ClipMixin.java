package roundshift.mixin.magazines;

import net.minecraft.world.entity.LivingEntity;
import net.neoforged.neoforge.items.IItemHandler;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.*;
import roundshift.MagazinesBridge;

/** 클립·스피드로더 총: 내준 탄 종류 알기 · 비운 탄을 원래 종류로 돌려주기 · 같은 종류 먼저 */
@Pseudo
@Mixin(targets = "com.raiiiden.taczmagazines.magazine.SplitReloadGuns", remap = false)
public abstract class ClipMixin {
    @Shadow(remap = false)
    private static int resolveSlot(IItemHandler inv, ItemStack gun, int selected) { throw new AssertionError(); }

    @ModifyArg(method = "drawFromLoadingDevice", at = @At(value = "INVOKE", target = "Lcom/raiiiden/taczmagazines/item/MagazineItem;setAmmoCount(Lnet/minecraft/world/item/ItemStack;I)V"), index = 0, remap = false)
    private static ItemStack roundshift$drawn(ItemStack device) {
        MagazinesBridge.drawn(device);
        return device;
    }

    @Inject(method = "resolveSlot", at = @At("HEAD"), cancellable = true, remap = false)
    private static void roundshift$sameKindFirst(IItemHandler inv, ItemStack gun, int selected, CallbackInfoReturnable<Integer> cir) {
        if (selected >= 0 || MagazinesBridge.strict()) return;
        MagazinesBridge.strict(true);
        int same;
        try { same = resolveSlot(inv, gun, selected); } finally { MagazinesBridge.strict(false); }
        if (same >= 0) cir.setReturnValue(same);
    }

    @Inject(method = "dumpForSpeedLoader", at = @At("HEAD"), remap = false)
    private static void roundshift$dump(ItemStack gun, LivingEntity shooter, CallbackInfo ci) { MagazinesBridge.beforeDump(gun); }

    @Inject(method = "settleDump", at = @At("HEAD"), remap = false)
    private static void roundshift$settle(ItemStack gun, LivingEntity shooter, CallbackInfo ci) { MagazinesBridge.beginSettle(gun); }

    @Inject(method = "settleDump", at = @At("RETURN"), remap = false)
    private static void roundshift$settled(ItemStack gun, LivingEntity shooter, CallbackInfo ci) { MagazinesBridge.endSettle(gun); }

    @ModifyVariable(method = "handBack", at = @At("HEAD"), argsOnly = true, remap = false)
    private static ResourceLocation roundshift$handBack(ResourceLocation id) { return MagazinesBridge.handBack(id); }
}
