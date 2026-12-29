package com.xishen.client;

import com.xishen.XishenMod;
import com.xishen.entity.PuppetEntity;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.resources.ResourceLocation;

/**
 * 偶神道提线木偶渲染器：复用标准人形模型与专属木偶雕纹贴图。
 */
public class PuppetRenderer extends HumanoidMobRenderer<PuppetEntity, HumanoidModel<PuppetEntity>> {
	private static final ResourceLocation TEXTURE = XishenMod.id("textures/entity/wooden_puppet.png");

	public PuppetRenderer(EntityRendererProvider.Context context) {
		super(context, new HumanoidModel<>(context.bakeLayer(ModelLayers.PLAYER)), 0.45F);
	}

	@Override
	public ResourceLocation getTextureLocation(PuppetEntity entity) {
		return TEXTURE;
	}
}
