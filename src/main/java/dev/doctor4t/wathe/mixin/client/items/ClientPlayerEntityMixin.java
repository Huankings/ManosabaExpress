package dev.doctor4t.wathe.mixin.client.items;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import dev.doctor4t.wathe.api.client.input.BlindnessSprintApi;
import net.minecraft.client.network.ClientPlayerEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ClientPlayerEntity.class)
public class ClientPlayerEntityMixin {
    // 只接管起跑中的失明检查。雾效、体力及其它起跑条件继续走原流程。
    @ModifyExpressionValue(method = "canStartSprinting", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/network/ClientPlayerEntity;hasStatusEffect(Lnet/minecraft/registry/entry/RegistryEntry;)Z"))
    private boolean wathe$resolveBlindnessSprintBlock(boolean original) {
        return original && BlindnessSprintApi.blocksSprint((ClientPlayerEntity) (Object) this);
    }

    @ModifyExpressionValue(method = "tickMovement", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/network/ClientPlayerEntity;isUsingItem()Z"))
    public boolean wathe$disableItemSlowdown(boolean original) {
        return false;
    }

}
