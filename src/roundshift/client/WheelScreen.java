package roundshift.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.MeshData;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import roundshift.RoundData;
import roundshift.Variants;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 0.2.0: R 꾹 휠 (D 12-03 결정: 구경에 있는 종류만큼 칸 + 속성탄은 "속성" 칸 하나 → 2페이지).
 * <ul>
 *   <li>1페이지: 기본 탄 · 그 구경의 변형탄(속성탄 빼고) · "속성" 칸(그 구경에 속성탄이 있을 때만)</li>
 *   <li>"속성" 칸을 클릭(왼쪽·오른쪽 다) → 2페이지: 그 구경의 속성탄. 하나를 클릭하면 "속성" 칸에 들어가고 1페이지로(장전은 아직 안 함)</li>
 *   <li>R 떼기 = 가리킨 칸의 탄으로 바꿔 장전. 1페이지에서 다른 칸 클릭도 같음. 가운데에서 떼면 그냥 닫힘</li>
 *   <li>칸마다 가진 개수(인벤토리 + 탄박스, 크리에이티브 탄박스 ∞), 아래에 이 총에 넣었을 때 수치(지금 탄보다 좋으면 초록)</li>
 * </ul>
 * 도넛 모양·방향 고르기는 thecity_compat 0.5.x 휠(우리 코드)을 옮겨 온 것.
 */
public class WheelScreen extends Screen {
    private static final float INNER = 34f, OUTER = 92f, DEAD = 18f;

    /** 칸 하나. ammo = null이면 빈 속성 칸 */
    private record Slot(ResourceLocation ammo, boolean propertySlot) {}

    private final ItemStack gun;
    private final ResourceLocation current;
    private final List<ResourceLocation> props = new ArrayList<>();
    private final List<Slot> page1 = new ArrayList<>(), page2 = new ArrayList<>();
    private final Map<ResourceLocation, ItemStack> icons = new HashMap<>();
    private final Map<ResourceLocation, Integer> counts = new HashMap<>();
    private final Map<ResourceLocation, double[]> stats = new HashMap<>();
    private boolean onPage2;
    private int hover = -1;
    /** 0.7.8: 이 휠을 연 키. hold = 떼면 고름, 아니면 다시 누르면 고름 */
    private final KeyMapping opener;
    private final boolean hold;
    /** 바로 열기: 연 키를 아직 누르고 있음(키 반복 입력으로 바로 닫히지 않게) */
    private boolean openerDown;

    public WheelScreen(ItemStack gun, List<ResourceLocation> opts, ResourceLocation current, KeyMapping opener, boolean hold, boolean openerDown) {
        super(Component.translatable("screen.roundshift.wheel"));
        this.gun = gun;
        this.current = current;
        this.opener = opener;
        this.hold = hold;
        this.openerDown = openerDown;
        for (ResourceLocation o : opts) {
            if (RoundData.isProperty(o)) props.add(o);
            else page1.add(new Slot(o, false));
        }
        if (!props.isEmpty()) {
            ResourceLocation in = null;
            if (props.contains(current)) in = current;
            else if (WheelClient.propertyKind != null)
                for (ResourceLocation p : props) { Variants.V v = RoundData.variantInfo(p); if (v != null && v.kind().equals(WheelClient.propertyKind)) in = p; }
            page1.add(new Slot(in, true));
            for (ResourceLocation p : props) page2.add(new Slot(p, false));
        }
        for (ResourceLocation o : opts) {
            ItemStack st = RoundData.variantInfo(o) != null
                    ? new ItemStack(net.minecraft.core.registries.BuiltInRegistries.ITEM.get(o))
                    : AmmoItemBuilder.create().setId(o).setCount(1).build();
            icons.put(o, st);
            counts.put(o, 0);
            stats.put(o, RoundData.preview(gun, o));
        }
        countAmmo();
    }

    private List<Slot> slots() { return onPage2 ? page2 : page1; }

    private void countAmmo() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;
        Inventory inv = mc.player.getInventory();
        for (int s = 0; s < inv.getContainerSize(); s++) {
            ItemStack st = inv.getItem(s);
            if (st.isEmpty() || roundshift.MagazinesBridge.isMagazine(st)) continue;
            if (st.getItem() instanceof IAmmo a) {
                add(a.getAmmoId(st), st.getCount());
            } else if (st.getItem() instanceof IAmmoBox b) {
                if (b.isAllTypeCreative(st)) { counts.replaceAll((k, v) -> -1); continue; }
                ResourceLocation id = b.getAmmoId(st);
                if (!counts.containsKey(id)) continue;
                if (b.isCreative(st)) counts.put(id, -1);
                else add(id, b.getAmmoCount(st));
            }
        }
    }

    private void add(ResourceLocation id, int n) {
        Integer c = counts.get(id);
        if (c != null && c >= 0) counts.put(id, c + n);
    }

    private double angleOf(int i, int n) { return -Math.PI / 2 + i * 2 * Math.PI / n; }

    private int pick(double mx, double my) {
        int n = slots().size();
        double dx = mx - this.width / 2.0, dy = my - this.height / 2.0;
        if (n == 0 || dx * dx + dy * dy < DEAD * DEAD) return -1;
        double a = Math.atan2(dy, dx) + Math.PI / 2 + Math.PI / n;
        a = ((a % (2 * Math.PI)) + 2 * Math.PI) % (2 * Math.PI);
        return (int) (a / (2 * Math.PI / n)) % n;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mx, int my, float pt) {
        g.fill(0, 0, this.width, this.height, 0x40000000);
    }

    @Override
    public void render(GuiGraphics g, int mx, int my, float pt) {
        renderBackground(g, mx, my, pt);
        List<Slot> sl = slots();
        int n = sl.size();
        float cx = this.width / 2f, cy = this.height / 2f;
        hover = pick(mx, my);
        double step = 2 * Math.PI / n;
        Matrix4f m = g.pose().last().pose();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);
        for (int i = 0; i < n; i++) {
            Slot s = sl.get(i);
            double a0 = angleOf(i, n) - step / 2 + 0.015, a1 = angleOf(i, n) + step / 2 - 0.015;
            boolean cur = s.ammo() != null && s.ammo().equals(current);
            int col = i == hover ? 0xB0E8E8E8 : (cur ? 0xA0305830 : (s.propertySlot() || onPage2 ? 0xA0302040 : 0xA0181C22));
            sector(m, cx, cy, INNER, i == hover ? OUTER + 6 : OUTER, a0, a1, col);
            // 0.4.1(D 12-12): 지금 끼운 탄 칸은 바깥에 밝은 초록 테두리(칸 위치는 그대로)
            boolean curHere = cur || (s.propertySlot() && !onPage2 && current != null && props.contains(current));
            if (curHere) {
                float r0 = (i == hover ? OUTER + 6 : OUTER) + 2;
                sector(m, cx, cy, r0, r0 + 4, a0, a1, 0xF070E070);
            }
        }
        RenderSystem.disableBlend();
        for (int i = 0; i < n; i++) {
            Slot s = sl.get(i);
            double a = angleOf(i, n);
            float r = (INNER + OUTER) / 2f + (i == hover ? 3 : 0);
            int ix = (int) (cx + Math.cos(a) * r) - 8, iy = (int) (cy + Math.sin(a) * r) - 12;
            if (s.ammo() == null) {
                g.drawCenteredString(this.font, Component.translatable("screen.roundshift.property"), ix + 8, iy + 4, i == hover ? 0xFF202020 : 0xFFD0B0FF);
                continue;
            }
            g.renderItem(icons.get(s.ammo()), ix, iy);
            int c = counts.getOrDefault(s.ammo(), 0);
            String cnt = c < 0 ? "∞" : String.valueOf(c);
            int color = c == 0 ? 0xFF909090 : (i == hover ? 0xFF202020 : 0xFFFFFFFF);
            g.drawString(this.font, cnt, ix + 8 - this.font.width(cnt) / 2, iy + 18, color, i != hover);
            if (s.propertySlot()) g.drawCenteredString(this.font, "▸", ix + 18, iy - 2, 0xFFD0B0FF);
        }
        // 가운데·아래 글자
        Slot show = hover >= 0 ? sl.get(hover) : null;
        if (show == null) for (Slot s : sl) if (s.ammo() != null && s.ammo().equals(current)) show = s;
        int y = (int) cy - 4;
        if (onPage2) g.drawCenteredString(this.font, Component.translatable("screen.roundshift.property_page"), (int) cx, y - 10, 0xFFD0B0FF);
        if (show == null) return;
        if (show.ammo() == null) {
            g.drawCenteredString(this.font, Component.translatable("screen.roundshift.pick_property"), (int) cx, (int) (cy + OUTER + 12), 0xFFD0B0FF);
            return;
        }
        boolean cur = show.ammo().equals(current);
        String name = icons.get(show.ammo()).getHoverName().getString();
        g.drawCenteredString(this.font, this.font.plainSubstrByWidth(name, 160), (int) cx, (int) (cy + OUTER + 12), cur ? 0xFF90FF90 : 0xFFFFFFFF);
        Component mid = cur ? Component.translatable("screen.roundshift.in_use")
                : show.propertySlot() && hover >= 0 ? Component.translatable("screen.roundshift.click_more")
                : hover >= 0 ? Component.translatable(hold ? "screen.roundshift.release" : "screen.roundshift.press_again", opener.getTranslatedKeyMessage()) : Component.empty();
        g.drawCenteredString(this.font, mid, (int) cx, y, 0xFFC0C0C0);
        double[] st = stats.get(show.ammo()), base = stats.get(current);
        if (st == null) return;
        int sy = (int) (cy + OUTER + 26);
        boolean boom = st[5] >= 0 || (base != null && base[5] >= 0);
        int cols = boom ? 5 : 4;
        String[] lab = {"screen.roundshift.damage", "screen.roundshift.armor", "screen.roundshift.pierce", "screen.roundshift.head", "screen.roundshift.blast"};
        String[] val = {fmt2(st[0]) + (st[4] > 1 ? " ×" + (int) st[4] : ""), Math.round(st[1] * 100) + "%", String.valueOf((int) st[2]), "×" + fmt(st[3]),
                st[5] < 0 ? "-" : fmt(st[5]) + " / " + fmt(st[6]) + "m"};
        double[] cmp = base == null ? null : new double[]{base[0] * base[4] - st[0] * st[4], base[1] - st[1], base[2] - st[2], base[3] - st[3], Math.max(base[5], 0) - Math.max(st[5], 0)};
        int colW = 78, x0 = (int) cx - colW * cols / 2;
        int[] order = boom ? new int[]{0, 4, 1, 2, 3} : new int[]{0, 1, 2, 3}; // 0.2.2(D): 피해 → 폭발/범위 → 방어 무시 → 관통 → 헤드샷
        for (int slot = 0; slot < cols; slot++) {
            int k = order[slot];
            int col = 0xFFE0E0E0;
            if (cmp != null && Math.abs(cmp[k]) > 1e-4) col = cmp[k] < 0 ? 0xFF70E070 : 0xFFE07070;
            g.drawCenteredString(this.font, Component.translatable(lab[k]), x0 + colW * slot + colW / 2, sy, 0xFFA0A0A0);
            g.drawCenteredString(this.font, val[k], x0 + colW * slot + colW / 2, sy + 11, col);
        }
    }

    /** 0.2.3(D): 피해는 소수점 둘째 자리까지(8.75), 뒤 0은 뺌 */
    private static String fmt2(double v) {
        String t = String.format(java.util.Locale.ROOT, "%.2f", Math.round(v * 100) / 100.0);
        return t.contains(".") ? t.replaceAll("0+$", "").replaceAll("\\.$", "") : t;
    }

    private static String fmt(double v) {
        double r = Math.round(v * 10) / 10.0;
        return r == Math.floor(r) ? String.valueOf((long) r) : String.valueOf(r);
    }

    private static void sector(Matrix4f m, float cx, float cy, float r0, float r1, double a0, double a1, int argb) {
        int segs = Math.max(4, (int) Math.ceil((a1 - a0) / 0.08));
        BufferBuilder b = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP, DefaultVertexFormat.POSITION_COLOR);
        for (int s = 0; s <= segs; s++) {
            double a = a0 + (a1 - a0) * s / segs;
            float c = (float) Math.cos(a), sn = (float) Math.sin(a);
            b.addVertex(m, cx + c * r1, cy + sn * r1, 0).setColor(argb);
            b.addVertex(m, cx + c * r0, cy + sn * r0, 0).setColor(argb);
        }
        MeshData md = b.build();
        if (md != null) BufferUploader.drawWithShader(md);
    }

    /** 2페이지에서 속성탄 하나를 골라 "속성" 칸에 넣고 1페이지로 */
    private void putProperty(ResourceLocation id) {
        for (int i = 0; i < page1.size(); i++) if (page1.get(i).propertySlot()) page1.set(i, new Slot(id, true));
        Variants.V v = RoundData.variantInfo(id);
        if (v != null) WheelClient.propertyKind = v.kind();
        onPage2 = false;
    }

    /** 가리킨 칸으로 바꾸고 닫음(빈 칸·가운데면 그냥 닫음) */
    private void release() {
        List<Slot> sl = slots();
        ResourceLocation id = hover >= 0 && hover < sl.size() ? sl.get(hover).ammo() : null;
        onClose();
        WheelClient.choose(id, current);
    }

    @Override
    public boolean mouseClicked(double mx, double my, int button) {
        if (opener.matchesMouse(button)) {
            if (!hold) { hover = pick(mx, my); release(); }
            return true;
        }
        hover = pick(mx, my);
        if (hover < 0) return true;
        Slot s = slots().get(hover);
        if (onPage2) { putProperty(s.ammo()); return true; }
        if (s.propertySlot()) { onPage2 = true; hover = -1; return true; }
        release();
        return true;
    }

    @Override
    public boolean mouseReleased(double mx, double my, int button) {
        if (hold && opener.matchesMouse(button)) { hover = pick(mx, my); release(); return true; }
        return super.mouseReleased(mx, my, button);
    }

    @Override
    public boolean keyReleased(int key, int scan, int mods) {
        if (opener.matches(key, scan)) {
            openerDown = false;
            if (hold) release();
            return true;
        }
        return super.keyReleased(key, scan, mods);
    }

    @Override
    public boolean keyPressed(int key, int scan, int mods) {
        if (!hold && opener.matches(key, scan)) {
            if (!openerDown) release();
            return true;
        }
        return super.keyPressed(key, scan, mods);
    }

    @Override
    public boolean isPauseScreen() { return false; }
}
