package com.haoran.custommcmod.registry;

import com.haoran.custommcmod.CustomMcMod;
import com.haoran.custommcmod.block.SummoningAltarBlock;
import net.fabricmc.fabric.api.creativetab.v1.CreativeModeTabEvents;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;

/**
 * Registers the Nether-themed summoning altar and its ritual-core item.
 * Registers altar content and delegates server-side summoning to SummoningAltarBlock.
 */
public final class ModAltarContent {
    public static final ResourceKey<Block> SUMMONING_ALTAR_BLOCK_KEY =
            ResourceKey.create(Registries.BLOCK, CustomMcMod.id("summoning_altar"));
    public static final ResourceKey<Item> SUMMONING_ALTAR_ITEM_KEY =
            ResourceKey.create(Registries.ITEM, CustomMcMod.id("summoning_altar"));
    public static final ResourceKey<Item> CRIMSON_RITUAL_CORE_KEY =
            ResourceKey.create(Registries.ITEM, CustomMcMod.id("crimson_ritual_core"));

    public static final Block SUMMONING_ALTAR = Registry.register(
            BuiltInRegistries.BLOCK,
            SUMMONING_ALTAR_BLOCK_KEY,
            new SummoningAltarBlock(BlockBehaviour.Properties.of()
                    .setId(SUMMONING_ALTAR_BLOCK_KEY)
                    .strength(3.5F, 6.0F)
                    .sound(SoundType.NETHER_BRICKS))
    );

    public static final Item SUMMONING_ALTAR_ITEM = Registry.register(
            BuiltInRegistries.ITEM,
            SUMMONING_ALTAR_ITEM_KEY,
            new BlockItem(SUMMONING_ALTAR, new Item.Properties().setId(SUMMONING_ALTAR_ITEM_KEY))
    );

    public static final Item CRIMSON_RITUAL_CORE = Registry.register(
            BuiltInRegistries.ITEM,
            CRIMSON_RITUAL_CORE_KEY,
            new Item(new Item.Properties().setId(CRIMSON_RITUAL_CORE_KEY))
    );

    private ModAltarContent() {}

    public static void register() {
        CreativeModeTabEvents.modifyOutputEvent(CreativeModeTabs.FUNCTIONAL_BLOCKS).register(output -> {
            output.accept(SUMMONING_ALTAR_ITEM);
            output.accept(CRIMSON_RITUAL_CORE);
        });
        CustomMcMod.LOGGER.info("已注册下界召唤祭坛与猩红仪式核心");
    }
}
