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
 * Roundshift — TaCZ 총의 변형탄(할로포인트·철갑·소이·아음속·구경별 특수탄).
 * 0.1.0: 변형탄 46종 아이템(roundshift:&lt;종류&gt;_&lt;구경&gt;)과 구경 데이터(data/roundshift/roundshift_calibers/*.json)만.
 * 총에 넣고 쏘는 것(R 꾹 휠, 장전 소모, 사격 수치)은 다음 버전 — compat의 탄 바꿔 끼우기를 옮겨 옴.
 */
@Mod(Roundshift.ID)
public final class Roundshift {
    public static final String ID = "roundshift";
    public static final String VERSION = "0.1.0";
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
            .displayItems((p, out) -> VARIANTS.values().forEach(i -> out.accept(i.get())))
            .build());

    public Roundshift(IEventBus modBus) {
        ITEMS.register(modBus);
        TABS.register(modBus);
        LOG.info("[roundshift] {} 시작 — 변형탄 {}종", VERSION, Variants.ALL.length);
    }

    /** 변형탄 아이템: 설명칸에 구경·종류 */
    public static final class AmmoVariantItem extends Item {
        public final Variants.V v;

        public AmmoVariantItem(Variants.V v, Properties p) { super(p); this.v = v; }

        @Override
        public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> tip, TooltipFlag flag) {
            tip.add(Component.translatable("tooltip.roundshift.caliber", Component.translatable("roundshift.caliber." + v.caliber())).withStyle(ChatFormatting.GRAY));
            tip.add(Component.translatable("tooltip.roundshift.kind", Component.translatable("roundshift.kind." + v.kind())).withStyle(ChatFormatting.GRAY));
        }
    }
}
