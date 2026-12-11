package roundshift.client;

import com.tacz.guns.client.input.ReloadKey;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import roundshift.RoundData;
import roundshift.Variants;

import java.util.List;

/**
 * 0.2.0: R 키. 짧게 = 그냥 장전(TaCZ), 꾹(6틱) = 탄 휠({@link WheelScreen}).
 * 변형탄이 없는 총은 TaCZ 그대로.
 * 특수탄(출혈·맹독·취약·둔화·전격·처형, 0.4.0)은 휠 1페이지의 "특수" 칸 하나 — 고른 속성 종류를 여기서 기억(하나만, 구경에 없으면 칸이 빔).
 */
public final class WheelClient {
    private static final int HOLD_TICKS = 6;
    private static boolean pending, bypass;
    private static int held, reloadIn = -1;
    /** 속성 칸에 넣어 둔 속성 종류(예: "bleed"). null = 빈 칸 */
    static String propertyKind;

    private WheelClient() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    /** ReloadKey.onReloadPress 맨 앞. true = 우리가 맡음 */
    public static boolean interceptReloadPress() {
        if (bypass) return false;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null) return false;
        if (RoundData.options(p.getMainHandItem()).size() < 2) return false;
        pending = true;
        held = 0;
        return true;
    }

    private static void tick() {
        if (reloadIn >= 0 && reloadIn-- == 0) {
            Minecraft m = Minecraft.getInstance();
            if (m.player != null) RoundData.refresh(m.player, m.player.getMainHandItem());
            doReload();
        }
        if (!pending) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) { pending = false; return; }
        if (ReloadKey.RELOAD_KEY.isDown()) {
            if (++held >= HOLD_TICKS) {
                pending = false;
                ItemStack gun = mc.player.getMainHandItem();
                List<ResourceLocation> opts = RoundData.options(gun);
                if (opts.size() >= 2) mc.setScreen(new WheelScreen(gun, opts, RoundData.effectiveAmmo(gun)));
            }
        } else {
            pending = false;
            doReload();
        }
    }

    private static void doReload() {
        bypass = true;
        try {
            ReloadKey.onReloadPress();
        } finally {
            bypass = false;
        }
    }

    /** 휠에서 탄을 골랐을 때 */
    static void choose(ResourceLocation id, ResourceLocation current) {
        if (id == null || id.equals(current)) return;
        Variants.V v = RoundData.variantInfo(id);
        if (v != null && RoundData.isProperty(id)) propertyKind = v.kind();
        PacketDistributor.sendToServer(new RoundData.SelectPayload(id.toString()));
        reloadIn = 3;
    }
}
