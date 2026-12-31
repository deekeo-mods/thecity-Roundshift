package roundshift;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.TimelessAPI;
import com.tacz.guns.api.entity.IGunOperator;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.builder.AmmoItemBuilder;
import com.tacz.guns.resource.pojo.data.gun.Bolt;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.CustomData;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.items.ItemHandlerHelper;

import java.lang.invoke.MethodHandle;
import java.lang.invoke.MethodHandles;
import java.lang.invoke.MethodType;

/**
 * 0.7.7: TaCZ: Magazines(taczmagazines, 선택 연동). 그 모드가 없으면 아무것도 안 함. 그 모드 코드는 안 가져오고 이름으로만 부름(ARR).
 * <ul>
 *   <li>탄창이 같은 구경의 변형탄을 받음(한 탄창 = 한 종류)</li>
 *   <li>탄창을 끼우면 총의 탄 = 탄창의 탄. 뺄 때는 탄창에 처음 넣은 종류가 그대로 남음</li>
 *   <li>약실에 남은 한 발은 돌려주고 새 탄창에서 한 발을 씀, 클립을 덧넣을 때 종류가 다르면 남은 탄을 돌려줌 → 공짜로 종류가 바뀌지 않음</li>
 * </ul>
 */
public final class MagazinesBridge {
    public static final String MOD = "taczmagazines";
    private static final String STORED = "TaCZMag_StoredMagazine", SELECTED_SLOT = "TaCZMag_SelectedSlot", DUMPED = "RoundshiftDumped";
    private static final ResourceLocation MAGAZINE = ResourceLocation.fromNamespaceAndPath(MOD, "magazine");

    private static Boolean on;
    private static MethodHandle familyForGun, splitManaged, hasUsable;

    /** 짧은 R: 지금 총에 든 종류의 탄창만 보는 중 */
    private static final ThreadLocal<Boolean> STRICT = ThreadLocal.withInitial(() -> false);
    /** 이번 장전에서 클립·스피드로더가 내준 탄 */
    private static final ThreadLocal<ResourceLocation> DRAWN = new ThreadLocal<>();
    /** 스피드로더가 비운 탄의 종류(돌려주는 동안만) */
    private static final ThreadLocal<ResourceLocation> HAND_BACK = new ThreadLocal<>();

    private MagazinesBridge() {}

    public static synchronized boolean on() {
        if (on != null) return on;
        if (!ModList.get().isLoaded(MOD)) return on = false;
        try {
            MethodHandles.Lookup l = MethodHandles.publicLookup();
            Class<?> fam = Class.forName("com.raiiiden.taczmagazines.magazine.MagazineFamilySystem");
            Class<?> split = Class.forName("com.raiiiden.taczmagazines.magazine.SplitReloadGuns");
            familyForGun = l.findStatic(fam, "getFamilyForGun", MethodType.methodType(String.class, ResourceLocation.class));
            splitManaged = l.findStatic(split, "managed", MethodType.methodType(boolean.class, ItemStack.class));
            hasUsable = l.findStatic(split, "hasUsableMagazine", MethodType.methodType(boolean.class, LivingEntity.class, ItemStack.class));
            Roundshift.LOG.info("[roundshift] TaCZ: Magazines 연동 켜짐");
            return on = true;
        } catch (ReflectiveOperationException | LinkageError e) {
            Roundshift.LOG.warn("[roundshift] TaCZ: Magazines 버전이 달라 탄창 연동을 끔: {}", e.toString());
            return on = false;
        }
    }

    // ------------------------------------------------------------------ 총 나누기

    /** 그 모드가 탄창(또는 클립)으로 장전시키는 총 */
    private static boolean managed(ItemStack gun) {
        if (!on() || gun == null || !(gun.getItem() instanceof IGun ig) || ig.useInventoryAmmo(gun)) return false;
        try { return (String) familyForGun.invokeExact(ig.getGunId(gun)) != null; } catch (Throwable t) { return false; }
    }

    /** 빈 총은 클립, 아니면 한 발씩 넣는 총(kar98 등) — 낱개 탄도 쓰므로 휠이 필요함 */
    private static boolean split(ItemStack gun) {
        try { return (boolean) splitManaged.invokeExact(gun); } catch (Throwable t) { return false; }
    }

    /** 탄창으로만 장전하는 총(휠로 종류를 바꾸지 않음) */
    public static boolean magazineOnly(ItemStack gun) { return managed(gun) && !split(gun); }

    /** R 키를 그 모드에 넘길지(탄창 고르기). false면 우리 휠 */
    public static boolean ownsReloadKey(Player p, ItemStack gun) {
        if (!managed(gun)) return false;
        if (!split(gun)) return true;
        if (p.getAbilities().instabuild) return false;
        try { return (boolean) hasUsable.invokeExact((LivingEntity) p, gun); } catch (Throwable t) { return false; }
    }

    public static boolean isMagazine(ItemStack s) {
        return !s.isEmpty() && s.getItem() instanceof IAmmoBox && MAGAZINE.equals(BuiltInRegistries.ITEM.getKey(s.getItem()));
    }

    // ------------------------------------------------------------------ 탄창에 넣기

    /** v가 base와 같은 구경의 변형탄인가 */
    private static boolean variantOfBase(ResourceLocation v, ResourceLocation base) {
        Variants.V i = v == null ? null : RoundData.variantInfo(v);
        return i != null && i.caliber().equals(RoundData.baseCaliber(base));
    }

    /** 탄창이 받을 탄: 들고 있는 탄(낱개·탄박스)이 같은 구경 변형탄이면 그것, 아니면 원래(기본 탄) */
    public static ResourceLocation accept(ResourceLocation base, ItemStack held) {
        if (base == null || held == null || held.isEmpty()) return base;
        ResourceLocation id = looseId(held);
        return usable(id, base) ? id : base;
    }

    /** 탄창을 손에 들고 채울 때: 이미 든 종류 → (크리에이티브) 왼손에 든 탄 → 기본 탄 → 인벤토리의 첫 변형탄 */
    public static ResourceLocation acceptInHand(ResourceLocation base, ItemStack mag, Player p) {
        if (base == null || p == null) return base;
        if (mag.getItem() instanceof IAmmoBox b && b.getAmmoCount(mag) > 0) {
            ResourceLocation in = b.getAmmoId(mag);
            return variantOfBase(in, base) ? in : base;
        }
        if (p.getAbilities().instabuild) return accept(base, p.getOffhandItem());
        ResourceLocation first = null;
        for (ItemStack s : p.getInventory().items) {
            ResourceLocation id = looseId(s);
            if (base.equals(id)) return base;
            if (first == null && usable(id, base)) first = id;
        }
        return first != null ? first : base;
    }

    private static boolean usable(ResourceLocation id, ResourceLocation base) {
        return variantOfBase(id, base) && RoundData.variantInfo(id).enabled();
    }

    private static ResourceLocation looseId(ItemStack s) {
        if (s.isEmpty() || isMagazine(s)) return null;
        if (s.getItem() instanceof IAmmo a) return a.getAmmoId(s);
        if (s.getItem() instanceof IAmmoBox b && !b.isAllTypeCreative(s) && (b.isCreative(s) || b.getAmmoCount(s) > 0)) return b.getAmmoId(s);
        return null;
    }

    /** 그 모드는 탄창을 뺄 때 늘 총의 기본 탄 id를 적음 → 변형탄이 든 탄창이면 그대로 둠 */
    public static boolean keepLoaded(IAmmoBox item, ItemStack mag, ResourceLocation next) {
        return item.getAmmoCount(mag) > 0 && variantOfBase(item.getAmmoId(mag), next);
    }

    // ------------------------------------------------------------------ 총에 끼우기

    /** 총의 탄을 id로(기본 탄이면 표시를 지움). 이 총 것이 아니면 그대로 */
    private static void setGunAmmo(ItemStack gun, ResourceLocation id) {
        ResourceLocation main = RoundData.mainAmmo(gun);
        if (id == null || main == null || id.equals(RoundData.effectiveAmmo(gun))) return;
        if (id.equals(main)) RoundData.setSelected(gun, null);
        else if (variantOfBase(id, main)) RoundData.setSelected(gun, id);
    }

    /** 탄창이 총에 저장되기 직전 */
    public static void onStore(ItemStack gun, ItemStack mag) {
        if (!isMagazine(mag) || !(gun.getItem() instanceof IGun ig)) return;
        IAmmoBox box = (IAmmoBox) mag.getItem();
        if (!customData(gun).contains(STORED) && ig.getCurrentAmmoCount(gun) > 0) {
            // 탄은 있는데 탄창이 없던 총(새 총·모드 넣기 전 총)에 그 모드가 탄창을 만들어 주는 때: 총의 탄이 맞음
            ResourceLocation v = RoundData.variantOf(gun);
            if (v != null && box.getAmmoCount(mag) > 0) box.setAmmoId(mag, v);
            return;
        }
        if (box.getAmmoCount(mag) > 0) setGunAmmo(gun, box.getAmmoId(mag));
    }

    /** 탄 넣기 직전 총 상태 */
    public record Before(ResourceLocation ammo, boolean chambered) {}

    public static Before before(ItemStack gun) {
        if (!managed(gun)) return null;
        DRAWN.remove();
        return new Before(RoundData.effectiveAmmo(gun), chambered(gun));
    }

    /** 탄을 넣은 뒤: 종류가 바뀌었으면 예전 탄을 돌려줌. 돌려주는 값 = 실제로 넣을 개수 */
    public static int after(LivingEntity shooter, ItemStack gun, Before b, int got) {
        if (b == null || b.ammo() == null) return got;
        ResourceLocation drawn = DRAWN.get();
        DRAWN.remove();
        IGun ig = (IGun) gun.getItem();
        boolean pay = IGunOperator.fromLivingEntity(shooter).needCheckAmmo();
        if (drawn != null && got > 0 && !drawn.equals(b.ammo())) {
            setGunAmmo(gun, drawn);
            if (!b.ammo().equals(RoundData.effectiveAmmo(gun))) {
                int left = ig.getCurrentAmmoCount(gun);
                ig.setCurrentAmmoCount(gun, 0);
                if (pay) give(shooter, b.ammo(), left);
            }
        }
        if (b.ammo().equals(RoundData.effectiveAmmo(gun))) return got;
        if (pay && got > 0 && b.chambered() && ig.hasBulletInBarrel(gun)) {
            give(shooter, b.ammo(), 1);
            got--;
        }
        RoundData.refresh(shooter, gun);
        return got;
    }

    private static boolean chambered(ItemStack gun) {
        IGun ig = (IGun) gun.getItem();
        return ig.hasBulletInBarrel(gun) && TimelessAPI.getCommonGunIndex(ig.getGunId(gun)).map(i -> i.getGunData().getBolt() != Bolt.OPEN_BOLT).orElse(false);
    }

    private static void give(LivingEntity who, ResourceLocation id, int n) {
        while (n > 0) {
            ItemStack s = AmmoItemBuilder.create().setId(id).setCount(1).build();
            if (s.isEmpty()) return;
            int c = Math.min(n, Math.max(1, s.getMaxStackSize()));
            s.setCount(c);
            n -= c;
            if (who instanceof Player p) ItemHandlerHelper.giveItemToPlayer(p, s);
            else who.spawnAtLocation(s);
        }
    }

    /** 크리에이티브는 TaCZ가 탄창을 안 갈고 채우기만 함 → 고른 탄창의 종류를 장전 시작 때 총에 적음 */
    public static void onCreativeReload(LivingEntity shooter, ItemStack gun) {
        if (!(shooter instanceof Player p) || p.level().isClientSide() || !p.getAbilities().instabuild || !managed(gun)) return;
        CompoundTag t = customData(gun);
        if (!t.contains(SELECTED_SLOT)) return;
        int slot = t.getInt(SELECTED_SLOT);
        if (slot < 0 || slot >= p.getInventory().getContainerSize()) return;
        ItemStack mag = p.getInventory().getItem(slot);
        if (!isMagazine(mag) || !(mag.getItem() instanceof IAmmoBox box) || box.getAmmoCount(mag) <= 0 || !box.isAmmoBoxOfGun(gun, mag)) return;
        ResourceLocation old = RoundData.effectiveAmmo(gun);
        setGunAmmo(gun, box.getAmmoId(mag));
        ResourceLocation now = RoundData.effectiveAmmo(gun);
        if (now == null || now.equals(old)) return;
        // 총 안에 저장된 탄창의 종류도 맞춤(빼면 그 종류로 나오게)
        CustomData.update(DataComponents.CUSTOM_DATA, gun, tag -> {
            if (!tag.contains(STORED, Tag.TAG_COMPOUND)) return;
            CompoundTag data = tag.getCompound(STORED).getCompound("components").getCompound("minecraft:custom_data");
            if (data.contains("AmmoId")) data.putString("AmmoId", now.toString());
        });
        RoundData.refresh(p, gun);
    }

    /** 총의 지금 종류로 가득 찬 탄창(크리에이티브 만능 탄박스 등) */
    public static void fillWithGunAmmo(ItemStack gun, ItemStack mag) {
        ResourceLocation v = RoundData.variantOf(gun);
        if (v != null && isMagazine(mag)) ((IAmmoBox) mag.getItem()).setAmmoId(mag, v);
    }

    // ------------------------------------------------------------------ 짧은 R: 같은 종류 먼저

    public static boolean strict() { return STRICT.get(); }
    public static void strict(boolean v) { if (v) STRICT.set(true); else STRICT.remove(); }

    /** 같은 종류만 보는 중이면 다른 종류 탄창을 거름 */
    public static boolean rejects(ItemStack gun, ItemStack mag) {
        if (!strict() || !(mag.getItem() instanceof IAmmoBox b) || b.getAmmoCount(mag) <= 0) return false;
        ResourceLocation want = RoundData.effectiveAmmo(gun);
        return want != null && !want.equals(b.getAmmoId(mag));
    }

    // ------------------------------------------------------------------ 클립·스피드로더

    public static void drawn(ItemStack device) {
        if (device.getItem() instanceof IAmmoBox b) DRAWN.set(b.getAmmoId(device));
    }

    public static void beforeDump(ItemStack gun) {
        ResourceLocation v = RoundData.variantOf(gun);
        CustomData.update(DataComponents.CUSTOM_DATA, gun, t -> { if (v == null) t.remove(DUMPED); else t.putString(DUMPED, v.toString()); });
    }

    public static void beginSettle(ItemStack gun) {
        CompoundTag t = customData(gun);
        if (t.contains(DUMPED)) HAND_BACK.set(ResourceLocation.tryParse(t.getString(DUMPED)));
    }

    public static void endSettle(ItemStack gun) {
        HAND_BACK.remove();
        if (customData(gun).contains(DUMPED)) CustomData.update(DataComponents.CUSTOM_DATA, gun, t -> t.remove(DUMPED));
    }

    public static ResourceLocation handBack(ResourceLocation base) {
        ResourceLocation v = HAND_BACK.get();
        return variantOfBase(v, base) ? v : base;
    }

    /** 총에서 낱개로 뺀 탄의 종류 */
    public static ResourceLocation unloaded(ItemStack gun, ResourceLocation base) {
        ResourceLocation v = RoundData.variantOf(gun);
        return variantOfBase(v, base) ? v : base;
    }

    /** 탄창에 든 변형탄(이름표용). 없으면 null */
    public static Variants.V loadedVariant(ItemStack mag) {
        if (!isMagazine(mag)) return null;
        IAmmoBox b = (IAmmoBox) mag.getItem();
        ResourceLocation id = b.getAmmoCount(mag) > 0 ? b.getAmmoId(mag) : DefaultAssets.EMPTY_AMMO_ID;
        return RoundData.variantInfo(id);
    }

    @SuppressWarnings("deprecation")
    private static CompoundTag customData(ItemStack s) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).getUnsafe();
    }
}
