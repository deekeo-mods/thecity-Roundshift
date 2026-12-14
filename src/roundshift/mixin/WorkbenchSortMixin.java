package roundshift.mixin;

import com.tacz.guns.client.gui.GunSmithTableScreen;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.Roundshift;
import roundshift.Variants;

import java.lang.reflect.Constructor;
import java.util.HashMap;
import java.util.Map;

/**
 * 0.3.8 (D 12-10): TaCZ 작업대는 (네임스페이스 → 정렬값 → 제작법 id 글자순)으로 줄을 세움. 변형탄은 정렬값이 없어서
 * ap_3006 · ap_300blk · ap_308 …처럼 글자순으로 섞였음 → 정렬값 = Variants 목록 순서(권총 → 소총 → 대구경 → 산탄 → 유탄, 구경 안에서 종류 순).
 */
@Mixin(value = GunSmithTableScreen.class, remap = false)
public abstract class WorkbenchSortMixin {
    private static Constructor<?> roundshift$ctor;
    private static Map<String, Integer> roundshift$order;

    @Inject(method = "getRecipeSortKey", at = @At("RETURN"), cancellable = true, remap = false)
    @SuppressWarnings({"rawtypes", "unchecked"})
    private static void roundshift$sort(RecipeHolder<?> holder, CallbackInfoReturnable cir) {
        try {
            ResourceLocation id = holder.id();
            if (!id.getNamespace().equals(Roundshift.ID)) return;
            if (roundshift$order == null) {
                Map<String, Integer> m = new HashMap<>();
                // 0.7.0: 새 구경 기본 탄(ammo_<구경>)은 그 구경 변형탄 바로 앞
                for (int i = 0; i < Variants.ALL.length; i++) {
                    m.put(Variants.ALL[i].id(), i * 2 + 1);
                    m.putIfAbsent("ammo_" + Variants.ALL[i].caliber(), i * 2);
                }
                roundshift$order = m;
            }
            Integer n = roundshift$order.get(id.getPath());
            if (n == null) return;
            if (roundshift$ctor == null) {
                Class<?> k = Class.forName("com.tacz.guns.client.gui.GunSmithTableScreen$RecipeSortKey");
                Constructor<?> c = k.getDeclaredConstructor(String.class, int.class, String.class);
                c.setAccessible(true);
                roundshift$ctor = c;
            }
            cir.setReturnValue(roundshift$ctor.newInstance(id.getNamespace(), n, id.toString()));
        } catch (Throwable ignored) {}
    }
}
