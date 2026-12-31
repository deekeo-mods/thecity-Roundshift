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
        if (MagazinesBridge.ownsReloadKey(p, p.getMainHandItem())) return false; // 0.7.7: 탄창 총 = 탄창 고르기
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
            hintOtherAmmo(mc.player);
            doReload();
        }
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
            p.displayClientMessage(Component.translatable("message.roundshift.other_ammo", ammoName(current),
                    ReloadKey.RELOAD_KEY.getTranslatedKeyMessage(), ammoName(id)), true);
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
