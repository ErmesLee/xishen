package com.xishen.client.mob;

import com.mojang.blaze3d.vertex.PoseStack;
import com.xishen.XishenMod;
import com.xishen.entity.AbyssShadowBugEntity;
import com.xishen.entity.ApocalypseBossEntity;
import com.xishen.entity.ApocalypseSpec;
import com.xishen.entity.CalamitySpec;
import com.xishen.entity.CursedAbyssalFishEntity;
import com.xishen.entity.GrayCalamityEntity;
import com.xishen.entity.GrayMistWraithEntity;
import com.xishen.entity.RotFleshStalkEntity;
import com.xishen.entity.SighBoneHoundEntity;
import com.xishen.entity.VainHollowSkinEntity;
import com.xishen.entity.XishenEntities;

import net.fabricmc.fabric.api.client.rendering.v1.EntityModelLayerRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;

import net.minecraft.client.model.EntityModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.MobRenderer;
import net.minecraft.client.renderer.entity.RenderLayerParent;
import net.minecraft.client.renderer.entity.layers.EyesLayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;

import java.util.EnumMap;
import java.util.Map;

/**
 * 32 种灰界原生生物的客户端 3D 模型层、渲染器与发光眼/咒文层统一注册入口。
 */
public final class GrayRealmMobRenderers {
	private GrayRealmMobRenderers() {
	}

	public static final ModelLayerLocation ABYSS_SHADOW_BUG_LAYER =
			new ModelLayerLocation(XishenMod.id("abyss_shadow_bug"), "main");
	public static final ModelLayerLocation CURSED_ABYSSAL_FISH_LAYER =
			new ModelLayerLocation(XishenMod.id("cursed_abyssal_fish"), "main");
	public static final ModelLayerLocation SIGH_BONE_HOUND_LAYER =
			new ModelLayerLocation(XishenMod.id("sigh_bone_hound"), "main");
	public static final ModelLayerLocation ROT_FLESH_STALK_LAYER =
			new ModelLayerLocation(XishenMod.id("rot_flesh_stalk"), "main");
	public static final ModelLayerLocation VAIN_HOLLOW_SKIN_LAYER =
			new ModelLayerLocation(XishenMod.id("vain_hollow_skin"), "main");
	public static final ModelLayerLocation GRAY_MIST_WRAITH_LAYER =
			new ModelLayerLocation(XishenMod.id("gray_mist_wraith"), "main");

	private static final Map<CalamitySpec, ModelLayerLocation> CALAMITY_LAYERS = new EnumMap<>(CalamitySpec.class);
	private static final Map<ApocalypseSpec, ModelLayerLocation> APOCALYPSE_LAYERS = new EnumMap<>(ApocalypseSpec.class);

	public static void register() {
		EntityModelLayerRegistry.registerModelLayer(ABYSS_SHADOW_BUG_LAYER, AbyssShadowBugModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(CURSED_ABYSSAL_FISH_LAYER, CursedAbyssalFishModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(SIGH_BONE_HOUND_LAYER, SighBoneHoundModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(ROT_FLESH_STALK_LAYER, RotFleshStalkModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(VAIN_HOLLOW_SKIN_LAYER, VainHollowSkinModel::createBodyLayer);
		EntityModelLayerRegistry.registerModelLayer(GRAY_MIST_WRAITH_LAYER, GrayMistWraithModel::createBodyLayer);

		EntityRendererRegistry.register(XishenEntities.ABYSS_SHADOW_BUG, AbyssShadowBugRenderer::new);
		EntityRendererRegistry.register(XishenEntities.CURSED_ABYSSAL_FISH, CursedAbyssalFishRenderer::new);
		EntityRendererRegistry.register(XishenEntities.SIGH_BONE_HOUND, SighBoneHoundRenderer::new);
		EntityRendererRegistry.register(XishenEntities.ROT_FLESH_STALK, RotFleshStalkRenderer::new);
		EntityRendererRegistry.register(XishenEntities.VAIN_HOLLOW_SKIN, VainHollowSkinRenderer::new);
		EntityRendererRegistry.register(XishenEntities.GRAY_MIST_WRAITH, GrayMistWraithRenderer::new);

		for (CalamitySpec spec : CalamitySpec.ALL) {
			ModelLayerLocation layer = new ModelLayerLocation(XishenMod.id(spec.id), "main");
			CALAMITY_LAYERS.put(spec, layer);
			EntityModelLayerRegistry.registerModelLayer(layer, () -> CalamityModelFactory.createLayer(spec.modelKind));
			EntityRendererRegistry.register(XishenEntities.getCalamity(spec), ctx -> new CalamityRenderer(ctx, spec, layer));
		}

		for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
			ModelLayerLocation layer = new ModelLayerLocation(XishenMod.id(spec.id), "main");
			APOCALYPSE_LAYERS.put(spec, layer);
			EntityModelLayerRegistry.registerModelLayer(layer, () -> ApocalypseModelFactory.createLayer(spec));
			EntityRendererRegistry.register(XishenEntities.getApocalypse(spec), ctx -> new ApocalypseRenderer(ctx, spec, layer));
		}
	}

	private static final class SimpleGlowLayer<T extends Entity, M extends EntityModel<T>> extends EyesLayer<T, M> {
		private final RenderType renderType;

		SimpleGlowLayer(RenderLayerParent<T, M> parent, ResourceLocation glowTexture) {
			super(parent);
			this.renderType = RenderType.eyes(glowTexture);
		}

		@Override
		public RenderType renderType() {
			return this.renderType;
		}
	}

	private static final class AbyssShadowBugRenderer extends MobRenderer<AbyssShadowBugEntity, AbyssShadowBugModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/abyss_shadow_bug.png");
		private static final ResourceLocation EYES = XishenMod.id("textures/entity/abyss_shadow_bug_eyes.png");

		AbyssShadowBugRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new AbyssShadowBugModel(ctx.bakeLayer(ABYSS_SHADOW_BUG_LAYER)), 0.6F);
			this.addLayer(new SimpleGlowLayer<>(this, EYES));
		}

		@Override
		public ResourceLocation getTextureLocation(AbyssShadowBugEntity entity) {
			return TEX;
		}
	}

	private static final class CursedAbyssalFishRenderer extends MobRenderer<CursedAbyssalFishEntity, CursedAbyssalFishModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/cursed_abyssal_fish.png");
		private static final ResourceLocation RUNES = XishenMod.id("textures/entity/cursed_abyssal_fish_runes.png");

		CursedAbyssalFishRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new CursedAbyssalFishModel(ctx.bakeLayer(CURSED_ABYSSAL_FISH_LAYER)), 1.0F);
			this.addLayer(new SimpleGlowLayer<>(this, RUNES));
		}

		@Override
		protected void scale(CursedAbyssalFishEntity entity, PoseStack poseStack, float partialTick) {
			// 原著：禁忌之海深海生物体型极为庞大
			poseStack.scale(1.55F, 1.55F, 1.55F);
		}

		@Override
		public ResourceLocation getTextureLocation(CursedAbyssalFishEntity entity) {
			return TEX;
		}
	}

	private static final class SighBoneHoundRenderer extends MobRenderer<SighBoneHoundEntity, SighBoneHoundModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/sigh_bone_hound.png");

		SighBoneHoundRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new SighBoneHoundModel(ctx.bakeLayer(SIGH_BONE_HOUND_LAYER)), 0.55F);
		}

		@Override
		protected void scale(SighBoneHoundEntity entity, PoseStack poseStack, float partialTick) {
			poseStack.scale(1.18F, 1.18F, 1.18F);
		}

		@Override
		public ResourceLocation getTextureLocation(SighBoneHoundEntity entity) {
			return TEX;
		}
	}

	private static final class RotFleshStalkRenderer extends MobRenderer<RotFleshStalkEntity, RotFleshStalkModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/rot_flesh_stalk.png");

		RotFleshStalkRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new RotFleshStalkModel(ctx.bakeLayer(ROT_FLESH_STALK_LAYER)), 0.7F);
		}

		@Override
		protected void scale(RotFleshStalkEntity entity, PoseStack poseStack, float partialTick) {
			poseStack.scale(1.15F, 1.15F, 1.15F);
		}

		@Override
		public ResourceLocation getTextureLocation(RotFleshStalkEntity entity) {
			return TEX;
		}
	}

	private static final class VainHollowSkinRenderer extends MobRenderer<VainHollowSkinEntity, VainHollowSkinModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/vain_hollow_skin.png");

		VainHollowSkinRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new VainHollowSkinModel(ctx.bakeLayer(VAIN_HOLLOW_SKIN_LAYER)), 0.45F);
		}

		@Override
		protected void scale(VainHollowSkinEntity entity, PoseStack poseStack, float partialTick) {
			poseStack.scale(1.08F, 1.12F, 1.08F);
		}

		@Override
		public ResourceLocation getTextureLocation(VainHollowSkinEntity entity) {
			return TEX;
		}
	}

	private static final class GrayMistWraithRenderer extends MobRenderer<GrayMistWraithEntity, GrayMistWraithModel> {
		private static final ResourceLocation TEX = XishenMod.id("textures/entity/gray_mist_wraith.png");
		private static final ResourceLocation EYES = XishenMod.id("textures/entity/gray_mist_wraith_eyes.png");

		GrayMistWraithRenderer(EntityRendererProvider.Context ctx) {
			super(ctx, new GrayMistWraithModel(ctx.bakeLayer(GRAY_MIST_WRAITH_LAYER)), 0.4F);
			this.addLayer(new SimpleGlowLayer<>(this, EYES));
		}

		@Override
		public ResourceLocation getTextureLocation(GrayMistWraithEntity entity) {
			return TEX;
		}
	}

	private static final class CalamityRenderer
			extends MobRenderer<GrayCalamityEntity, CalamityModelFactory.CalamityModel> {
		private final CalamitySpec spec;
		private final ResourceLocation tex;

		CalamityRenderer(EntityRendererProvider.Context ctx, CalamitySpec spec, ModelLayerLocation layer) {
			super(ctx, new CalamityModelFactory.CalamityModel(ctx.bakeLayer(layer), spec.modelKind),
					Math.min(1.8F, Math.max(0.4F, spec.hitboxW * 0.55F)));
			this.spec = spec;
			this.tex = XishenMod.id("textures/entity/" + spec.id + ".png");
			if (spec.hasGlowLayer) {
				this.addLayer(new SimpleGlowLayer<>(this, XishenMod.id("textures/entity/" + spec.id + "_glow.png")));
			}
		}

		@Override
		protected void scale(GrayCalamityEntity entity, PoseStack poseStack, float partialTick) {
			float s = this.spec.renderScale;
			poseStack.scale(s, s, s);
		}

		@Override
		public ResourceLocation getTextureLocation(GrayCalamityEntity entity) {
			return this.tex;
		}
	}

	private static final class ApocalypseRenderer
			extends MobRenderer<ApocalypseBossEntity, ApocalypseModelFactory.ApocalypseModel> {
		private final ApocalypseSpec spec;
		private final ResourceLocation tex;

		ApocalypseRenderer(EntityRendererProvider.Context ctx, ApocalypseSpec spec, ModelLayerLocation layer) {
			super(ctx, new ApocalypseModelFactory.ApocalypseModel(ctx.bakeLayer(layer), spec),
					Math.min(2.6F, Math.max(0.8F, spec.hitboxW * 0.65F)));
			this.spec = spec;
			this.tex = XishenMod.id("textures/entity/" + spec.id + ".png");
			this.addLayer(new SimpleGlowLayer<>(this, XishenMod.id("textures/entity/" + spec.id + "_glow.png")));
		}

		@Override
		protected void scale(ApocalypseBossEntity entity, PoseStack poseStack, float partialTick) {
			float s = this.spec.renderScale;
			poseStack.scale(s, s, s);
		}

		@Override
		public ResourceLocation getTextureLocation(ApocalypseBossEntity entity) {
			return this.tex;
		}
	}
}
