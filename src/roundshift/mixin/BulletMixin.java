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
import com.tacz.guns.entity.EntityKineticBullet;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.level.Level;

/** 쏠 때 총알 엔티티에 변형탄 id를 적어 둠(맞았을 때 효과·관통 감쇠용, HitEffects) */
@Mixin(value = EntityKineticBullet.class, remap = false)
public abstract class BulletMixin {
    @Shadow(remap = false) private boolean isTracerAmmo;

    @Inject(method = "<init>(Lnet/minecraft/world/entity/EntityType;Lnet/minecraft/world/level/Level;Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;Lnet/minecraft/resources/ResourceLocation;ZLcom/tacz/guns/resource/pojo/data/gun/GunData;Lcom/tacz/guns/resource/pojo/data/gun/BulletData;)V",
            at = @At("RETURN"), remap = false)
    private void roundshift$tag(EntityType<? extends Projectile> type, Level level, LivingEntity shooter, ItemStack gun,
                                ResourceLocation a, ResourceLocation b, ResourceLocation c, boolean d,
                                GunData gunData, BulletData bulletData, CallbackInfo ci) {
        if (level == null || gun == null) return;
        ResourceLocation v = RoundData.variantOf(gun);
        if (v == null) return;
        roundshift.RoundData.Kind k = RoundData.kindOf(v);
        // 0.4.0(D 12-11): 예광탄 = TaCZ 예광 궤적 켜기(이 값은 생성 패킷으로 클라이언트에 감 → 궤적 색은 총 데이터 tracer 색)
        // 0.4.1: 클라이언트에서 만들어지는 경우도 있어서 양쪽에서 켬(+ 아래 isTracerAmmo 보충)
        if (k != null && k.tracer()) isTracerAmmo = true;
        // 0.5.1: 종류 데이터 explode:false = 이 총알은 안 터짐(TaCZ 수치로는 못 끔)
        if (RoundData.noExplode(v)) explosion = false;
        if (level.isClientSide()) return;
        ((net.minecraft.world.entity.Entity) (Object) this).getPersistentData().putString(roundshift.HitEffects.AMMO, v.toString());
        if (k != null && k.tracer()) {
            int col = k.raw() != null && k.raw().has("color") ? k.raw().get("color").getAsInt() : 0xFF5ABE;
            ((net.minecraft.world.entity.Entity) (Object) this).getPersistentData().putInt(TRACE, col);
        }
        if (k != null && k.raw() != null && k.raw().has("fuse")) {
            com.google.gson.JsonObject f = k.raw().getAsJsonObject("fuse");
            var pd = ((net.minecraft.world.entity.Entity) (Object) this).getPersistentData();
            pd.putFloat(FUSE_R, f.has("radius") ? f.get("radius").getAsFloat() : 2.5f);
            pd.putFloat(FUSE_ARM, f.has("arm") ? f.get("arm").getAsFloat() : 4f);
        }
        // 0.5.1 조명탄 공중 신관: arm_ticks 뒤 올라가다 내려오기 시작하면(또는 max_ticks) 공중에서 터짐
        if (k != null && k.raw() != null && k.raw().has("air_fuse")) {
            com.google.gson.JsonObject f = k.raw().getAsJsonObject("air_fuse");
            var pd = ((net.minecraft.world.entity.Entity) (Object) this).getPersistentData();
            pd.putInt(AIR_ARM, f.has("arm_ticks") ? f.get("arm_ticks").getAsInt() : 15);
            pd.putInt(AIR_MAX, f.has("max_ticks") ? f.get("max_ticks").getAsInt() : 50);
            pd.putFloat(AIR_DIST, f.has("max_dist") ? f.get("max_dist").getAsFloat() : 30f);
        }
        // 0.2.7: 종류 데이터 "shot_noise"(예: +P = "explode") → 쏜 자리에 소리 하나 더(한 틱에 한 번)
        if (k != null && k.shotNoise() != null && shooter != null && level instanceof net.minecraft.server.level.ServerLevel sl
                && shooter.getPersistentData().getLong("roundshift_noise_t") != level.getGameTime()) {
            shooter.getPersistentData().putLong("roundshift_noise_t", level.getGameTime());
            roundshift.MobSensesBridge.emit(sl, k.shotNoise(), shooter.position(), shooter);
        }
    }

    private static final String FUSE_R = "roundshift_fuse_r", FUSE_ARM = "roundshift_fuse_arm", TRACE = "roundshift_trace",
            AIR_ARM = "roundshift_air_arm", AIR_MAX = "roundshift_air_max", AIR_DIST = "roundshift_air_dist";

    // 0.5.1(D 12-12): 서버 점 줄 예광은 없앰 → 클라이언트가 레이저 줄로 그림(client/TracerRender)

    @Shadow(remap = false) private boolean explosion;
    @Shadow(remap = false) private float explosionDamage;
    @Shadow(remap = false) private float explosionRadius;
    @Shadow(remap = false) private boolean explosionKnockback;
    @Shadow(remap = false) private boolean explosionDestroyBlock;
    @Shadow(remap = false) private net.minecraft.world.phys.Vec3 startPos;

    /**
     * 0.4.1(D 12-12): 공중폭발탄 근접 신관. 쏜 곳에서 arm칸 넘게 날아간 뒤, 반경 radius 안에 살아 있는 몹(쏜 사람·플레이어 빼고)이 있으면
     * 그 자리에서 TaCZ 폭발(이 총알의 폭발 피해·반경 그대로)을 일으키고 총알을 없앰
     */
    @Inject(method = "onBulletTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void roundshift$fuse(CallbackInfo ci) {
        net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this;
        if (self.level().isClientSide() || !explosion) return;
        var pd = self.getPersistentData();
        if (!pd.contains(FUSE_R)) return;
        float r = pd.getFloat(FUSE_R), arm = pd.getFloat(FUSE_ARM);
        net.minecraft.world.phys.Vec3 p0 = self.position();
        if (startPos != null && p0.distanceToSqr(startPos) < arm * arm) return;
        net.minecraft.world.entity.Entity owner = ((Projectile) (Object) this).getOwner();
        // 0.5.5(D 12-12: 감지가 1칸 정도) — 총알이 한 틱에 여러 칸 움직여서 그 사이 몹을 건너뛰었음 → 이번 틱에 갈 길 전체(선분)에서 r칸 안을 찾음
        net.minecraft.world.phys.Vec3 p1 = p0.add(self.getDeltaMovement());
        net.minecraft.world.phys.Vec3 seg = p1.subtract(p0);
        double sl2 = Math.max(1e-6, seg.lengthSqr());
        net.minecraft.world.phys.Vec3 best = null;
        double bestT = 2;
        for (LivingEntity e : self.level().getEntitiesOfClass(LivingEntity.class, new net.minecraft.world.phys.AABB(p0, p1).inflate(r + 1),
                x -> x.isAlive() && x != owner && !(x instanceof Player) && !x.isSpectator())) {
            net.minecraft.world.phys.Vec3 c = e.getBoundingBox().getCenter();
            double t = Math.max(0, Math.min(1, c.subtract(p0).dot(seg) / sl2));
            net.minecraft.world.phys.Vec3 q = p0.add(seg.scale(t));
            double reach = r + e.getBbWidth() * 0.5;
            if (q.distanceToSqr(c) <= reach * reach && t < bestT) { bestT = t; best = q; }
        }
        if (best == null) return;
        net.minecraft.world.phys.Vec3 pos = best;
        try {
            com.tacz.guns.util.ExplodeUtil.createExplosion(self, owner, explosionDamage, explosionRadius, explosionKnockback, explosionDestroyBlock, pos);
        } catch (RuntimeException e) {
            roundshift.Roundshift.LOG.warn("[roundshift] 공중폭발 실패: {}", e.toString());
        }
        self.discard();
        ci.cancel();
    }

    /** 0.5.1(D 12-12): 조명탄을 하늘로 쏘면 날아가다 공중에서 터져 빛이 나와야 함 — 꼭대기(내려오기 시작)나 max_ticks에서 범위 효과를 만들고 총알을 없앰 */
    @Inject(method = "onBulletTick", at = @At("HEAD"), cancellable = true, remap = false)
    private void roundshift$airFuse(CallbackInfo ci) {
        net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this;
        if (self.level().isClientSide()) return;
        var pd = self.getPersistentData();
        if (!pd.contains(AIR_ARM)) return;
        int t = self.tickCount;
        if (t < pd.getInt(AIR_ARM)) return;
        // 0.5.2(D 12-12: 머리 위로 쏘면 30칸쯤에서 터지게): 쏜 곳에서 max_dist칸 넘게 날아가도 터짐
        double dist = startPos == null ? 0 : self.position().distanceTo(startPos);
        if (self.getDeltaMovement().y > 0 && t < pd.getInt(AIR_MAX) && dist < pd.getFloat(AIR_DIST)) return;
        try { roundshift.AreaZones.onImpact(self, self.position()); }
        catch (RuntimeException e) { roundshift.Roundshift.LOG.warn("[roundshift] 조명탄 공중 신관 실패: {}", e.toString()); }
        self.discard();
        ci.cancel();
    }

    /** 0.4.1: 예광 보충 — 클라이언트에서 총알을 쏜 플레이어가 예광탄을 끼운 총을 들고 있으면 궤적을 그림(서버 값이 안 왔을 때 대비) */
    @Inject(method = "isTracerAmmo", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$tracerClient(CallbackInfoReturnable<Boolean> cir) {
        if (cir.getReturnValueZ()) return;
        net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this;
        if (!self.level().isClientSide() || self.tickCount > 200) return;
        if (!(((Projectile) (Object) this).getOwner() instanceof Player p)) return;
        roundshift.RoundData.Kind k = RoundData.kindOf(RoundData.variantOf(p.getMainHandItem()));
        if (k != null && k.tracer()) cir.setReturnValue(true);
    }
}
