package roundshift.compat;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.item.builder.GunItemBuilder;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.IRecipeCategory;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import roundshift.RoundData;
import roundshift.Roundshift;
import roundshift.Variants;

import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.3.1 (D 12-09): JEI에서 변형탄에 U(쓰임새) → 그 변형탄을 쓸 수 있는 총 목록(TaCZ 기본 탄의 "탄 → 총" 보기와 같은 역할).
 * 총의 기본 탄 id → 구경 데이터 base → 그 구경 변형탄. 한 화면에 총 36정씩(넘으면 여러 장).
 * JEI가 없으면 이 클래스는 불리지 않음(선택 연동).
 */
@mezz.jei.api.JeiPlugin
public final class JeiPlugin implements IModPlugin {
    public record Entry(ItemStack ammo, List<ItemStack> guns, int page, int pages) {}

    public static final RecipeType<Entry> TYPE = RecipeType.create(Roundshift.ID, "variant_guns", Entry.class);
    private static final int COLS = 9, ROWS = 4, PER = COLS * ROWS;

    @Override
    public ResourceLocation getPluginUid() { return ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "jei"); }

    @Override
    public void registerCategories(IRecipeCategoryRegistration reg) {
        reg.addRecipeCategories(new Category(reg.getJeiHelpers().getGuiHelper()));
    }

    @Override
    public void registerRecipes(IRecipeRegistration reg) {
        try {
            // 구경별 총 목록
            Map<String, List<ItemStack>> byCal = new LinkedHashMap<>();
            Map<ResourceLocation, String> baseCal = baseMap();
            TimelessAPI.getAllCommonGunIndex().stream()
                    .sorted(Comparator.<Map.Entry<ResourceLocation, com.tacz.guns.resource.index.CommonGunIndex>>comparingInt(e -> e.getValue().getSort())
                            .thenComparing(e -> e.getKey().toString()))
                    .forEach(e -> {
                        String cal = baseCal.get(e.getValue().getGunData().getAmmoId());
                        if (cal == null) return;
                        ItemStack g = GunItemBuilder.create().setId(e.getKey()).build();
                        if (!g.isEmpty()) byCal.computeIfAbsent(cal, k -> new ArrayList<>()).add(g);
                    });
            List<Entry> out = new ArrayList<>();
            for (Variants.V v : Variants.ALL) {
                if (!v.enabled()) continue;
                List<ItemStack> guns = byCal.get(v.caliber());
                var item = Roundshift.VARIANTS.get(v.id());
                if (guns == null || guns.isEmpty() || item == null) continue;
                ItemStack ammo = new ItemStack(item.get());
                int pages = (guns.size() + PER - 1) / PER;
                for (int p = 0; p < pages; p++)
                    out.add(new Entry(ammo, List.copyOf(guns.subList(p * PER, Math.min(guns.size(), (p + 1) * PER))), p + 1, pages));
            }
            reg.addRecipes(TYPE, out);
            Roundshift.LOG.info("[roundshift] JEI: 변형탄 → 총 보기 {}개(구경 {}개)", out.size(), byCal.size());
        } catch (RuntimeException ex) {
            Roundshift.LOG.warn("[roundshift] JEI 총 목록 실패: {}", ex.toString());
        }
    }

    /** 기본 탄 id → 구경. 서버에서 받은 구경 데이터가 있으면 그것, 없으면 jar 안 기본 데이터 */
    private static Map<ResourceLocation, String> baseMap() {
        Map<ResourceLocation, String> m = new HashMap<>();
        java.util.Set<String> cals = new java.util.LinkedHashSet<>();
        for (Variants.V v : Variants.ALL) cals.add(v.caliber());
        for (String c : cals) {
            var cal = RoundData.caliberById(c);
            if (cal != null) { for (ResourceLocation b : cal.bases()) m.put(b, c); continue; }
            try (InputStream in = JeiPlugin.class.getResourceAsStream("/data/roundshift/roundshift_calibers/" + c + ".json")) {
                if (in == null) continue;
                JsonObject o = JsonParser.parseReader(new InputStreamReader(in, StandardCharsets.UTF_8)).getAsJsonObject();
                for (var b : o.getAsJsonArray("base")) { ResourceLocation r = ResourceLocation.tryParse(b.getAsString()); if (r != null) m.put(r, c); }
            } catch (Exception ignored) {}
        }
        return m;
    }

    private static final class Category implements IRecipeCategory<Entry> {
        private final IDrawable icon;

        Category(IGuiHelper gui) {
            var it = Roundshift.VARIANTS.get("ap_556");
            Item i = it == null ? net.minecraft.world.item.Items.ARROW : it.get();
            icon = gui.createDrawableItemStack(new ItemStack(i));
        }

        @Override public RecipeType<Entry> getRecipeType() { return TYPE; }
        @Override public Component getTitle() { return Component.translatable("jei.roundshift.variant_guns"); }
        @Override public IDrawable getIcon() { return icon; }
        @Override public int getWidth() { return COLS * 18; }
        @Override public int getHeight() { return 22 + ROWS * 18; }

        @Override
        public void setRecipe(IRecipeLayoutBuilder b, Entry e, IFocusGroup focus) {
            b.addSlot(RecipeIngredientRole.INPUT, 1, 1).addItemStack(e.ammo()).setStandardSlotBackground();
            for (int i = 0; i < e.guns().size(); i++)
                b.addSlot(RecipeIngredientRole.OUTPUT, (i % COLS) * 18 + 1, 23 + (i / COLS) * 18).addItemStack(e.guns().get(i)).setStandardSlotBackground();
        }

        @Override
        public void draw(Entry e, mezz.jei.api.gui.ingredient.IRecipeSlotsView v, net.minecraft.client.gui.GuiGraphics g, double mx, double my) {
            var font = net.minecraft.client.Minecraft.getInstance().font;
            Component t = Component.translatable("jei.roundshift.guns_count", e.guns().size());
            if (e.pages() > 1) t = Component.translatable("jei.roundshift.page", e.page(), e.pages()).append(" · ").append(t);
            g.drawString(font, t, 22, 6, 0xFF404040, false);
        }
    }
}
