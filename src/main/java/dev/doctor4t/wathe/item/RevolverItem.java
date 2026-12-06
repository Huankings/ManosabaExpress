package dev.doctor4t.wathe.item;

import dev.doctor4t.wathe.Wathe;
import dev.doctor4t.wathe.api.combat.WeaponTargetingApi;
import dev.doctor4t.wathe.client.WatheClient;
import dev.doctor4t.wathe.client.particle.HandParticle;
import dev.doctor4t.wathe.client.render.WatheRenderLayers;
import dev.doctor4t.wathe.game.GameConstants;
import dev.doctor4t.wathe.util.GunShootPayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.entity.Entity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.world.World;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public class RevolverItem extends Item {
    public RevolverItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(@NotNull World world, @NotNull PlayerEntity user, Hand hand) {
        ItemStack stack = user.getStackInHand(hand);
        if (world.isClient) {
            HitResult collision = getGunAttackTarget(user, stack);
            if (collision instanceof EntityHitResult entityHitResult) {
                Entity target = entityHitResult.getEntity();
                ClientPlayNetworking.send(new GunShootPayload(target.getId()));
            } else {
                ClientPlayNetworking.send(new GunShootPayload(-1));
            }
            user.setPitch(user.getPitch() - 4);
            spawnHandParticle();
        }
        return TypedActionResult.consume(stack);
    }

    public static void spawnHandParticle() {
        HandParticle handParticle = new HandParticle()
                .setTexture(Wathe.id("textures/particle/gunshot.png"))
                .setPos(0.1f, 0.275f, -0.2f)
                .setMaxAge(3)
                .setSize(0.5f)
                .setVelocity(0f, 0f, 0f)
                .setLight(15, 15)
                .setAlpha(1f, 0.1f)
                .setRenderLayer(WatheRenderLayers::additive);
        WatheClient.handParticleManager.spawn(handParticle);
    }

    public static @Nullable HitResult getGunTarget(PlayerEntity user) {
        return getGunTarget(user, user.getMainHandStack());
    }

    public static @Nullable HitResult getGunTarget(PlayerEntity user, ItemStack stack) {
        /*
         * 这个方法保留“准心 / HUD 目标”的旧语义：
         * 只要某个扩展通过 TargetVisibilityApi 拒绝 TARGET，左轮准心就不能变成命中态。
         * 真正开火发包请走 getGunAttackTarget，不要再把准心隐藏误当成攻击免疫。
         */
        return WeaponTargetingApi.resolveVisibleGunTarget(user, stack, GameConstants.REVOLVER_TARGET_RANGE);
    }

    public static @Nullable HitResult getGunAttackTarget(PlayerEntity user) {
        return getGunAttackTarget(user, user.getMainHandStack());
    }

    public static @Nullable HitResult getGunAttackTarget(PlayerEntity user, ItemStack stack) {
        // 真实开火直接询问 ATTACK 覆写链，近处的伪装者可命中，也不会被身后可见玩家抢走发包。
        return WeaponTargetingApi.resolveAttackableGunTarget(user, stack, GameConstants.REVOLVER_TARGET_RANGE);
    }
}
