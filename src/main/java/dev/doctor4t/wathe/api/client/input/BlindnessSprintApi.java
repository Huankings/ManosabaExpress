package dev.doctor4t.wathe.api.client.input;

import net.fabricmc.api.EnvType;
import net.fabricmc.api.Environment;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.util.Identifier;

import java.util.Comparator;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

/** 只处理原版起跑条件中的失明检查。规则只读当前实际药水及已同步的来源状态。 */
@Environment(EnvType.CLIENT)
public final class BlindnessSprintApi {
    private static final Map<Identifier, Entry> RULES = new HashMap<>();
    private static volatile Entry[] ordered = new Entry[0];
    private static long nextOrder;

    private BlindnessSprintApi() {}

    public static synchronized void registerRule(Identifier id, int priority, Rule rule) {
        RULES.put(Objects.requireNonNull(id), new Entry(priority, nextOrder++, Objects.requireNonNull(rule)));
        ordered = RULES.values().stream()
                .sorted(Comparator.comparingInt(Entry::priority).thenComparingLong(Entry::order).reversed())
                .toArray(Entry[]::new);
    }

    public static boolean blocksSprint(ClientPlayerEntity player) {
        StatusEffectInstance effect = player.getStatusEffect(StatusEffects.BLINDNESS);
        if (effect == null) return false;
        for (Entry entry : ordered) {
            Decision decision = entry.rule().resolve(player, effect);
            if (decision == Decision.ALLOW) return false;
            if (decision == Decision.BLOCK) return true;
        }
        return true;
    }

    public enum Decision { PASS, ALLOW, BLOCK }

    @FunctionalInterface
    public interface Rule {
        Decision resolve(ClientPlayerEntity player, StatusEffectInstance effect);
    }

    private record Entry(int priority, long order, Rule rule) {}
}
