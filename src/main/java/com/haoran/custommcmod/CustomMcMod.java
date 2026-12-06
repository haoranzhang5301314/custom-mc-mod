package com.haoran.custommcmod;

import net.fabricmc.api.ModInitializer;

import net.minecraft.resources.Identifier;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CustomMcMod implements ModInitializer {
	public static final String MOD_ID = "custommcmod";

	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	@Override
	public void onInitialize() {
		// 模组初始化入口：注册物品、方块、命令等（后续在这里扩展自制模组内容）
		LOGGER.info("[自制MC模组] 初始化完成");
	}

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}
}
