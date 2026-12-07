package com.haoran.custommcmod.registry;

import com.haoran.custommcmod.config.ModConfig;
import com.haoran.custommcmod.entity.MadTyrantChiefEntity;
import com.haoran.custommcmod.entity.ModEntities;
import com.haoran.custommcmod.registry.ModAltarContent;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.Locale;

/** Registers the permission-gated server commands for the mod. */
public final class ModCommands {
    private static final double STATUS_RADIUS = 64.0;

    private ModCommands() {}

    public static void register() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(
                    Commands.literal("custommcmod")
                            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                            .then(Commands.literal("summon")
                                    .executes(context -> summon(context, 1))
                                    .then(Commands.argument("phase", IntegerArgumentType.integer(1, 3))
                                            .executes(context -> summon(
                                                    context, IntegerArgumentType.getInteger(context, "phase")))))
                            .then(Commands.literal("reload").executes(ModCommands::reload))
                            .then(Commands.literal("status").executes(ModCommands::status))
                            .then(Commands.literal("give")
                                    .then(Commands.literal("ritual_core")
                                            .executes(context -> giveRitualCore(context, 1))
                                            .then(Commands.argument("数量", IntegerArgumentType.integer(1, 64))
                                                    .executes(context -> giveRitualCore(context,
                                                            IntegerArgumentType.getInteger(context, "数量"))))))
            );
        });
    }

    private static int giveRitualCore(CommandContext<CommandSourceStack> context, int count)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ItemStack stack = new ItemStack(ModAltarContent.CRIMSON_RITUAL_CORE, count);
        // Inventory.add returns true only when the full stack fits; partial insertion returns false.
        if (!player.getInventory().add(stack) && !stack.isEmpty()) {
            Block.popResource(player.level(), player.blockPosition(), stack);
        }
        source.sendSuccess(
                () -> Component.literal("已给予 " + count + " 个猩红仪式核心。"),
                false);
        return count;
    }

    private static int summon(CommandContext<CommandSourceStack> context, int phase)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        ServerLevel level = (ServerLevel) player.level();

        MadTyrantChiefEntity boss = ModEntities.MAD_TYRANT_CHIEF.create(
                level, EntitySpawnReason.COMMAND);
        if (boss == null) {
            source.sendFailure(Component.literal("无法创建狂徒魔酋长实体，请检查模组日志。"));
            return 0;
        }

        boss.setPos(player.getX(), player.getY(), player.getZ());
        boss.setInitialPhase(phase);
        if (!level.addFreshEntity(boss)) {
            source.sendFailure(Component.literal("狂徒魔酋长未能加入当前世界。"));
            return 0;
        }

        source.sendSuccess(
                () -> Component.literal("已在玩家位置召唤狂徒魔酋长，初始阶段：" + phase),
                false);
        return 1;
    }

    private static int reload(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();

        if (!ModConfig.load()) {
            source.sendFailure(Component.literal("配置重载失败，请检查 config/custommcmod.properties 与日志。"));
            return 0;
        }

        List<MadTyrantChiefEntity> bosses = findNearbyBosses(player);
        for (MadTyrantChiefEntity boss : bosses) {
            boss.refreshConfig();
        }

        source.sendSuccess(
                () -> Component.literal("配置已重载，并刷新附近 Boss 数量：" + bosses.size()),
                false);
        return 1;
    }

    private static int status(CommandContext<CommandSourceStack> context)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        List<MadTyrantChiefEntity> bosses = findNearbyBosses(player);

        if (bosses.isEmpty()) {
            source.sendSuccess(
                    () -> Component.literal("当前维度 " + (int)STATUS_RADIUS + " 格范围内没有存活的狂徒魔酋长。"),
                    false);
        } else {
            for (MadTyrantChiefEntity boss : bosses) {
                String message = String.format(
                        Locale.ROOT,
                        "狂徒魔酋长 #%d：阶段 %d，生命值 %.1f / %.1f",
                        boss.getId(), boss.getPhase(), boss.getHealth(), boss.getMaxHealth());
                source.sendSuccess(() -> Component.literal(message), false);
            }
        }

        String baseConfig = String.format(
                Locale.ROOT,
                "基础配置：生命 %.1f，近战 %.1f，移速 %.2f，追踪 %.1f，抗击退 %.2f，经验 %d",
                ModConfig.bossHealth, ModConfig.bossMeleeDamage, ModConfig.bossMovementSpeed,
                ModConfig.bossFollowRange, ModConfig.bossKnockbackResistance, ModConfig.bossExperienceReward);
        source.sendSuccess(() -> Component.literal(baseConfig), false);

        String aiConfig = String.format(
                Locale.ROOT,
                "AI 配置：近战寻路速度 %.2f，注视范围 %.1f",
                ModConfig.meleeGoalSpeed, ModConfig.lookAtPlayerRange);
        source.sendSuccess(() -> Component.literal(aiConfig), false);

        String phaseConfig = String.format(
                Locale.ROOT,
                "阶段配置：阈值 %.2f / %.2f，伤害倍率 %.2f / %.2f，移速倍率 %.2f / %.2f，回血 %.2f%%（上限 %.1f）",
                ModConfig.phaseTwoHealthThreshold, ModConfig.phaseThreeHealthThreshold,
                ModConfig.phaseTwoMeleeDamageMultiplier, ModConfig.phaseThreeMeleeDamageMultiplier,
                ModConfig.phaseTwoMovementSpeedMultiplier, ModConfig.phaseThreeMovementSpeedMultiplier,
                ModConfig.phaseTransitionHealPercent * 100.0, ModConfig.phaseTransitionHealCap);
        source.sendSuccess(() -> Component.literal(phaseConfig), false);

        String pulseConfig = String.format(
                Locale.ROOT,
                "脉冲配置：半径 %.1f / %.1f，伤害 %.1f / %.1f，冷却 %d / %d tick，转换等待 %d tick",
                ModConfig.phaseTwoPulseRadius, ModConfig.phaseThreePulseRadius,
                ModConfig.phaseTwoPulseDamage, ModConfig.phaseThreePulseDamage,
                ModConfig.phaseTwoPulseCooldown, ModConfig.phaseThreePulseCooldown,
                ModConfig.phaseTransitionPulseDelayTicks);
        source.sendSuccess(() -> Component.literal(pulseConfig), false);
        return 1;
    }

    private static List<MadTyrantChiefEntity> findNearbyBosses(ServerPlayer player) {
        if (!(player.level() instanceof ServerLevel serverLevel)) {
            return List.of();
        }
        AABB area = player.getBoundingBox().inflate(STATUS_RADIUS);
        return serverLevel.getEntitiesOfClass(MadTyrantChiefEntity.class, area)
                .stream()
                .filter(MadTyrantChiefEntity::isAlive)
                .toList();
    }
}
