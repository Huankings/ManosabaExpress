package dev.doctor4t.wathe.mixin.client;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import com.llamalad7.mixinextras.injector.v2.WrapWithCondition;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import com.llamalad7.mixinextras.sugar.Local;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.api.psycho.PsychoModeApi;
import dev.doctor4t.wathe.api.combat.BatAttackApi;
import dev.doctor4t.wathe.cca.PlayerPsychoComponent;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.index.tag.WatheItemTags;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.client.render.item.HeldItemRenderer;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(MinecraftClient.class)
public class MinecraftClientMixin {
    @Shadow
    @Nullable
    public ClientPlayerEntity player;
    @Shadow
    @Nullable
    public ClientPlayerInteractionManager interactionManager;

    @Shadow
    public int attackCooldown;

    @ModifyReturnValue(method = "hasOutline", at = @At("RETURN"))
    public boolean wathe$hasInstinctOutline(boolean original, @Local(argsOnly = true) Entity entity) {
        if (WatheClient.getInstinctHighlight(entity) != -1) return true;
        return original;
    }

    @WrapWithCondition(method = "doItemUse",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/render/item/HeldItemRenderer;resetEquipProgress(Lnet/minecraft/util/Hand;)V"
            ))
    private boolean wathe$cancelRevolverUpdateAnimation(HeldItemRenderer instance, Hand hand) {
        return !MinecraftClient.getInstance().player.getStackInHand(hand).isIn(WatheItemTags.GUNS);
    }

    @Inject(method = "doAttack", at = @At("HEAD"), cancellable = true)
    private void wathe$attackBatTarget(CallbackInfoReturnable<Boolean> cir) {
        ClientPlayerEntity localPlayer = this.player;
        if (localPlayer == null || this.interactionManager == null || this.attackCooldown > 0 || localPlayer.isSpectator()) {
            return;
        }

        ItemStack stack = localPlayer.getMainHandStack();
        if (!BatAttackApi.isBatWeapon(localPlayer, stack)) {
            return;
        }

        HitResult vanillaTarget = MinecraftClient.getInstance().crosshairTarget;
        EntityHitResult attackTarget = BatAttackApi.getAttackTarget(localPlayer, vanillaTarget);
        if (attackTarget == null || WeaponTargetingApi.isSameEntityTarget(vanillaTarget, attackTarget)) {
            // 未补到目标时，正常挖掘、挥空及实体攻击继续走原版输入。实际玩家命中由服务端复核。
            return;
        }
        // 草花轮廓或伪装可能隐藏准心目标。此处只补一次原版攻击包，不能再用 OUTLINE 重判并拦掉它。
        this.interactionManager.attackEntity(localPlayer, attackTarget.getEntity());
        localPlayer.swingHand(Hand.MAIN_HAND);
        cir.setReturnValue(true);
    }

    @WrapOperation(method = "handleInputEvents", at = @At(value = "FIELD", target = "Lnet/minecraft/entity/player/PlayerInventory;selectedSlot:I"))
    private void wathe$invalid(@NotNull PlayerInventory instance, int value, Operation<Void> original) {
        int oldSlot = instance.selectedSlot;
        PlayerPsychoComponent component = PlayerPsychoComponent.KEY.get(instance.player);
        if (component.isPsychoActive()
                && component.getProfile().lockHotbar()
                && PsychoModeApi.isLockedItem(instance.player, instance.getStack(oldSlot))
                && !PsychoModeApi.isLockedItem(instance.player, instance.getStack(value))
        ) return;
        original.call(instance, value);
    }
}
