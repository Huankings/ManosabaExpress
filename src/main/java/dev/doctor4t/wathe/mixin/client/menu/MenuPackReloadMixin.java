package dev.doctor4t.wathe.mixin.client.menu;

import com.llamalad7.mixinextras.injector.wrapmethod.WrapMethod;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import dev.doctor4t.wathe.client.gui.menu.MenuNavigation;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.resource.ResourcePackManager;
import net.minecraft.text.Text;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.util.Collection;
import java.util.List;
import java.util.concurrent.CompletableFuture;

final class MenuPackReloadMixin {
    private MenuPackReloadMixin() {
    }

    @Mixin(OptionsScreen.class)
    abstract static class Options {
        @Shadow private void refreshResourcePacks(ResourcePackManager manager) {
            throw new AssertionError();
        }

        @WrapMethod(method = "refreshResourcePacks")
        private void wathe$captureUserPackChange(ResourcePackManager manager, Operation<Void> original) {
            MenuNavigation.applyingPacks(MinecraftClient.getInstance(), (Screen) (Object) this,
                    () -> original.call(manager), this::refreshResourcePacks);
        }
    }

    @Mixin(MinecraftClient.class)
    abstract static class Client {
        @Inject(method = "reloadResources()Ljava/util/concurrent/CompletableFuture;", at = @At("RETURN"))
        private void wathe$trackActualReload(CallbackInfoReturnable<CompletableFuture<Void>> cir) {
            MenuNavigation.trackPackReload(cir.getReturnValue());
        }

        @ModifyArg(method = "onResourceReloadFailure", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/resource/ResourcePackManager;setEnabledProfiles(Ljava/util/Collection;)V"))
        private Collection<String> wathe$restorePreviouslyAppliedPackIds(Collection<String> vanilla) {
            return MenuNavigation.recoverPackSelection((MinecraftClient) (Object) this, List.copyOf(vanilla));
        }

        @Inject(method = "onResourceReloadFailure", at = @At(value = "INVOKE",
                target = "Lnet/minecraft/client/option/GameOptions;write()V"))
        private void wathe$saveRecoveredPackSettings(CallbackInfo ci) {
            // 原版此处已经清空 options 列表。先填入上一次成功的选择，再由原版保存并执行异步重载。
            MenuNavigation.saveRecoveredPacks((MinecraftClient) (Object) this);
        }

        @Inject(method = "showResourceReloadFailureToast", at = @At("HEAD"))
        private void wathe$returnToPackListAfterSuccessfulFallback(Text description, CallbackInfo ci) {
            MenuNavigation.finishPackRecovery(true);
        }

        @Inject(method = "onForcedResourceReloadFailure", at = @At("HEAD"))
        private void wathe$clearFailedRecovery(CallbackInfo ci) {
            // 连旧资源都无法重新加载时，保留原版的最终错误处理，不再次打开一个不可用的列表。
            MenuNavigation.finishPackRecovery(false);
        }
    }
}
