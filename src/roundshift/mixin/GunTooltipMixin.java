package roundshift.mixin;

import com.tacz.guns.api.DefaultAssets;
import com.tacz.guns.api.item.IAmmo;
import com.tacz.guns.api.item.IAmmoBox;
import com.tacz.guns.api.item.IGun;
import com.tacz.guns.api.item.gun.AbstractGunItem;
import com.tacz.guns.api.modifier.CacheValue;
import com.tacz.guns.resource.index.CommonGunIndex;
import com.tacz.guns.resource.pojo.data.gun.BulletData;
import com.tacz.guns.resource.pojo.data.gun.GunData;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.RoundData;
import java.util.List;
import java.util.Map;
import com.tacz.guns.client.tooltip.ClientGunTooltip;
import com.tacz.guns.inventory.tooltip.GunTooltip;
import com.tacz.guns.util.AttachmentDataUtils;

/** 총 설명칸: 탄 그림·개수는 지금 탄 기준, 피해·방어 무시·헤드샷·펠릿 수는 변형탄 수치 반영 */
@Mixin(value = ClientGunTooltip.class, remap = false)
public abstract class GunTooltipMixin {
    @Shadow @Final private ItemStack gun;

    @Redirect(method = "<init>", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/inventory/tooltip/GunTooltip;getAmmoId()Lnet/minecraft/resources/ResourceLocation;"), remap = false)
    private ResourceLocation roundshift$ammoId(GunTooltip t) {
        ResourceLocation orig = t.getAmmoId();
        try { ResourceLocation eff = RoundData.effectiveAmmo(t.getGun()); return eff != null ? eff : orig; } catch (RuntimeException e) { return orig; }
    }

    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/AttachmentDataUtils;getDamageWithAttachment(Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;)D"), remap = false)
    private double roundshift$damage(ItemStack s, GunData d) {
        double o = AttachmentDataUtils.getDamageWithAttachment(s, d);
        try { return RoundData.tooltipDelta(gun, d, "damage", o); } catch (RuntimeException e) { return o; }
    }

    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/AttachmentDataUtils;getArmorIgnoreWithAttachment(Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;)D"), remap = false)
    private double roundshift$armor(ItemStack s, GunData d) {
        double o = AttachmentDataUtils.getArmorIgnoreWithAttachment(s, d);
        try { return Math.max(0, Math.min(1, RoundData.tooltipDelta(gun, d, "armor_ignore", o))); } catch (RuntimeException e) { return o; }
    }

    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/AttachmentDataUtils;getHeadshotMultiplier(Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;)D"), remap = false)
    private double roundshift$head(ItemStack s, GunData d) {
        double o = AttachmentDataUtils.getHeadshotMultiplier(s, d);
        try { return RoundData.tooltipDelta(gun, d, "head_shot", o); } catch (RuntimeException e) { return o; }
    }

    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BulletData;getBulletAmount()I"), remap = false)
    private int roundshift$amount(BulletData b) {
        int o = b.getBulletAmount();
        try { return RoundData.bulletAmount(gun, o); } catch (RuntimeException e) { return o; }
    }

    /** 0.4.1(D 12-12): 설명칸 "피해 6 + 40 폭발" — TaCZ는 총 데이터의 폭발만 봄 → 변형탄 폭발(공중폭발·폭발탄 등)로 바꿔 보여 줌 */
    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/resource/pojo/data/gun/BulletData;getExplosionData()Lcom/tacz/guns/resource/pojo/data/gun/ExplosionData;"), remap = false)
    private com.tacz.guns.resource.pojo.data.gun.ExplosionData roundshift$explosion(BulletData b) {
        var o = b.getExplosionData();
        try {
            // 0.5.2(D 12-12): 연막·조명 등 안 터지는 탄은 설명칸 폭발도 0
            if (RoundData.noExplode(RoundData.variantOf(gun))) return new com.tacz.guns.resource.pojo.data.gun.ExplosionData(false, 0, 0, false, 0, false);
            var x = RoundData.variantExplosion(gun); return x != null ? x : o;
        } catch (RuntimeException e) { return o; }
    }

    @Redirect(method = "getText", at = @At(value = "INVOKE", target = "Lcom/tacz/guns/util/AttachmentDataUtils;isExplodeEnabled(Lnet/minecraft/world/item/ItemStack;Lcom/tacz/guns/resource/pojo/data/gun/GunData;)Z"), remap = false)
    private boolean roundshift$explodeOn(ItemStack s, GunData d) {
        boolean o = AttachmentDataUtils.isExplodeEnabled(s, d);
        try { if (RoundData.noExplode(RoundData.variantOf(gun))) return false; var x = RoundData.variantExplosion(gun); return x != null ? x.isExplode() : o; } catch (RuntimeException e) { return o; }
    }
}
