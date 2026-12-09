package roundshift.mixin;

import com.tacz.guns.resource.pojo.data.block.BlockData;
import com.tacz.guns.resource.pojo.data.block.TabConfig;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import roundshift.Workbench;

import java.util.List;

/**
 * 0.3.0 (D 12-09): TaCZ 탄약 작업대(탄 탭이 있는 작업대)에 변형탄 탭 4개(권총·PDW / 소총 / 대구경 / 산탄·유탄)를 뒤에 붙임.
 * 화면(탭 그리기)과 서버(제작법 탭 확인)가 같은 getTabs를 써서 양쪽 다 적용됨.
 */
@Mixin(value = BlockData.class, remap = false)
public abstract class WorkbenchTabsMixin {
    @Inject(method = "getTabs", at = @At("RETURN"), cancellable = true, remap = false)
    private void roundshift$tabs(CallbackInfoReturnable<List<TabConfig>> cir) {
        try {
            List<TabConfig> r = Workbench.withTabs((BlockData) (Object) this, cir.getReturnValue());
            if (r != cir.getReturnValue()) cir.setReturnValue(r);
        } catch (RuntimeException ignored) {}
    }
}
