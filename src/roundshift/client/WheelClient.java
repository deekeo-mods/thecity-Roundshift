package roundshift.client;

import net.minecraft.network.chat.Component;
import com.tacz.guns.util.AttachmentDataUtils;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.client.input.ReloadKey;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.network.PacketDistributor;
import roundshift.RoundData;
import roundshift.MagazinesBridge;
import roundshift.Variants;

import java.util.List;

/**
 * 0.7.8: 여는 키는 조작 설정에서 바꿈({@link WheelKeys}). 아래는 기본(장전 키와 같은 키)일 때.
 * 0.2.0: R 키. 짧게 = 그냥 장전(TaCZ), 꾹(6틱) = 탄 휠({@link WheelScreen}).
 * 변형탄이 없는 총은 TaCZ 그대로.
 * 특수탄(출혈·맹독·취약·둔화·전격·처형, 0.4.0)은 휠 1페이지의 "특수" 칸 하나 — 고른 속성 종류를 여기서 기억(하나만, 구경에 없으면 칸이 빔).
 */
public final class WheelClient {
    private static final int HOLD_TICKS = 6;
    private static boolean pending, bypass;
    private static int held, reloadIn = -1;
    /** 0.7.8: 장전 키와 다른 휠 키 — 화면을 닫은 뒤 키를 한 번 떼야 다시 셈(누른 채로 또 열리지 않게) */
    private static boolean latched;
    private static int keyHeld;
    /** 속성 칸에 넣어 둔 속성 종류(예: "bleed"). null = 빈 칸 */
    static String propertyKind;

    private WheelClient() {}

    public static void init(net.neoforged.bus.api.IEventBus modBus) {
        WheelKeys.init(modBus);
        NeoForge.EVENT_BUS.addListener(ClientTickEvent.Post.class, e -> tick());
    }

    /** ReloadKey.onReloadPress 맨 앞. true = 우리가 맡음 */
    public static boolean interceptReloadPress() {
        if (bypass) return false;
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.screen != null) return false;
        if (RoundData.options(p.getMainHandItem()).size() < 2) return false;
        if (MagazinesBridge.ownsReloadKey(p, p.getMainHandItem())) return false; // 0.7.7: 탄창 총 = 탄창 고르기
        if (!WheelKeys.sharesReloadKey()) { hintOtherAmmo(p); return false; } // 0.7.8: 휠이 다른 키 = 장전 키는 TaCZ 그대로
        pending = true;
        held = 0;
        return true;
    }

    /** 0.7.7: 탄창을 갈아 총의 탄 종류가 바뀌면 이쪽(클라이언트) 사격 수치도 다시 계산 */
    private static ResourceLocation lastAmmo;

    private static void watchMagazine() {
        LocalPlayer p = Minecraft.getInstance().player;
        if (p == null || !MagazinesBridge.on()) return;
        ItemStack gun = p.getMainHandItem();
        ResourceLocation now = RoundData.effectiveAmmo(gun);
        if (now != null && !now.equals(lastAmmo)) RoundData.refresh(p, gun);
        lastAmmo = now;
    }

    private static void tick() {
        watchMagazine();
        if (reloadIn >= 0 && reloadIn-- == 0) {
            Minecraft m = Minecraft.getInstance();
            if (m.player != null) RoundData.refresh(m.player, m.player.getMainHandItem());
            doReload();
        }
        tickWheelKeys();
        if (!pending) return;
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.screen != null) { pending = false; return; }
        if (ReloadKey.RELOAD_KEY.isDown()) {
            if (++held >= HOLD_TICKS) {
                pending = false;
                open(mc, ReloadKey.RELOAD_KEY, true);
            }
        } else {
            pending = false;
            hintOtherAmmo(mc.player);
            doReload();
        }
    }

    /** 0.7.8: 장전 키와 다른 키로 옮긴 휠 키(꾹/바로) */
    private static void tickWheelKeys() {
        Minecraft mc = Minecraft.getInstance();
        boolean clicked = false;
        while (WheelKeys.PRESS.consumeClick()) clicked = true;
        boolean press = !WheelKeys.onReloadKey(WheelKeys.PRESS), hold = !WheelKeys.onReloadKey(WheelKeys.HOLD);
        boolean pressDown = press && WheelKeys.PRESS.isDown(), holdDown = hold && WheelKeys.HOLD.isDown();
        if (mc.player == null || mc.screen != null) { latched = true; keyHeld = 0; return; }
        if (latched) {
            if (!pressDown && !holdDown) latched = false;
            return;
        }
        if (press && (clicked || pressDown)) {
            latched = true;
            keyHeld = 0;
            open(mc, WheelKeys.PRESS, false);
        } else if (!holdDown) {
            keyHeld = 0;
        } else if (++keyHeld >= HOLD_TICKS) {
            latched = true;
            keyHeld = 0;
            open(mc, WheelKeys.HOLD, true);
        }
    }

    private static void open(Minecraft mc, KeyMapping key, boolean hold) {
        ItemStack gun = mc.player.getMainHandItem();
        List<ResourceLocation> opts = RoundData.options(gun);
        if (opts.size() < 2) return;
        if (MagazinesBridge.magazineOnly(gun)) { // 탄창 총의 탄은 끼운 탄창이 정함 → 휠 대신 탄창 고르는 키를 알려 줌
            mc.player.displayClientMessage(Component.translatable("message.roundshift.use_magazine",
                    ReloadKey.RELOAD_KEY.getTranslatedKeyMessage()), true);
            return;
        }
        mc.setScreen(new WheelScreen(gun, opts, RoundData.effectiveAmmo(gun), key, hold, key.isDown()));
    }

    /**
     * 0.7.5(D 12-25): 고른 탄은 없는데 같은 구경의 다른 탄(낱개·탄박스)은 있을 때 R을 짧게 누르면 아무 일도 없어서 고장처럼 보였음
     * → 저절로 바꾸지는 않고, 무슨 탄이 없고 어떻게 바꾸는지 화면에 알려 줌
     */
    private static void hintOtherAmmo(LocalPlayer p) {
        ItemStack gun = p.getMainHandItem();
        if (!(gun.getItem() instanceof AbstractGunItem agi) || !IGunOperator.fromLivingEntity(p).needCheckAmmo()) return;
        if (agi.useInventoryAmmo(gun) || agi.useDummyAmmo(gun) || agi.canReload(p, gun)) return;
        var idx = TimelessAPI.getCommonGunIndex(agi.getGunId(gun)).orElse(null);
        if (idx == null || agi.getCurrentAmmoCount(gun) >= AttachmentDataUtils.getAmmoCountWithAttachment(gun, idx.getGunData())) return;
        ResourceLocation current = RoundData.effectiveAmmo(gun);
        List<ResourceLocation> opts = RoundData.options(gun);
        for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
            ItemStack st = p.getInventory().getItem(i);
            if (MagazinesBridge.isMagazine(st)) continue;
            ResourceLocation id = st.getItem() instanceof IAmmo a ? a.getAmmoId(st)
                    : st.getItem() instanceof IAmmoBox b && b.getAmmoCount(st) > 0 ? b.getAmmoId(st) : null;
            if (id == null || id.equals(current) || !opts.contains(id)) continue;
            boolean hold = WheelKeys.sharesReloadKey() || !WheelKeys.HOLD.isUnbound();
            KeyMapping key = WheelKeys.sharesReloadKey() ? ReloadKey.RELOAD_KEY : hold ? WheelKeys.HOLD : WheelKeys.PRESS;
            if (key.isUnbound()) return;
            p.displayClientMessage(Component.translatable(hold ? "message.roundshift.other_ammo" : "message.roundshift.other_ammo_press",
                    ammoName(current), key.getTranslatedKeyMessage(), ammoName(id)), true);
            return;
        }
    }

    private static Component ammoName(ResourceLocation id) {
        return AmmoItemBuilder.create().setId(id).setCount(1).build().getHoverName();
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
        if (id == null) return;
        // 0.7.5: 이미 쓰는 탄을 다시 골라도 장전은 함(전에는 아무 일도 없었음)
        if (id.equals(current)) { doReload(); return; }
        Variants.V v = RoundData.variantInfo(id);
        if (v != null && RoundData.isProperty(id)) propertyKind = v.kind();
        PacketDistributor.sendToServer(new RoundData.SelectPayload(id.toString()));
        reloadIn = 3;
    }
}
