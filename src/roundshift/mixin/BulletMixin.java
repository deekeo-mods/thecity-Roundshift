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
        // 0.2.7: 종류 데이터 "shot_noise"(예: +P = "explode") → 쏜 자리에 소리 하나 더(한 틱에 한 번)
        if (k != null && k.shotNoise() != null && shooter != null && level instanceof net.minecraft.server.level.ServerLevel sl
                && shooter.getPersistentData().getLong("roundshift_noise_t") != level.getGameTime()) {
            shooter.getPersistentData().putLong("roundshift_noise_t", level.getGameTime());
            roundshift.MobSensesBridge.emit(sl, k.shotNoise(), shooter.position(), shooter);
        }
    }

    private static final String FUSE_R = "roundshift_fuse_r", FUSE_ARM = "roundshift_fuse_arm", TRACE = "roundshift_trace";

    /**
     * 0.4.1(D 12-12): TaCZ 예광 궤적이 시험에서 안 보임 → 우리가 직접 빛나는 점 줄을 그림(서버 → 근처 128칸 플레이어 모두).
     * 총알이 이번 틱에 갈 길을 따라 0.5칸마다 색 점 하나, 쏜 사람 눈앞 2칸은 빼서 화면을 안 가림
     */
    @Inject(method = "onBulletTick", at = @At("HEAD"), remap = false)
    private void roundshift$trace(CallbackInfo ci) {
        net.minecraft.world.entity.Entity self = (net.minecraft.world.entity.Entity) (Object) this;
        if (!(self.level() instanceof net.minecraft.server.level.ServerLevel sl)) return;
        var pd = self.getPersistentData();
        if (!pd.contains(TRACE)) return;
        int col = pd.getInt(TRACE);
        var dust = new net.minecraft.core.particles.DustParticleOptions(
                new org.joml.Vector3f(((col >> 16) & 255) / 255f, ((col >> 8) & 255) / 255f, (col & 255) / 255f), 0.6f);
        net.minecraft.world.phys.Vec3 p0 = self.position(), dv = self.getDeltaMovement();
        double len = dv.length();
        if (len < 1e-4) return;
        net.minecraft.world.phys.Vec3 dir = dv.scale(1 / len);
        int n = (int) Math.min(40, Math.ceil(len / 1.2));
        for (net.minecraft.server.level.ServerPlayer pl : sl.players()) {
            if (pl.distanceToSqr(p0) > 128 * 128) continue;
            for (int i = 0; i < n; i++) {
                net.minecraft.world.phys.Vec3 pt = p0.add(dir.scale(i * 1.2));
                if (startPos != null && pt.distanceToSqr(startPos) < 36) continue;   // 0.4.3(D: 눈에 거슬림): 쏜 곳 6칸은 비움, 점 작게·듬성듬성
                sl.sendParticles(pl, dust, true, pt.x, pt.y, pt.z, 1, 0, 0, 0, 0);
            }
        }
    }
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
        net.minecraft.world.phys.Vec3 pos = self.position();
        if (startPos != null && pos.distanceToSqr(startPos) < arm * arm) return;
        net.minecraft.world.entity.Entity owner = ((Projectile) (Object) this).getOwner();
        var near = self.level().getEntitiesOfClass(LivingEntity.class, self.getBoundingBox().inflate(r),
                e -> e.isAlive() && e != owner && !(e instanceof Player) && !e.isSpectator() && e.distanceToSqr(pos) <= (r + e.getBbWidth()) * (r + e.getBbWidth()));
        if (near.isEmpty()) return;
        try {
            com.tacz.guns.util.ExplodeUtil.createExplosion(self, owner, explosionDamage, explosionRadius, explosionKnockback, explosionDestroyBlock, pos);
        } catch (RuntimeException e) {
            roundshift.Roundshift.LOG.warn("[roundshift] 공중폭발 실패: {}", e.toString());
        }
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
