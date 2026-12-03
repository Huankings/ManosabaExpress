# Wathe 体力消耗 API

`PlayerStaminaApi` 的 `consumeStamina` 和 `consumeStaminaFromServerTick` 先运行消耗许可，再计算消耗量。后者是本体移动 tick 的低频同步入口。强制调整用 `drainStamina`、`clearStamina` 或 `setStamina`。

- 用 `registerConsumptionRule` 返回 `PASS`、`CONSUME` 或 `SKIP`。规则读取未乘倍率的 `requestedAmount`。
- 用 `registerConsumptionMultiplier(id, priority, modifier)` 注册消耗倍率。过滤 `StaminaConsumptionContext.cause()` 可选择 `SPRINT`、`WALK` 或 `CUSTOM`。
- 有限非负倍率累乘，`1.0F` 表示原成本，`0.0F` 表示这次无需扣值。忽略无效倍率和负数。高优先级先执行，同级后注册者先执行，相同 ID 替换旧条目。规则运行时读取已同步状态，请保持只读。

```java
PlayerStaminaApi.registerConsumptionMultiplier(exampleId, PlayerStaminaApi.DEFAULT_PRIORITY, context ->
        context.cause() == PlayerStaminaApi.StaminaConsumptionCause.SPRINT
                && hasStaminaEffect(context.player()) ? 0.5F : 1.0F);
```

体力上限、回充和心情导致的移动限制仍由原机制管理。
