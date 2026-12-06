package com.haoran.custommcmod;

import com.haoran.custommcmod.config.ModConfig;
import com.haoran.custommcmod.entity.BossAnimationEvents;
import com.haoran.custommcmod.entity.ModEntities;
import com.haoran.custommcmod.registry.ModAltarContent;
import com.haoran.custommcmod.registry.ModCommands;
import net.fabricmc.api.ModInitializer;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CustomMcMod implements ModInitializer {
    public static final String MOD_ID = "custommcmod";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    @Override
    public void onInitialize() {
        ModConfig.load();
        ModEntities.register();
        ModAltarContent.register();
        BossAnimationEvents.register();
        ModCommands.register();
        LOGGER.info("[自制MC模组] 狂徒魔酋长实体、祭坛内容、配置、动画事件与命令已初始化");
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
