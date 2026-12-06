package com.haoran.custommcmod.client;

import com.haoran.custommcmod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

public class CustomMcModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRendererRegistry.register(ModEntities.MAD_TYRANT_CHIEF, MadTyrantChiefRenderer::new);
    }
}
