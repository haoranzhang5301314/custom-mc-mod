package com.haoran.custommcmod.block;

import com.haoran.custommcmod.config.ModConfig;
import com.haoran.custommcmod.entity.MadTyrantChiefEntity;
import com.haoran.custommcmod.entity.ModEntities;
import com.haoran.custommcmod.registry.ModAltarContent;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

/**
 * Server-authoritative summoning altar. Cooldowns live in memory and reset on server restart.
 * No BlockEntity or persistent world data is used.
 */
public final class SummoningAltarBlock extends Block {
    private static final int TICKS_PER_SECOND = 20;
    private static final double PARTICLE_RADIUS = 0.9;
    private static final int PARTICLE_COUNT = 24;
    private static final Map<AltarKey, Long> COOLDOWNS = new HashMap<>();
    private static final Map<UUID, Long> PLAYER_INTERACTION_THROTTLES = new HashMap<>();

    static {
        // Clear in-memory state when either a dedicated or integrated server stops.
        ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
            COOLDOWNS.clear();
            PLAYER_INTERACTION_THROTTLES.clear();
        });
    }

    public SummoningAltarBlock(BlockBehaviour.Properties properties) {
        super(properties);
    }

    @Override
    protected InteractionResult useWithoutItem(
            BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hitResult) {
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        if (!(level instanceof ServerLevel serverLevel) || !(player instanceof ServerPlayer serverPlayer)) {
            return InteractionResult.SUCCESS;
        }

        // Apply a short per-player debounce before inventory/entity checks to suppress rapid retries.
        long serverTick = serverLevel.getServer().overworld().getGameTime();
        pruneExpiredPlayerInteractionThrottles(serverTick);
        int throttleTicks = ModConfig.altarInteractionThrottleTicks;
        if (throttleTicks > 0) {
            Long nextAllowedAt = PLAYER_INTERACTION_THROTTLES.get(serverPlayer.getUUID());
            if (nextAllowedAt != null && nextAllowedAt > serverTick) {
                return InteractionResult.SUCCESS;
            }
            PLAYER_INTERACTION_THROTTLES.put(serverPlayer.getUUID(), serverTick + throttleTicks);
        }

        // 1. Material check (creative players do not consume items).
        boolean creative = serverPlayer.getAbilities().instabuild;
        int ritualCoreCount = countRitualCores(serverPlayer);
        if (ModConfig.altarRequireIngredients && !creative
                && ritualCoreCount < ModConfig.altarIngredientCount) {
            serverPlayer.sendSystemMessage(Component.literal(
                    "召唤失败：需要 " + ModConfig.altarIngredientCount + " 个猩红仪式核心，背包中只有 "
                            + ritualCoreCount + " 个。"));
            return InteractionResult.SUCCESS;
        }

        // 2. Feature toggle.
        if (!ModConfig.altarEnabled) {
            serverPlayer.sendSystemMessage(Component.literal("召唤失败：召唤祭坛当前已禁用。"));
            return InteractionResult.SUCCESS;
        }

        // 3. Per-altar cooldown, keyed by dimension and immutable block position.
        AltarKey key = new AltarKey(serverLevel.dimension(), pos.immutable());
        long now = serverLevel.getGameTime();
        pruneExpiredCooldowns(now);
        Long expiresAt = COOLDOWNS.get(key);
        if (expiresAt != null && expiresAt > now) {
            long secondsLeft = (expiresAt - now + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
            serverPlayer.sendSystemMessage(Component.literal(
                    "召唤失败：祭坛仍在冷却中，剩余约 " + secondsLeft + " 秒。"));
            return InteractionResult.SUCCESS;
        }

        // 4. Enforce the configured alive-Boss cap in the configured radius.
        int radius = ModConfig.altarBossCheckRadius;
        AABB bossArea = new AABB(
                pos.getX() - radius, pos.getY() - radius, pos.getZ() - radius,
                pos.getX() + radius + 1.0, pos.getY() + radius + 1.0, pos.getZ() + radius + 1.0);
        long nearbyBosses = serverLevel.getEntitiesOfClass(MadTyrantChiefEntity.class, bossArea)
                .stream()
                .filter(MadTyrantChiefEntity::isAlive)
                .count();
        if (nearbyBosses >= ModConfig.altarMaxNearbyBosses) {
            serverPlayer.sendSystemMessage(Component.literal(
                    "召唤失败：附近 " + radius + " 格内已有 " + nearbyBosses
                            + " 个存活的狂徒魔酋长，达到上限。"));
            return InteractionResult.SUCCESS;
        }

        // 5. Create an unspawned candidate and validate its full bounding box above the altar.
        MadTyrantChiefEntity boss = ModEntities.MAD_TYRANT_CHIEF.create(
                serverLevel, EntitySpawnReason.TRIGGERED);
        if (boss == null) {
            serverPlayer.sendSystemMessage(Component.literal("召唤失败：无法创建狂徒魔酋长实体。"));
            return InteractionResult.SUCCESS;
        }
        double spawnX = pos.getX() + 0.5;
        double spawnY = pos.getY() + 1.0;
        double spawnZ = pos.getZ() + 0.5;
        boss.setPos(spawnX, spawnY, spawnZ);
        if (!serverLevel.noCollision(boss) || serverLevel.containsAnyLiquid(boss.getBoundingBox())) {
            serverPlayer.sendSystemMessage(Component.literal(
                    "召唤失败：祭坛上方 1–2 格空间不足或被液体占据，请清理后重试。"));
            return InteractionResult.SUCCESS;
        }

        // Commit only after every condition passes. Entity insertion happens before item deduction
        // so an insertion failure cannot consume the ingredient or start cooldown.
        boss.setInitialPhase(1);
        if (!serverLevel.addFreshEntity(boss)) {
            serverPlayer.sendSystemMessage(Component.literal("召唤失败：狂徒魔酋长未能加入当前世界。"));
            return InteractionResult.SUCCESS;
        }

        if (ModConfig.altarRequireIngredients && !creative) {
            consumeRitualCores(serverPlayer, ModConfig.altarIngredientCount);
        }
        long cooldownTicks = (long)ModConfig.altarCooldownSeconds * TICKS_PER_SECOND;
        COOLDOWNS.put(key, now + cooldownTicks);

        serverLevel.sendParticles(ParticleTypes.SOUL_FIRE_FLAME,
                spawnX, spawnY + 0.5, spawnZ, PARTICLE_COUNT, PARTICLE_RADIUS, 0.6, PARTICLE_RADIUS, 0.02);
        serverLevel.sendParticles(ParticleTypes.FLAME,
                spawnX, spawnY + 0.2, spawnZ, PARTICLE_COUNT, PARTICLE_RADIUS, 0.3, PARTICLE_RADIUS, 0.01);
        serverLevel.playSound(null, pos, SoundEvents.BLAZE_SHOOT, SoundSource.BLOCKS, 1.0F, 0.75F);

        serverPlayer.sendSystemMessage(Component.literal("召唤成功：狂徒魔酋长已降临！"));
        return InteractionResult.SUCCESS;
    }

    private static int countRitualCores(ServerPlayer player) {
        int total = 0;
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (stack.is(ModAltarContent.CRIMSON_RITUAL_CORE)) {
                total += stack.getCount();
            }
        }
        return total;
    }

    /** Consumes the requested amount across multiple inventory stacks. */
    private static void consumeRitualCores(ServerPlayer player, int amount) {
        int remaining = amount;
        for (int slot = 0; slot < player.getInventory().getContainerSize() && remaining > 0; slot++) {
            ItemStack stack = player.getInventory().getItem(slot);
            if (!stack.is(ModAltarContent.CRIMSON_RITUAL_CORE)) {
                continue;
            }
            int consumed = Math.min(remaining, stack.getCount());
            stack.shrink(consumed);
            remaining -= consumed;
        }
    }

    private static void pruneExpiredCooldowns(long now) {
        Iterator<Map.Entry<AltarKey, Long>> iterator = COOLDOWNS.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue() <= now) {
                iterator.remove();
            }
        }
    }

    private static void pruneExpiredPlayerInteractionThrottles(long now) {
        Iterator<Map.Entry<UUID, Long>> iterator = PLAYER_INTERACTION_THROTTLES.entrySet().iterator();
        while (iterator.hasNext()) {
            if (iterator.next().getValue() <= now) {
                iterator.remove();
            }
        }
    }

    private record AltarKey(ResourceKey<Level> dimension, BlockPos pos) {}
}
