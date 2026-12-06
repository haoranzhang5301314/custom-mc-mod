package com.haoran.custommcmod.client.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public class CustomMcMixinClient {
	@Inject(at = @At("HEAD"), method = "run")
	private void init(CallbackInfo info) {
		// 客户端启动时触发（示例注入点，后续替换成自制模组逻辑）
	}
}
