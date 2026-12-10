package roundshift;

import com.tacz.guns.resource.pojo.data.block.BlockData;
import com.tacz.guns.resource.pojo.data.block.TabConfig;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;

/**
 * 0.3.0 (D 12-09): 변형탄 제작은 TaCZ 탄약 작업대에서. 제작법 = data/roundshift/recipe/&lt;변형탄&gt;.json(tacz:gun_smith_table_crafting),
 * 결과 group = 아래 탭 4개 중 하나. 탭은 탄 탭(tacz:ammo 또는 tacz:pd_cartridges)이 있는 작업대에만 붙임.
 */
public final class Workbench {
    /** 탭 id, 이름(번역 키), 아이콘 변형탄 */
    private static final String[][] TABS = {
            {"pistol", "roundshift.tab.pistol", "hp_9mm"},
            {"rifle", "roundshift.tab.rifle", "ap_556"},
            {"large", "roundshift.tab.large", "ap_50bmg"},
            {"special", "roundshift.tab.special", "slug_12g"},
            {"grenade", "roundshift.tab.grenade", "he_40mm"},   // 0.3.8: 유탄을 산탄 탭에서 뺌
    };
    private static final ResourceLocation AMMO = ResourceLocation.fromNamespaceAndPath("tacz", "ammo"),
            PISTOL_AMMO = ResourceLocation.fromNamespaceAndPath("tacz", "pd_cartridges");
    private static final Map<BlockData, List<TabConfig>> CACHE = Collections.synchronizedMap(new WeakHashMap<>());
    private static List<TabConfig> ours;

    private Workbench() {}

    public static List<TabConfig> withTabs(BlockData data, List<TabConfig> orig) {
        if (orig == null || orig.isEmpty()) return orig;
        List<TabConfig> c = CACHE.get(data);
        if (c != null && c.size() == orig.size() + ours().size()) return c;
        boolean ammoTable = false;
        for (TabConfig t : orig) {
            if (t.id().getNamespace().equals(Roundshift.ID)) return orig;   // 이미 붙음(데이터팩이 직접 넣은 경우)
            if (t.id().equals(AMMO) || t.id().equals(PISTOL_AMMO)) ammoTable = true;
        }
        if (!ammoTable) return orig;
        List<TabConfig> out = new ArrayList<>(orig);
        out.addAll(ours());
        out = List.copyOf(out);
        CACHE.put(data, out);
        return out;
    }

    private static synchronized List<TabConfig> ours() {
        if (ours == null) {
            List<TabConfig> l = new ArrayList<>();
            for (String[] t : TABS) {
                var item = Roundshift.VARIANTS.get(t[2]);
                l.add(new TabConfig(ResourceLocation.fromNamespaceAndPath(Roundshift.ID, t[0]), t[1],
                        item == null ? ItemStack.EMPTY : new ItemStack(item.get())));
            }
            ours = List.copyOf(l);
        }
        return ours;
    }
}
