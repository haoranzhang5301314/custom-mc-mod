package com.haoran.custommcmod.entity;

import com.haoran.custommcmod.CustomMcMod;
import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.core.Registry;

public final class ModEntities {
    public static final ResourceKey<EntityType<?>> MAD_TYRANT_CHIEF_KEY =
            ResourceKey.create(Registries.ENTITY_TYPE, CustomMcMod.id("mad_tyrant_chief"));

    public static final EntityType<MadTyrantChiefEntity> MAD_TYRANT_CHIEF = Registry.register(
            BuiltInRegistries.ENTITY_TYPE,
            MAD_TYRANT_CHIEF_KEY,
            EntityType.Builder.<MadTyrantChiefEntity>of(MadTyrantChiefEntity::new, MobCategory.MONSTER)
                    .sized(1.15f, 2.85f)
                    .clientTrackingRange(10)
                    .build(MAD_TYRANT_CHIEF_KEY)
    );

    private ModEntities() {}

    public static void register() {
        FabricDefaultAttributeRegistry.register(MAD_TYRANT_CHIEF, MadTyrantChiefEntity.createAttributes());
        CustomMcMod.LOGGER.info("已注册实体：狂徒魔酋长");
    }
}
