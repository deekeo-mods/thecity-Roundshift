package roundshift;

import com.mojang.logging.LogUtils;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.ChatFormatting;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.slf4j.Logger;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Roundshift — TaCZ 총의 변형탄(할로포인트·철갑·소이·분열·+P·예광·구경별 특수탄·속성탄).
 * 0.1.0: 변형탄 아이템(roundshift:&lt;종류&gt;_&lt;구경&gt;)과 구경 데이터.
 * 0.2.0: 총에 넣고 쏘기 — R 꾹 휠(속성탄은 2페이지), 장전·탄 빼기·버리기, 사격 수치(종류 데이터), 맞으면 상태이상·AP 관통 감쇠.
 *        변형탄 아이템이 TaCZ 탄(IAmmo)으로 동작함.
 */
@Mod(Roundshift.ID)
public final class Roundshift {
    public static final String ID = "roundshift";
    public static final String VERSION = "0.7.8";
    public static final Logger LOG = LogUtils.getLogger();

    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    public static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ID);
    public static final Map<String, DeferredItem<Item>> VARIANTS = new LinkedHashMap<>();

    static {
        for (Variants.V v : Variants.ALL)
            VARIANTS.put(v.id(), ITEMS.register(v.id(), () -> new AmmoVariantItem(v, new Item.Properties().stacksTo(v.stack()))));
    }

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> TAB = TABS.register("main", () -> CreativeModeTab.builder()
            .title(Component.translatable("itemGroup.roundshift"))
            .icon(() -> new ItemStack(VARIANTS.get("ap_556").get()))
            .displayItems((p, out) -> VARIANTS.values().forEach(i -> { if (((AmmoVariantItem) i.get()).v.enabled()) out.accept(i.get()); }))
            .build());

    public Roundshift(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        RoundData.init(modBus);
        HitEffects.init();
        Effects.init(modBus);
        FlareLights.init();
        CheckCommand.init();
        AreaZones.init();
        Unlocks.init();
        RoundConfig.noise(); // 설정 파일 만들기·읽기
        if (net.neoforged.fml.loading.FMLEnvironment.dist.isClient()) { roundshift.client.WheelClient.init(modBus); roundshift.client.EffectIcons.init(); roundshift.client.AmmoLabels.init(modBus); }
        LOG.info("[roundshift] {} 시작 — 변형탄 {}종", VERSION, Variants.ALL.length);
    }

    /** 변형탄 아이템: 설명칸에 구경·종류. TaCZ 탄(IAmmo)으로 동작 — 총에 이 탄이 골라져 있을 때만 장전에 쓰임 */
    public static final class AmmoVariantItem extends Item implements com.tacz.guns.api.item.IAmmo {
        public final Variants.V v;

        public AmmoVariantItem(Variants.V v, Properties p) { super(p); this.v = v; }

        @Override
        public net.minecraft.resources.ResourceLocation getAmmoId(ItemStack s) {
            return net.minecraft.resources.ResourceLocation.fromNamespaceAndPath(ID, v.id());
        }

        @Override
        public void setAmmoId(ItemStack s, net.minecraft.resources.ResourceLocation id) {}

        @Override
        public boolean isAmmoOfGun(ItemStack gun, ItemStack ammo) {
            if (!(gun.getItem() instanceof com.tacz.guns.api.item.IGun) || !v.enabled()) return false;
            net.minecraft.resources.ResourceLocation want = RoundData.effectiveAmmo(gun);
            return want != null && want.equals(getAmmoId(ammo));
        }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("tooltip.roundshift.caliber", Component.translatable("roundshift.caliber." + v.caliber())).withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.roundshift.kind", Component.translatable("roundshift.kind." + v.kind())).withStyle(ChatFormatting.GRAY));
            if (!v.modOk()) tip.add(Component.translatable("tooltip.roundshift.disabled", v.requires()).withStyle(ChatFormatting.RED));
            else if (!v.enabled()) tip.add(Component.translatable(BaseAmmoCheck.extra(v.caliber()) ? "tooltip.roundshift.no_gun" : "tooltip.roundshift.no_base").withStyle(ChatFormatting.RED));
        }
    }
}
