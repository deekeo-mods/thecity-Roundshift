package roundshift.mixin;

import com.tacz.guns.client.gui.overlay.GunHudOverlay;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import roundshift.RoundData;
import roundshift.Variants;

/**
 * 0.4.1(D 12-12): 오른쪽 아래 TaCZ 탄 표시 위에 지금 끼운 변형탄 종류를 그 종류 색으로 표시(기본 탄이면 아무것도 안 그림).
 * TaCZ가 총 HUD를 다 그렸을 때(마지막 return)만 붙음 → 총을 안 들었거나 HUD가 꺼져 있으면 안 나옴
 */
@Mixin(value = GunHudOverlay.class, remap = false)
public abstract class GunHudMixin {
    @Inject(method = "render", at = @At("TAIL"), remap = false)
    private void roundshift$label(GuiGraphics g, DeltaTracker dt, CallbackInfo ci) {
        try {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null) return;
            ItemStack gun = mc.player.getMainHandItem();
            ResourceLocation v = RoundData.variantOf(gun);
            if (v == null) return;
            Variants.V info = RoundData.variantInfo(v);
            RoundData.Kind k = RoundData.kindOf(v);
            if (info == null) return;
            int col = 0xFFFFFF;
            if (k != null && k.raw() != null && k.raw().has("color")) col = k.raw().get("color").getAsInt();
            int r = (col >> 16) & 255, gr = (col >> 8) & 255, b = col & 255;
            if (Math.max(r, Math.max(gr, b)) < 120) { r = (r + 255) / 2; gr = (gr + 255) / 2; b = (b + 255) / 2; }   // 검정(AP) 같은 어두운 색은 밝게
            int argb = 0xFF000000 | (r << 16) | (gr << 8) | b;
            Component name = Component.literal("◆ ").append(Component.translatable("roundshift.kind." + info.kind()));
            int w = g.guiWidth(), h = g.guiHeight();
            g.pose().pushPose();
            g.pose().translate(w - 70, h - 54, 0);
            g.pose().scale(0.9f, 0.9f, 1f);
            g.drawString(mc.font, name, 0, 0, argb, true);
            g.pose().popPose();
        } catch (RuntimeException ignored) {}
    }
}
