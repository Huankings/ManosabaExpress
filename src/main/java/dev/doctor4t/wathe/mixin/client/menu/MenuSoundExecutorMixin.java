package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.sound.SoundExecutor;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

import java.util.concurrent.locks.LockSupport;

@Mixin(SoundExecutor.class)
abstract class MenuSoundExecutorMixin {
    @WrapOperation(method = "restart", at = @At(value = "INVOKE", target = "Ljava/lang/Thread;interrupt()V", ordinal = 0))
    private void wathe$wakeSoundThreadWithoutClosingModArchives(Thread worker, Operation<Void> original) {
        // restart 已写入 stopped，声音线程空闲时停在 LockSupport.park。发放唤醒许可即可让它退出。
        // interrupt 若恰逢流式 OGG 读取，会关掉 Fabric ZipFS 的共享文件通道；之后同一个模组的模型、
        // 贴图和粒子都可能读失败。让正在进行的读取自然结束，仍由原版 join、清理队列和重建线程。
        LockSupport.unpark(worker);
    }
}
