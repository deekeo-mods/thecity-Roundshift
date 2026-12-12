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
    private record Flare(ServerLevel level, Vec3 top, List<BlockPos> lights, long end) {}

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

    public static void start(ServerLevel sl, Vec3 at, JsonObject o) {
        int h = o.has("height") ? o.get("height").getAsInt() : 7;
        int ring = o.has("ring") ? o.get("ring").getAsInt() : 7;
        int ticks = Math.round((o.has("seconds") ? o.get("seconds").getAsFloat() : 30f) * 20);
        BlockPos base = BlockPos.containing(at.x, at.y + 0.5, at.z);
        List<BlockPos> lights = new ArrayList<>();
        BlockPos top = up(sl, base, h);
        place(sl, top, lights);
        int low = Math.max(2, h - 3);
        for (int[] d : new int[][]{{ring, 0}, {-ring, 0}, {0, ring}, {0, -ring}}) place(sl, up(sl, base.offset(d[0], 0, d[1]), low), lights);
        Flare f = new Flare(sl, Vec3.atCenterOf(top), lights, sl.getGameTime() + ticks);
        ACTIVE.add(f);
        sl.playSound(null, f.top().x, f.top().y, f.top().z, SoundEvents.FIREWORK_ROCKET_LAUNCH, SoundSource.PLAYERS, 2.0f, 0.8f);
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
