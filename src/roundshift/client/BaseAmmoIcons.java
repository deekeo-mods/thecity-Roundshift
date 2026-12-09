package roundshift.client;

import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import roundshift.RoundConfig;
import roundshift.RoundData;
import roundshift.Roundshift;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 0.3.0 (D 12-09): TaCZ 기본 탄의 인벤토리 아이콘을 Roundshift 그림으로.
 * TaCZ는 탄 아이템을 그릴 때(AmmoItemRenderer) GUI면 ClientAmmoIndex의 칸 그림을 씀 →
 * 그리기 시작할 때 탄 id를 적어 두고(AmmoRendererMixin), 칸 그림을 물을 때 우리 그림으로 바꿔 줌(AmmoSlotTextureMixin).
 * 손에 든 모습·바닥 모습은 TaCZ 3D 그대로. 설정 base_ammo_icons=false면 아무것도 안 함.
 * 구경 데이터 base에 있는 탄만, 그리고 그 구경 그림(textures/base_ammo/&lt;구경&gt;.png)이 있을 때만 바꿈.
 */
public final class BaseAmmoIcons {
    /** 지금 그리는 탄 id(그리기는 화면 스레드 하나라 static으로 충분) */
    public static ResourceLocation current;
    private static final Map<String, Boolean> HAS = new ConcurrentHashMap<>();

    private BaseAmmoIcons() {}

    public static ResourceLocation replace(ResourceLocation orig) {
        if (current == null || !RoundConfig.baseAmmoIcons()) return orig;
        String cal = RoundData.baseCaliber(current);
        if (cal == null) return orig;
        ResourceLocation tex = ResourceLocation.fromNamespaceAndPath(Roundshift.ID, "textures/base_ammo/" + cal + ".png");
        boolean ok = HAS.computeIfAbsent(cal, c -> Minecraft.getInstance().getResourceManager().getResource(tex).isPresent());
        return ok ? tex : orig;
    }
}
