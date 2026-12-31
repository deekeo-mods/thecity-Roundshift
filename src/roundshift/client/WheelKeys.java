package roundshift.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.tacz.guns.client.input.ReloadKey;
import net.minecraft.client.KeyMapping;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.settings.KeyConflictContext;
import net.neoforged.neoforge.client.settings.KeyModifier;
import org.lwjgl.glfw.GLFW;

/**
 * 0.7.8(D 12-31): 조작 설정의 "Roundshift" 탭. 꾹 눌러 열기(기본 R) · 바로 열기(기본 없음).
 * 장전 키와 같은 키면 장전 키 쪽(WheelClient.interceptReloadPress)에서 짧게/꾹을 가르고, 다른 키면 장전 키는 건드리지 않는다.
 */
public final class WheelKeys {
    private static final String CATEGORY = "key.categories.roundshift";

    static final KeyMapping HOLD = new KeyMapping("key.roundshift.wheel_hold", KeyConflictContext.IN_GAME, KeyModifier.NONE,
            InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_R, CATEGORY);
    static final KeyMapping PRESS = new KeyMapping("key.roundshift.wheel_press", KeyConflictContext.IN_GAME, KeyModifier.NONE,
            InputConstants.UNKNOWN, CATEGORY);

    private WheelKeys() {}

    static void init(IEventBus modBus) {
        modBus.addListener(RegisterKeyMappingsEvent.class, e -> { e.register(HOLD); e.register(PRESS); });
    }

    static boolean onReloadKey(KeyMapping k) {
        return !k.isUnbound() && k.getKey().equals(ReloadKey.RELOAD_KEY.getKey())
                && k.getKeyModifier() == ReloadKey.RELOAD_KEY.getKeyModifier();
    }

    /** 휠이 장전 키를 같이 쓰는가. "바로 열기"를 장전 키에 두어도 장전은 되어야 하니 꾹으로 다룸 */
    static boolean sharesReloadKey() { return onReloadKey(HOLD) || onReloadKey(PRESS); }

    /** 꾹 키와 장전 키는 같은 키여도 겹침이 아님(KeyMappingMixin) */
    public static boolean sharedPair(KeyMapping a, KeyMapping b) {
        return a == HOLD && b == ReloadKey.RELOAD_KEY || b == HOLD && a == ReloadKey.RELOAD_KEY;
    }
}
