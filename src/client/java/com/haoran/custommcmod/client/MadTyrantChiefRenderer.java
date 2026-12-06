package com.haoran.custommcmod.client;

import com.geckolib.renderer.GeoEntityRenderer;
import com.haoran.custommcmod.entity.MadTyrantChiefEntity;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.state.EntityRenderState;

public class MadTyrantChiefRenderer extends GeoEntityRenderer<MadTyrantChiefEntity, EntityRenderState> {
    public MadTyrantChiefRenderer(EntityRendererProvider.Context context) {
        super(context, new MadTyrantChiefModel());
        this.shadowRadius = 0.85f;
        this.withScale(1.35f, 1.35f);
    }
}
