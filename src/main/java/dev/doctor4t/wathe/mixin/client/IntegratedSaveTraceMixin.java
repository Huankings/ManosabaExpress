package dev.doctor4t.wathe.mixin.client;

import dev.doctor4t.wathe.Wathe;
import it.unimi.dsi.fastutil.longs.Long2ObjectLinkedOpenHashMap;
import it.unimi.dsi.fastutil.longs.LongSet;
import net.minecraft.server.integrated.IntegratedServer;
import net.minecraft.server.world.ChunkHolder;
import net.minecraft.server.world.ChunkTaskPrioritySystem;
import net.minecraft.server.world.ChunkTicketManager;
import net.minecraft.server.world.ServerChunkLoadingManager;
import net.minecraft.server.world.ServerLightingProvider;
import net.minecraft.server.world.ServerWorld;
import net.minecraft.world.poi.PointOfInterestStorage;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Queue;

/**
 * 门存盘修复版 B 继续保留慢保存观测。1.21.1 在打印 Saving worlds 后，要等每个维度的区块管理器返回 false，
 * 才会进入最后的 save 和 close。渲染线程此时仍可绘制退场动效，仅凭画面无法判断等待原因。
 *
 * 这个类只登记在 client 表，在集成服务器自己的关闭线程读取原版已作出的判断。
 * 不跨线程访问区块集合、不新增后台任务、不等待 Future、不干预票据、存盘和关闭条件。
 * 每个维度各有一个管理器，计时随实例销毁，不持有上一个存档或上一次多人连接。
 */
@Mixin(ServerChunkLoadingManager.class)
abstract class IntegratedSaveTraceMixin {
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> currentChunkHolders;
    @Shadow @Final private Long2ObjectLinkedOpenHashMap<ChunkHolder> chunksToUnload;
    @Shadow @Final private ServerLightingProvider lightingProvider;
    @Shadow @Final private PointOfInterestStorage pointOfInterestStorage;
    @Shadow @Final private ChunkTaskPrioritySystem chunkTaskPrioritySystem;
    @Shadow @Final private Queue<Runnable> unloadTaskQueue;
    @Shadow @Final LongSet unloadedChunks;
    @Shadow @Final ServerWorld world;
    @Shadow public abstract ChunkTicketManager getTicketManager();

    @Unique private long wathe$saveStartNs;
    @Unique private long wathe$nextReportMs = 3000L;
    @Unique private long wathe$saveChecks;

    @Inject(method = "shouldDelayShutdown", at = @At("RETURN"), require = 0)
    private void wathe$observeSaveWait(CallbackInfoReturnable<Boolean> result) {
        if (!result.getReturnValueZ() || !(world.getServer() instanceof IntegratedServer server)
                || !server.isOnThread() || server.isRunning()) {
            return;
        }
        long now = System.nanoTime();
        if (++wathe$saveChecks == 1L) {
            wathe$saveStartNs = now;
            return;
        }
        long elapsedMs = (now - wathe$saveStartNs) / 1_000_000L;
        if (elapsedMs < wathe$nextReportMs) return;

        // 正常保存不扫描集合。长等待先每五秒取样，半分钟后降至每半分钟一次。
        // 只写数量和状态，不记录存档名、玩家、坐标或地址。采样异常时也必须交还原版判断。
        wathe$nextReportMs = elapsedMs + (elapsedMs < 30_000L ? 5_000L : 30_000L);
        try {
            int pending = 0;
            int failed = 0;
            for (ChunkHolder holder : chunksToUnload.values()) {
                var future = holder.getSavingFuture();
                if (!future.isDone()) pending++;
                else if (future.isCompletedExceptionally()) failed++;
            }
            Wathe.LOGGER.warn("[WatheSave/B] dimension={} ms={} checks={} active={} unloading={} pending={} failed={} "
                            + "light={} poi={} retiring={} queued={} priority={} tickets={}",
                    world.getRegistryKey().getValue(), elapsedMs, wathe$saveChecks, currentChunkHolders.size(),
                    chunksToUnload.size(), pending, failed, lightingProvider.hasUpdates(),
                    pointOfInterestStorage.hasUnsavedElements(), unloadedChunks.size(), unloadTaskQueue.size(),
                    chunkTaskPrioritySystem.shouldDelayShutdown(), getTicketManager().shouldDelayShutdown());
        } catch (RuntimeException error) {
            wathe$nextReportMs = Long.MAX_VALUE;
            Wathe.LOGGER.warn("[WatheSave/B] 停止本维度的诊断采样，继续原版保存", error);
        }
    }
}
