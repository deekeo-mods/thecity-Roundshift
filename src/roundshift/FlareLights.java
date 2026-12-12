package roundshift;

import com.google.gson.JsonObject;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.LongTag;
import net.minecraft.nbt.Tag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.saveddata.SavedData;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * 0.5.0 조명 유탄(D 12-11): 떨어진 곳 위 하늘에 빛이 떠서 seconds초 동안 주변을 밝힘. 밤 호드용.
 * 빛 = 보이지 않는 빛 블록(밝기 15) — 가운데 위 height칸 + 둘레 4곳(ring칸 떨어져 낮게). 빈 칸(공기)에만 놓고 끝나면 치움.
 * 서버가 꺼질 때 남은 빛을 치우고, 갑자기 꺼져서 남은 빛도 다음에 켤 때 치움(월드 저장 데이터 roundshift_flares에 위치를 적어 둠).
 */
public final class FlareLights {
    private static final class Flare {
        final ServerLevel level; final List<BlockPos> lights; final long end; final double floor;
        Vec3 top;
        Flare(ServerLevel l, Vec3 t, List<BlockPos> li, long e, BlockPos g) { level = l; top = t; lights = li; end = e; floor = g == null ? t.y : g.getY() + 1.5; }
        ServerLevel level() { return level; } List<BlockPos> lights() { return lights; } long end() { return end; } Vec3 top() { return top; }
    }

    private static final List<Flare> ACTIVE = new ArrayList<>();
    private static final BlockState LIGHT = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);

    private FlareLights() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(ServerTickEvent.Post.class, e -> tick());
        NeoForge.EVENT_BUS.addListener(ServerStoppingEvent.class, e -> {
            for (Flare f : ACTIVE) clear(f.level(), f.lights());
            ACTIVE.clear();
        });
        NeoForge.EVENT_BUS.addListener(ServerStartedEvent.class, e -> {
            for (ServerLevel sl : e.getServer().getAllLevels()) {
                Saved d = saved(sl);
                if (d.pos.isEmpty()) continue;
                List<BlockPos> left = new ArrayList<>();
                for (long l : d.pos) left.add(BlockPos.of(l));
                clear(sl, left);
                Roundshift.LOG.info("[roundshift] 지난번에 남은 조명 빛 {}개 치움", left.size());
            }
        });
    }

    /**
     * 0.5.1(D 12-12: 더 밝게, 공중에서 터져도 빛): 터진 곳 아래 땅을 radius칸 안에서 spacing칸 간격으로 찾아 땅 위 lift칸에 빛 블록.
     * 하늘(공중 신관)이든 땅에 맞든 같은 방법. 빛 나는 점(입자)은 터진 곳에서 천천히 내려옴
     */
    public static void start(ServerLevel sl, Vec3 at, JsonObject o) {
        int radius = o.has("radius") ? o.get("radius").getAsInt() : 15;
        int spacing = Math.max(3, o.has("spacing") ? o.get("spacing").getAsInt() : 5);
        int lift = o.has("lift") ? o.get("lift").getAsInt() : 3;
        int ticks = Math.round((o.has("seconds") ? o.get("seconds").getAsFloat() : 30f) * 20);
        BlockPos c = BlockPos.containing(at);
        List<BlockPos> lights = new ArrayList<>();
        for (int dx = -radius; dx <= radius; dx += spacing)
            for (int dz = -radius; dz <= radius; dz += spacing) {
                if (dx * dx + dz * dz > radius * radius) continue;
                BlockPos g = ground(sl, c.offset(dx, 0, dz));
                if (g != null) place(sl, up(sl, g, lift), lights);
            }
        place(sl, c, lights);   // 터진 자리(공중이면 하늘)
        Flare f = new Flare(sl, at, lights, sl.getGameTime() + ticks, ground(sl, c));
        ACTIVE.add(f);
        sl.playSound(null, at.x, at.y, at.z, SoundEvents.FIREWORK_ROCKET_BLAST_FAR, SoundSource.PLAYERS, 3.0f, 0.7f);
        sl.sendParticles(ParticleTypes.FLASH, at.x, at.y, at.z, 1, 0, 0, 0, 0);
    }

    /** p에서 아래로 64칸까지 내려가며 처음 막힌 블록 위 칸(공기). 처음부터 막혀 있으면 위로 4칸까지 빈 칸 찾기 */
    private static BlockPos ground(ServerLevel sl, BlockPos p) {
        if (!sl.isLoaded(p)) return null;
        BlockPos q = p;
        for (int i = 0; i < 4 && !sl.getBlockState(q).isAir(); i++) q = q.above();
        if (!sl.getBlockState(q).isAir()) return null;
        for (int i = 0; i < 64; i++) {
            BlockPos d = q.below();
            if (d.getY() < sl.getMinBuildHeight() || !sl.getBlockState(d).isAir()) return q;
            q = d;
        }
        return q;
    }

    /** base에서 위로 n칸까지, 막히면 그 아래 칸 */
    private static BlockPos up(ServerLevel sl, BlockPos base, int n) {
        BlockPos p = base;
        for (int i = 0; i < n; i++) {
            BlockPos q = p.above();
            if (!sl.isLoaded(q) || !sl.getBlockState(q).isAir()) break;
            p = q;
        }
        return p;
    }

    private static void place(ServerLevel sl, BlockPos p, List<BlockPos> out) {
        if (!sl.isLoaded(p) || !sl.getBlockState(p).isAir() || out.contains(p)) return;
        sl.setBlock(p, LIGHT, 3);
        out.add(p);
        Saved d = saved(sl);
        d.pos.add(p.asLong());
        d.setDirty();
    }

    private static void clear(ServerLevel sl, List<BlockPos> l) {
        Saved d = saved(sl);
        for (BlockPos p : l) {
            if (sl.getBlockState(p).is(Blocks.LIGHT)) sl.setBlock(p, Blocks.AIR.defaultBlockState(), 3);
            d.pos.remove(p.asLong());
        }
        d.setDirty();
    }

    private static void tick() {
        for (Iterator<Flare> it = ACTIVE.iterator(); it.hasNext(); ) {
            Flare f = it.next();
            ServerLevel sl = f.level();
            long now = sl.getGameTime();
            if (now >= f.end()) { clear(sl, f.lights()); it.remove(); continue; }
            if (f.top.y > f.floor) f.top = f.top.add(0, -0.04, 0);   // 낙하산 조명탄처럼 천천히 내려옴
            if (now % 3 == 0) {
                sl.sendParticles(ParticleTypes.FLAME, f.top().x, f.top().y, f.top().z, 2, 0.15, 0.1, 0.15, 0.005);
                sl.sendParticles(ParticleTypes.END_ROD, f.top().x, f.top().y - 0.3, f.top().z, 1, 0.3, 0.1, 0.3, 0.02);
            }
            if (now % 10 == 0) sl.sendParticles(ParticleTypes.SMOKE, f.top().x, f.top().y + 0.3, f.top().z, 2, 0.1, 0.1, 0.1, 0.01);
        }
    }

    // ------------------------------------------------------------------ 남은 빛 위치 저장

    private static Saved saved(ServerLevel sl) {
        return sl.getDataStorage().computeIfAbsent(new SavedData.Factory<>(Saved::new, Saved::load, null), "roundshift_flares");
    }

    private static final class Saved extends SavedData {
        final List<Long> pos = new ArrayList<>();

        static Saved load(CompoundTag t, HolderLookup.Provider r) {
            Saved s = new Saved();
            for (Tag x : t.getList("pos", Tag.TAG_LONG)) s.pos.add(((LongTag) x).getAsLong());
            return s;
        }

        @Override
        public CompoundTag save(CompoundTag t, HolderLookup.Provider r) {
            ListTag l = new ListTag();
            for (long p : pos) l.add(LongTag.valueOf(p));
            t.put("pos", l);
            return t;
        }
    }
}
