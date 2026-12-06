package com.haoran.custommcmod.client;

import com.haoran.custommcmod.entity.ModEntities;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.renderer.entity.EntityRenderers;

public class CustomMcModClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        EntityRenderers.register(ModEntities.MAD_TYRANT_CHIEF, MadTyrantChiefRenderer::new);
    }
}
