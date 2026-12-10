package roundshift;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import java.util.Map;
import java.util.WeakHashMap;

/**
 * 0.3.8 (D 12-10): 해금 표 — 우리 팩 전용, 기본 꺼짐.
 * 설정 unlock_prefix가 비어 있으면 아무것도 안 막음(단독 배포 = 전부 열림).
 * 켜면(예: perk_ammocraft_) 플레이어 태그 접두사+N 중 가장 큰 N이 그 플레이어의 랭크 →
 * 구경 데이터의 unlock 랭크가 그보다 높은 변형탄은 탄약 작업대에서 숨기고(화면), 서버에서도 제작을 막음.
 * 플레이어 태그는 클라이언트에 안 보이므로 서버가 1초마다 랭크를 확인해 바뀌면 보냄.
 */
public final class Unlocks {
    /** 해금 표가 꺼져 있거나 모든 랭크를 가진 상태 */
    public static final int OPEN = 1000;
    private static final int MAX_RANK = 20;
    private static final Map<ServerPlayer, Integer> SENT = new WeakHashMap<>();
    private static volatile int clientRank = OPEN;

    private Unlocks() {}

    public static void init() {
        NeoForge.EVENT_BUS.addListener(PlayerTickEvent.Post.class, e -> {
            if (e.getEntity() instanceof ServerPlayer sp && sp.tickCount % 20 == 0) sync(sp, false);
        });
        NeoForge.EVENT_BUS.addListener(PlayerEvent.PlayerLoggedInEvent.class, e -> {
            if (e.getEntity() instanceof ServerPlayer sp) sync(sp, true);
        });
    }

    static void registerPayload(PayloadRegistrar r) {
        r.playToClient(RankPayload.TYPE, RankPayload.CODEC, (p, ctx) -> ctx.enqueueWork(() -> clientRank = p.rank()));
    }

    private static void sync(ServerPlayer sp, boolean force) {
        int rank = rank(sp);
        Integer old;
        synchronized (SENT) { old = SENT.put(sp, rank); }
        if (force || old == null || old != rank) PacketDistributor.sendToPlayer(sp, new RankPayload(rank));
    }

    /** 서버: 이 플레이어의 랭크(해금 표가 꺼져 있으면 OPEN) */
    public static int rank(Player p) {
        String prefix = RoundConfig.unlockPrefix();
        if (prefix.isEmpty()) return OPEN;
        int best = 0;
        for (String t : p.getTags()) {
            if (!t.startsWith(prefix)) continue;
            try {
                int n = Integer.parseInt(t.substring(prefix.length()));
                if (n > best && n <= MAX_RANK) best = n;
            } catch (NumberFormatException ignored) {}
        }
        return best;
    }

    /** 서버: 이 플레이어가 이 변형탄을 만들 수 있는지 */
    public static boolean canCraft(Player p, ResourceLocation variant) {
        return RoundData.unlockRank(variant) <= rank(p);
    }

    /** 화면: 서버가 보낸 랭크로 이 변형탄이 열려 있는지 */
    public static boolean clientOpen(ResourceLocation variant) {
        return RoundData.unlockRank(variant) <= clientRank;
    }

    public record RankPayload(int rank) implements CustomPacketPayload {
        public static final Type<RankPayload> TYPE = new Type<>(ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "unlock_rank"));
        public static final StreamCodec<FriendlyByteBuf, RankPayload> CODEC = StreamCodec.of((b, v) -> b.writeVarInt(v.rank()), b -> new RankPayload(b.readVarInt()));

        @Override
        public Type<? extends CustomPacketPayload> type() { return TYPE; }
    }
}
