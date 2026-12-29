package com.xishen.client.mob;

import com.xishen.entity.CalamitySpec;
import com.xishen.entity.GrayCalamityEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 26 种原著灰界灾厄的 21 套独立 3D 像素体态模型工厂与骨骼动画驱动（64×64 无重叠 UV）。
 */
public final class CalamityModelFactory {
	private CalamityModelFactory() {
	}

	public static LayerDefinition createLayer(CalamitySpec.ModelKind kind) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		switch (kind) {
			case CENTIPEDE -> buildCentipede(root);
			case SCORPION -> buildScorpion(root);
			case SERPENT -> buildSerpent(root);
			case TOAD -> buildToad(root);
			case GECKO -> buildGecko(root);
			case EEL -> buildEel(root);
			case FLYING_FISH -> buildFlyingFish(root);
			case CATFISH -> buildCatfish(root);
			case OCTOPUS -> buildOctopus(root);
			case SEA_GIANT -> buildSeaGiant(root);
			case TURTLE -> buildTurtle(root);
			case HORSE -> buildHorse(root);
			case EAGLE -> buildEagle(root);
			case LION -> buildLion(root);
			case BEHEMOTH -> buildBehemoth(root);
			case TENDRIL -> buildTendril(root);
			case PUMPKIN -> buildPumpkin(root);
			case WILLOW -> buildWillow(root);
			case WEASEL -> buildWeasel(root);
			case STITCHED_SKIN -> buildStitchedSkin(root);
			case LIZARD -> buildLizard(root);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	private static void buildCentipede(PartDefinition root) {
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -7.0F, 8, 5, 7),
				PartPose.offset(0.0F, 20.0F, -5.0F));
		head.addOrReplaceChild("jaw_l",
				CubeListBuilder.create().texOffs(32, 0).addBox(2.0F, -1.0F, -11.0F, 2, 2, 5),
				PartPose.rotation(0.0F, -0.22F, 0.0F));
		head.addOrReplaceChild("jaw_r",
				CubeListBuilder.create().texOffs(32, 0).addBox(-4.0F, -1.0F, -11.0F, 2, 2, 5),
				PartPose.rotation(0.0F, 0.22F, 0.0F));
		head.addOrReplaceChild("ant_l",
				CubeListBuilder.create().texOffs(46, 0).addBox(2.0F, -4.0F, -11.0F, 1, 1, 6),
				PartPose.rotation(-0.25F, -0.35F, 0.0F));
		head.addOrReplaceChild("ant_r",
				CubeListBuilder.create().texOffs(46, 0).addBox(-3.0F, -4.0F, -11.0F, 1, 1, 6),
				PartPose.rotation(-0.25F, 0.35F, 0.0F));

		float[] segZ = { -1.5F, 5.0F, 11.5F, 18.0F };
		for (int i = 0; i < 4; i++) {
			boolean last = (i == 3);
			PartDefinition seg = root.addOrReplaceChild("seg" + i,
					last
							? CubeListBuilder.create().texOffs(0, 28).addBox(-4.0F, -2.5F, -3.5F, 8, 4, 7)
							: CubeListBuilder.create().texOffs(0, 14).addBox(-5.0F, -3.0F, -3.5F, 10, 5, 7),
					PartPose.offset(0.0F, 20.0F, segZ[i]));
			if (!last) {
				seg.addOrReplaceChild("crest",
						CubeListBuilder.create().texOffs(36, 14).addBox(-2.0F, -5.0F, -2.5F, 4, 2, 5),
						PartPose.ZERO);
			}
			float lx = last ? 3.5F : 4.5F;
			seg.addOrReplaceChild("leg_l",
					CubeListBuilder.create().texOffs(36, 24).addBox(0.0F, -1.0F, -1.0F, 8, 2, 2),
					PartPose.offsetAndRotation(lx, 0.5F, 0.0F, 0.0F, 0.0F, 0.35F));
			seg.addOrReplaceChild("leg_r",
					CubeListBuilder.create().texOffs(36, 24).addBox(-8.0F, -1.0F, -1.0F, 8, 2, 2),
					PartPose.offsetAndRotation(-lx, 0.5F, 0.0F, 0.0F, 0.0F, -0.35F));
		}
	}

	private static void buildScorpion(PartDefinition root) {
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -2.5F, -6.0F, 8, 5, 6),
				PartPose.offset(0.0F, 18.0F, -5.0F));
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 13).addBox(-6.0F, -3.0F, -5.0F, 12, 6, 12),
				PartPose.offset(0.0F, 18.0F, 1.0F));

		PartDefinition armL = root.addOrReplaceChild("arm_l",
				CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -1.5F, -7.0F, 3, 3, 7),
				PartPose.offsetAndRotation(5.5F, 18.5F, -4.0F, 0.0F, -0.35F, 0.0F));
		armL.addOrReplaceChild("claw_l",
				CubeListBuilder.create().texOffs(0, 34).addBox(-2.0F, -1.5F, -12.0F, 4, 3, 6),
				PartPose.rotation(0.0F, 0.45F, 0.0F));

		PartDefinition armR = root.addOrReplaceChild("arm_r",
				CubeListBuilder.create().texOffs(32, 0).addBox(-1.5F, -1.5F, -7.0F, 3, 3, 7),
				PartPose.offsetAndRotation(-5.5F, 18.5F, -4.0F, 0.0F, 0.35F, 0.0F));
		armR.addOrReplaceChild("claw_r",
				CubeListBuilder.create().texOffs(0, 34).addBox(-2.0F, -1.5F, -12.0F, 4, 3, 6),
				PartPose.rotation(0.0F, -0.45F, 0.0F));

		PartDefinition tail1 = root.addOrReplaceChild("tail1",
				CubeListBuilder.create().texOffs(24, 34).addBox(-2.0F, -2.0F, 0.0F, 4, 4, 6),
				PartPose.offsetAndRotation(0.0F, 16.5F, 7.0F, 1.05F, 0.0F, 0.0F));
		PartDefinition tail2 = tail1.addOrReplaceChild("tail2",
				CubeListBuilder.create().texOffs(24, 45).addBox(-1.5F, -2.0F, 0.0F, 3, 4, 6),
				PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.95F, 0.0F, 0.0F));
		tail2.addOrReplaceChild("sting",
				CubeListBuilder.create().texOffs(44, 34).addBox(-1.0F, -1.5F, 0.0F, 2, 3, 5),
				PartPose.offsetAndRotation(0.0F, 0.0F, 5.5F, 0.75F, 0.0F, 0.0F));

		float[] lz = { -2.5F, 1.5F, 5.5F };
		for (int i = 0; i < 3; i++) {
			root.addOrReplaceChild("leg_l" + i,
					CubeListBuilder.create().texOffs(0, 46).addBox(0.0F, -1.0F, -1.0F, 9, 2, 2),
					PartPose.offsetAndRotation(5.5F, 19.0F, lz[i], 0.0F, (1 - i) * 0.25F, 0.45F));
			root.addOrReplaceChild("leg_r" + i,
					CubeListBuilder.create().texOffs(0, 46).addBox(-9.0F, -1.0F, -1.0F, 9, 2, 2),
					PartPose.offsetAndRotation(-5.5F, 19.0F, lz[i], 0.0F, (i - 1) * 0.25F, -0.45F));
		}
	}

	private static void buildSerpent(PartDefinition root) {
		PartDefinition neck = root.addOrReplaceChild("neck",
				CubeListBuilder.create().texOffs(36, 15).addBox(-3.5F, -10.0F, -3.0F, 7, 10, 6),
				PartPose.offsetAndRotation(0.0F, 19.0F, -4.0F, 0.28F, 0.0F, 0.0F));
		neck.addOrReplaceChild("hood",
				CubeListBuilder.create().texOffs(0, 15).addBox(-7.0F, -9.5F, -1.0F, 14, 9, 3),
				PartPose.ZERO);
		PartDefinition head = neck.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -8.0F, 8, 6, 8),
				PartPose.offsetAndRotation(0.0F, -10.0F, -1.0F, -0.22F, 0.0F, 0.0F));
		head.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(34, 0).addBox(-3.0F, 2.0F, -7.0F, 6, 2, 7),
				PartPose.rotation(0.18F, 0.0F, 0.0F));

		root.addOrReplaceChild("body1",
				CubeListBuilder.create().texOffs(0, 31).addBox(-4.5F, -3.5F, 0.0F, 9, 7, 10),
				PartPose.offset(0.0F, 20.5F, -4.0F));
		root.addOrReplaceChild("tail1",
				CubeListBuilder.create().texOffs(0, 48).addBox(-3.5F, -3.0F, 0.0F, 7, 6, 9),
				PartPose.offset(0.0F, 21.0F, 5.5F));
		root.addOrReplaceChild("tail2",
				CubeListBuilder.create().texOffs(36, 48).addBox(-2.5F, -2.5F, 0.0F, 5, 5, 9),
				PartPose.offset(0.0F, 21.5F, 14.0F));
	}

	private static void buildToad(PartDefinition root) {
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-8.0F, -5.0F, -7.0F, 16, 10, 14),
				PartPose.offsetAndRotation(0.0F, 16.0F, 1.0F, -0.18F, 0.0F, 0.0F));
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 25).addBox(-7.0F, -4.0F, -9.0F, 14, 7, 9),
				PartPose.offset(0.0F, 16.0F, -5.0F));
		head.addOrReplaceChild("eye_l",
				CubeListBuilder.create().texOffs(48, 25).addBox(3.0F, -6.5F, -6.0F, 3, 3, 3),
				PartPose.ZERO);
		head.addOrReplaceChild("eye_r",
				CubeListBuilder.create().texOffs(48, 25).addBox(-6.0F, -6.5F, -6.0F, 3, 3, 3),
				PartPose.ZERO);
		head.addOrReplaceChild("throat",
				CubeListBuilder.create().texOffs(0, 42).addBox(-5.0F, 2.0F, -7.0F, 10, 5, 7),
				PartPose.ZERO);

		root.addOrReplaceChild("leg_fl",
				CubeListBuilder.create().texOffs(36, 42).addBox(-2.0F, 0.0F, -2.0F, 4, 7, 4),
				PartPose.offset(6.5F, 17.0F, -5.0F));
		root.addOrReplaceChild("leg_fr",
				CubeListBuilder.create().texOffs(36, 42).addBox(-2.0F, 0.0F, -2.0F, 4, 7, 4),
				PartPose.offset(-6.5F, 17.0F, -5.0F));

		PartDefinition thighL = root.addOrReplaceChild("thigh_l",
				CubeListBuilder.create().texOffs(36, 54).addBox(-2.5F, -2.0F, -3.0F, 5, 4, 6),
				PartPose.offset(8.0F, 18.5F, 4.0F));
		thighL.addOrReplaceChild("leg_bl",
				CubeListBuilder.create().texOffs(48, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(0.5F, -0.5F, 1.0F));

		PartDefinition thighR = root.addOrReplaceChild("thigh_r",
				CubeListBuilder.create().texOffs(36, 54).addBox(-2.5F, -2.0F, -3.0F, 5, 4, 6),
				PartPose.offset(-8.0F, 18.5F, 4.0F));
		thighR.addOrReplaceChild("leg_br",
				CubeListBuilder.create().texOffs(48, 32).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(-0.5F, -0.5F, 1.0F));
	}

	private static void buildGecko(PartDefinition root) {
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.5F, -2.5F, -8.0F, 9, 5, 8),
				PartPose.offset(0.0F, 19.5F, -7.0F));
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 14).addBox(-5.0F, -2.5F, -7.0F, 10, 5, 14),
				PartPose.offset(0.0F, 20.0F, 0.0F));
		body.addOrReplaceChild("crest",
				CubeListBuilder.create().texOffs(36, 0).addBox(-1.5F, -4.5F, -5.0F, 3, 2, 10),
				PartPose.ZERO);
		root.addOrReplaceChild("tail1",
				CubeListBuilder.create().texOffs(0, 34).addBox(-3.0F, -2.0F, 0.0F, 6, 4, 10),
				PartPose.offset(0.0F, 20.5F, 6.5F));
		root.addOrReplaceChild("tail2",
				CubeListBuilder.create().texOffs(34, 34).addBox(-2.0F, -1.5F, 0.0F, 4, 3, 9),
				PartPose.offset(0.0F, 21.0F, 16.0F));

		String[] names = { "leg_fl", "leg_fr", "leg_bl", "leg_br" };
		float[][] pos = { { 4.5F, -4.5F }, { -4.5F, -4.5F }, { 4.5F, 4.5F }, { -4.5F, 4.5F } };
		for (int i = 0; i < 4; i++) {
			boolean left = (i % 2 == 0);
			PartDefinition leg = root.addOrReplaceChild(names[i],
					CubeListBuilder.create().texOffs(0, 49).addBox(left ? 0.0F : -7.0F, -1.5F, -1.5F, 7, 3, 3),
					PartPose.offsetAndRotation(pos[i][0], 20.5F, pos[i][1], 0.0F, 0.0F, left ? 0.35F : -0.35F));
			leg.addOrReplaceChild("foot",
					CubeListBuilder.create().texOffs(26, 49).addBox(left ? 5.0F : -9.0F, 0.5F, -2.0F, 4, 2, 4),
					PartPose.ZERO);
		}
	}

	private static void buildEel(PartDefinition root) {
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.0F, -7.0F, 6, 6, 7),
				PartPose.offset(0.0F, 18.0F, -5.0F));
		PartDefinition body1 = root.addOrReplaceChild("body1",
				CubeListBuilder.create().texOffs(0, 14).addBox(-3.0F, -3.0F, 0.0F, 6, 6, 10),
				PartPose.offset(0.0F, 18.0F, -5.0F));
		body1.addOrReplaceChild("fin_top",
				CubeListBuilder.create().texOffs(34, 0).addBox(-0.5F, -6.0F, -1.0F, 1, 3, 12),
				PartPose.ZERO);
		root.addOrReplaceChild("body2",
				CubeListBuilder.create().texOffs(0, 31).addBox(-2.5F, -2.5F, 0.0F, 5, 5, 10),
				PartPose.offset(0.0F, 18.0F, 4.5F));
		PartDefinition tail = root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 47).addBox(-2.0F, -2.0F, 0.0F, 4, 4, 10),
				PartPose.offset(0.0F, 18.0F, 14.0F));
		tail.addOrReplaceChild("tail_fin",
				CubeListBuilder.create().texOffs(34, 18).addBox(-0.5F, -3.5F, 9.0F, 1, 7, 7),
				PartPose.ZERO);
	}

	private static void buildFlyingFish(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.0F, -3.5F, -7.0F, 6, 7, 14),
				PartPose.offset(0.0F, 15.0F, 0.0F));
		body.addOrReplaceChild("dorsal",
				CubeListBuilder.create().texOffs(42, 18).addBox(-0.5F, -7.5F, -4.0F, 1, 4, 8),
				PartPose.ZERO);
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 22).addBox(-2.5F, -2.5F, -5.0F, 5, 5, 5),
				PartPose.offset(0.0F, 15.0F, -7.0F));
		root.addOrReplaceChild("wing_l",
				CubeListBuilder.create().texOffs(0, 34).addBox(0.0F, -0.5F, -4.0F, 14, 1, 8),
				PartPose.offset(3.0F, 14.0F, -2.0F));
		root.addOrReplaceChild("wing_r",
				CubeListBuilder.create().texOffs(0, 34).addBox(-14.0F, -0.5F, -4.0F, 14, 1, 8),
				PartPose.offset(-3.0F, 14.0F, -2.0F));
		root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(42, 0).addBox(-1.0F, -4.0F, 0.0F, 2, 8, 8),
				PartPose.offset(0.0F, 15.0F, 7.0F));
	}

	private static void buildCatfish(PartDefinition root) {
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -3.5F, -8.0F, 12, 7, 8),
				PartPose.offset(0.0F, 18.0F, -4.0F));
		head.addOrReplaceChild("barbel_l1",
				CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -0.5F, -8.0F, 1, 1, 8),
				PartPose.offsetAndRotation(5.0F, 1.0F, -6.5F, 0.15F, -0.75F, 0.0F));
		head.addOrReplaceChild("barbel_l2",
				CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -0.5F, -8.0F, 1, 1, 8),
				PartPose.offsetAndRotation(4.5F, 2.5F, -6.0F, 0.25F, -1.10F, 0.0F));
		head.addOrReplaceChild("barbel_r1",
				CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -0.5F, -8.0F, 1, 1, 8),
				PartPose.offsetAndRotation(-5.0F, 1.0F, -6.5F, 0.15F, 0.75F, 0.0F));
		head.addOrReplaceChild("barbel_r2",
				CubeListBuilder.create().texOffs(44, 0).addBox(-0.5F, -0.5F, -8.0F, 1, 1, 8),
				PartPose.offsetAndRotation(-4.5F, 2.5F, -6.0F, 0.25F, 1.10F, 0.0F));

		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, -4.0F, -3.0F, 10, 8, 12),
				PartPose.offset(0.0F, 18.0F, 4.0F));
		root.addOrReplaceChild("fin_l",
				CubeListBuilder.create().texOffs(0, 53).addBox(0.0F, -0.5F, -2.5F, 6, 1, 5),
				PartPose.offsetAndRotation(5.0F, 19.0F, 0.0F, 0.0F, -0.3F, 0.35F));
		root.addOrReplaceChild("fin_r",
				CubeListBuilder.create().texOffs(0, 53).addBox(-6.0F, -0.5F, -2.5F, 6, 1, 5),
				PartPose.offsetAndRotation(-5.0F, 19.0F, 0.0F, 0.0F, 0.3F, -0.35F));
		PartDefinition tail = root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 37).addBox(-3.0F, -3.0F, 0.0F, 6, 6, 9),
				PartPose.offset(0.0F, 18.0F, 12.0F));
		tail.addOrReplaceChild("tail_fin",
				CubeListBuilder.create().texOffs(32, 37).addBox(-0.5F, -5.0F, 8.0F, 1, 10, 7),
				PartPose.ZERO);
	}

	private static void buildOctopus(PartDefinition root) {
		PartDefinition mantle = root.addOrReplaceChild("mantle",
				CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -11.0F, -6.0F, 12, 12, 12),
				PartPose.offset(0.0F, 13.0F, 0.0F));
		mantle.addOrReplaceChild("crown",
				CubeListBuilder.create().texOffs(0, 25).addBox(-7.0F, -3.0F, -7.0F, 14, 4, 14),
				PartPose.ZERO);
		for (int i = 0; i < 8; i++) {
			float ang = (float) (i * Math.PI * 2.0 / 8.0);
			float tx = Mth.cos(ang) * 4.5F;
			float tz = Mth.sin(ang) * 4.5F;
			PartDefinition tent = root.addOrReplaceChild("tent" + i,
					CubeListBuilder.create().texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3, 13, 3),
					PartPose.offsetAndRotation(tx, 13.0F, tz, 0.45F, -ang + Mth.HALF_PI, 0.0F));
			tent.addOrReplaceChild("frond",
					CubeListBuilder.create().texOffs(16, 44).addBox(-1.0F, 2.0F, -2.5F, 2, 9, 1),
					PartPose.ZERO);
		}
	}

	private static void buildSeaGiant(PartDefinition root) {
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8),
				PartPose.offset(0.0F, -2.0F, -1.0F));
		root.addOrReplaceChild("torso",
				CubeListBuilder.create().texOffs(0, 17).addBox(-6.0F, 0.0F, -4.0F, 12, 14, 8),
				PartPose.offset(0.0F, -2.0F, 0.0F));
		root.addOrReplaceChild("arm_l",
				CubeListBuilder.create().texOffs(42, 0).addBox(-2.5F, -2.0F, -2.5F, 5, 14, 5),
				PartPose.offset(8.5F, 0.0F, 0.0F));
		PartDefinition armR = root.addOrReplaceChild("arm_r",
				CubeListBuilder.create().texOffs(42, 0).addBox(-2.5F, -2.0F, -2.5F, 5, 14, 5),
				PartPose.offset(-8.5F, 0.0F, 0.0F));
		armR.addOrReplaceChild("club_handle",
				CubeListBuilder.create().texOffs(0, 41).addBox(-1.5F, 9.0F, -8.0F, 3, 3, 9),
				PartPose.ZERO);
		armR.addOrReplaceChild("club_head",
				CubeListBuilder.create().texOffs(26, 41).addBox(-3.0F, 7.5F, -16.0F, 6, 6, 8),
				PartPose.ZERO);
		root.addOrReplaceChild("leg_l",
				CubeListBuilder.create().texOffs(42, 20).addBox(-2.5F, 0.0F, -2.5F, 5, 12, 5),
				PartPose.offset(3.5F, 12.0F, 0.0F));
		root.addOrReplaceChild("leg_r",
				CubeListBuilder.create().texOffs(42, 20).addBox(-2.5F, 0.0F, -2.5F, 5, 12, 5),
				PartPose.offset(-3.5F, 12.0F, 0.0F));
	}

	private static void buildTurtle(PartDefinition root) {
		PartDefinition shell = root.addOrReplaceChild("shell",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -5.0F, -8.0F, 14, 7, 16),
				PartPose.offset(0.0F, 18.0F, 0.0F));
		shell.addOrReplaceChild("plastron",
				CubeListBuilder.create().texOffs(0, 24).addBox(-6.0F, 2.0F, -7.0F, 12, 3, 14),
				PartPose.ZERO);
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 42).addBox(-3.5F, -3.0F, -7.0F, 7, 6, 7),
				PartPose.offset(0.0F, 18.5F, -8.0F));
		root.addOrReplaceChild("flip_fl",
				CubeListBuilder.create().texOffs(30, 42).addBox(0.0F, -1.0F, -3.0F, 10, 2, 6),
				PartPose.offsetAndRotation(7.0F, 20.0F, -4.0F, 0.0F, -0.25F, 0.2F));
		root.addOrReplaceChild("flip_fr",
				CubeListBuilder.create().texOffs(30, 42).addBox(-10.0F, -1.0F, -3.0F, 10, 2, 6),
				PartPose.offsetAndRotation(-7.0F, 20.0F, -4.0F, 0.0F, 0.25F, -0.2F));
		root.addOrReplaceChild("flip_bl",
				CubeListBuilder.create().texOffs(30, 52).addBox(0.0F, -1.0F, -2.5F, 7, 2, 5),
				PartPose.offsetAndRotation(6.5F, 20.0F, 5.0F, 0.0F, -0.45F, 0.2F));
		root.addOrReplaceChild("flip_br",
				CubeListBuilder.create().texOffs(30, 52).addBox(-7.0F, -1.0F, -2.5F, 7, 2, 5),
				PartPose.offsetAndRotation(-6.5F, 20.0F, 5.0F, 0.0F, 0.45F, -0.2F));
		root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 56).addBox(-1.5F, -1.0F, 0.0F, 3, 2, 5),
				PartPose.offset(0.0F, 20.0F, 8.0F));
	}

	private static void buildHorse(PartDefinition root) {
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -4.0F, -9.0F, 10, 8, 18),
				PartPose.offset(0.0F, 11.0F, 0.0F));
		PartDefinition neck = root.addOrReplaceChild("neck",
				CubeListBuilder.create().texOffs(0, 27).addBox(-2.5F, -9.0F, -3.0F, 5, 10, 6),
				PartPose.offsetAndRotation(0.0F, 10.0F, -7.0F, 0.45F, 0.0F, 0.0F));
		neck.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(24, 27).addBox(-3.0F, -12.0F, -8.0F, 6, 5, 9),
				PartPose.ZERO);
		neck.addOrReplaceChild("ear_l",
				CubeListBuilder.create().texOffs(56, 27).addBox(1.5F, -15.0F, -1.0F, 1, 3, 2),
				PartPose.ZERO);
		neck.addOrReplaceChild("ear_r",
				CubeListBuilder.create().texOffs(56, 27).addBox(-2.5F, -15.0F, -1.0F, 1, 3, 2),
				PartPose.ZERO);

		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 45).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(3.5F, 12.0F, -7.0F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 45).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(-3.5F, 12.0F, -7.0F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 45).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(3.5F, 12.0F, 7.0F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 45).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(-3.5F, 12.0F, 7.0F));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 45).addBox(-1.0F, 0.0F, 0.0F, 2, 9, 2),
				PartPose.offsetAndRotation(0.0F, 9.0F, 9.0F, 0.35F, 0.0F, 0.0F));
	}

	private static void buildEagle(PartDefinition root) {
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -6.0F, 8, 6, 12),
				PartPose.offset(0.0F, 14.0F, 0.0F));
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(42, 0).addBox(-2.5F, -2.5F, -5.0F, 5, 5, 5),
				PartPose.offset(0.0F, 12.0F, -6.0F));
		head.addOrReplaceChild("beak",
				CubeListBuilder.create().texOffs(42, 11).addBox(-1.0F, -0.5F, -8.0F, 2, 3, 3),
				PartPose.ZERO);

		PartDefinition wingL = root.addOrReplaceChild("wing_l",
				CubeListBuilder.create().texOffs(0, 20).addBox(0.0F, -1.0F, -4.5F, 14, 2, 9),
				PartPose.offset(4.0F, 12.0F, -1.0F));
		wingL.addOrReplaceChild("wing_tip_l",
				CubeListBuilder.create().texOffs(0, 32).addBox(0.0F, -1.0F, -3.5F, 10, 2, 7),
				PartPose.offset(14.0F, 0.0F, 0.0F));

		PartDefinition wingR = root.addOrReplaceChild("wing_r",
				CubeListBuilder.create().texOffs(0, 20).addBox(-14.0F, -1.0F, -4.5F, 14, 2, 9),
				PartPose.offset(-4.0F, 12.0F, -1.0F));
		wingR.addOrReplaceChild("wing_tip_r",
				CubeListBuilder.create().texOffs(0, 32).addBox(-10.0F, -1.0F, -3.5F, 10, 2, 7),
				PartPose.offset(-14.0F, 0.0F, 0.0F));

		root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 43).addBox(-4.0F, -1.0F, 0.0F, 8, 2, 9),
				PartPose.offset(0.0F, 14.0F, 6.0F));
		root.addOrReplaceChild("talon_l",
				CubeListBuilder.create().texOffs(38, 43).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(2.5F, 17.0F, 1.0F));
		root.addOrReplaceChild("talon_r",
				CubeListBuilder.create().texOffs(38, 43).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(-2.5F, 17.0F, 1.0F));
	}

	private static void buildLion(PartDefinition root) {
		PartDefinition mane = root.addOrReplaceChild("mane",
				CubeListBuilder.create().texOffs(0, 0).addBox(-6.0F, -5.5F, -3.5F, 12, 11, 7),
				PartPose.offset(0.0F, 11.0F, -5.0F));
		PartDefinition head = mane.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(40, 0).addBox(-3.5F, -3.5F, -7.0F, 7, 7, 5),
				PartPose.ZERO);
		head.addOrReplaceChild("snout",
				CubeListBuilder.create().texOffs(40, 13).addBox(-2.5F, -0.5F, -10.0F, 5, 4, 3),
				PartPose.ZERO);
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 20).addBox(-4.5F, -4.0F, -6.0F, 9, 8, 14),
				PartPose.offset(0.0F, 13.0F, 2.0F));
		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3, 11, 3),
				PartPose.offset(3.5F, 13.0F, -4.0F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3, 11, 3),
				PartPose.offset(-3.5F, 13.0F, -4.0F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3, 11, 3),
				PartPose.offset(3.5F, 13.0F, 7.0F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 44).addBox(-1.5F, 0.0F, -1.5F, 3, 11, 3),
				PartPose.offset(-3.5F, 13.0F, 7.0F));
		root.addOrReplaceChild("tail", CubeListBuilder.create().texOffs(16, 44).addBox(-1.0F, -1.0F, 0.0F, 2, 2, 12),
				PartPose.offsetAndRotation(0.0F, 11.0F, 9.0F, -0.4F, 0.0F, 0.0F));
	}

	private static void buildBehemoth(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -6.0F, -8.0F, 14, 12, 16),
				PartPose.offset(0.0F, 10.0F, 1.0F));
		body.addOrReplaceChild("spine",
				CubeListBuilder.create().texOffs(24, 48).addBox(-2.0F, -9.0F, -6.0F, 4, 3, 12),
				PartPose.ZERO);
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 29).addBox(-5.5F, -5.0F, -8.0F, 11, 10, 8),
				PartPose.offset(0.0F, 11.0F, -7.0F));
		head.addOrReplaceChild("horn_l",
				CubeListBuilder.create().texOffs(40, 29).addBox(4.0F, 0.0F, -14.0F, 2, 2, 10),
				PartPose.rotation(-0.25F, -0.15F, 0.0F));
		head.addOrReplaceChild("horn_r",
				CubeListBuilder.create().texOffs(40, 29).addBox(-6.0F, 0.0F, -14.0F, 2, 2, 10),
				PartPose.rotation(-0.25F, 0.15F, 0.0F));
		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5F, 0.0F, -2.5F, 5, 10, 5),
				PartPose.offset(5.5F, 14.0F, -5.0F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5F, 0.0F, -2.5F, 5, 10, 5),
				PartPose.offset(-5.5F, 14.0F, -5.0F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5F, 0.0F, -2.5F, 5, 10, 5),
				PartPose.offset(5.5F, 14.0F, 6.0F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 48).addBox(-2.5F, 0.0F, -2.5F, 5, 10, 5),
				PartPose.offset(-5.5F, 14.0F, 6.0F));
	}

	private static void buildTendril(PartDefinition root) {
		root.addOrReplaceChild("base",
				CubeListBuilder.create().texOffs(0, 0).addBox(-5.0F, -4.0F, -5.0F, 10, 4, 10),
				PartPose.offset(0.0F, 24.0F, 0.0F));
		PartDefinition stem1 = root.addOrReplaceChild("stem1",
				CubeListBuilder.create().texOffs(0, 15).addBox(-2.5F, -8.0F, -2.5F, 5, 8, 5),
				PartPose.offset(0.0F, 20.0F, 0.0F));
		PartDefinition stem2 = stem1.addOrReplaceChild("stem2",
				CubeListBuilder.create().texOffs(22, 15).addBox(-2.0F, -8.0F, -2.0F, 4, 8, 4),
				PartPose.offset(0.0F, -8.0F, 0.0F));
		stem2.addOrReplaceChild("bud",
				CubeListBuilder.create().texOffs(0, 30).addBox(-3.5F, -6.0F, -3.5F, 7, 6, 7),
				PartPose.offset(0.0F, -8.0F, 0.0F));
		stem2.addOrReplaceChild("whip_l",
				CubeListBuilder.create().texOffs(30, 30).addBox(0.0F, -1.0F, -1.0F, 2, 10, 2),
				PartPose.offsetAndRotation(2.5F, -5.0F, 0.0F, 0.0F, 0.0F, -0.75F));
		stem2.addOrReplaceChild("whip_r",
				CubeListBuilder.create().texOffs(30, 30).addBox(-2.0F, -1.0F, -1.0F, 2, 10, 2),
				PartPose.offsetAndRotation(-2.5F, -5.0F, 0.0F, 0.0F, 0.0F, 0.75F));
	}

	private static void buildPumpkin(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -7.0F, -7.0F, 14, 13, 14),
				PartPose.offset(0.0F, 15.0F, 0.0F));
		body.addOrReplaceChild("stem",
				CubeListBuilder.create().texOffs(0, 28).addBox(-2.0F, -12.0F, -2.0F, 4, 5, 4),
				PartPose.rotation(0.18F, 0.0F, 0.12F));
		body.addOrReplaceChild("brow",
				CubeListBuilder.create().texOffs(18, 28).addBox(-5.0F, -5.0F, -8.0F, 10, 3, 2),
				PartPose.ZERO);
		body.addOrReplaceChild("vine_l",
				CubeListBuilder.create().texOffs(16, 40).addBox(0.0F, 0.0F, -1.0F, 2, 8, 2),
				PartPose.offsetAndRotation(7.0F, -2.0F, 0.0F, 0.0F, 0.0F, -0.45F));
		body.addOrReplaceChild("vine_r",
				CubeListBuilder.create().texOffs(16, 40).addBox(-2.0F, 0.0F, -1.0F, 2, 8, 2),
				PartPose.offsetAndRotation(-7.0F, -2.0F, 0.0F, 0.0F, 0.0F, 0.45F));
		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, 0.0F, -1.5F, 3, 6, 3),
				PartPose.offset(5.0F, 18.0F, -5.0F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, 0.0F, -1.5F, 3, 6, 3),
				PartPose.offset(-5.0F, 18.0F, -5.0F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, 0.0F, -1.5F, 3, 6, 3),
				PartPose.offset(5.0F, 18.0F, 5.0F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 40).addBox(-1.5F, 0.0F, -1.5F, 3, 6, 3),
				PartPose.offset(-5.0F, 18.0F, 5.0F));
	}

	private static void buildWillow(PartDefinition root) {
		root.addOrReplaceChild("roots",
				CubeListBuilder.create().texOffs(0, 47).addBox(-6.0F, -4.0F, -6.0F, 12, 4, 12),
				PartPose.offset(0.0F, 24.0F, 0.0F));
		PartDefinition trunk = root.addOrReplaceChild("trunk",
				CubeListBuilder.create().texOffs(0, 21).addBox(-4.5F, -16.0F, -4.5F, 9, 16, 9),
				PartPose.offset(0.0F, 20.0F, 0.0F));
		PartDefinition canopy = trunk.addOrReplaceChild("canopy",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -5.0F, -7.0F, 14, 6, 14),
				PartPose.offset(0.0F, -16.0F, 0.0F));
		for (int i = 0; i < 8; i++) {
			float ang = (float) (i * Math.PI * 2.0 / 8.0);
			float bx = Mth.cos(ang) * 6.5F;
			float bz = Mth.sin(ang) * 6.5F;
			canopy.addOrReplaceChild("branch" + i,
					CubeListBuilder.create().texOffs(40, 21).addBox(-1.0F, 0.0F, -1.0F, 2, 16, 2),
					PartPose.offsetAndRotation(bx, 1.0F, bz, 0.15F * Mth.sin(ang), 0.0F, -0.15F * Mth.cos(ang)));
		}
	}

	private static void buildWeasel(PartDefinition root) {
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-2.5F, -2.0F, -5.0F, 5, 4, 5),
				PartPose.offset(0.0F, 18.0F, -6.0F));
		head.addOrReplaceChild("snout",
				CubeListBuilder.create().texOffs(22, 0).addBox(-1.5F, -1.0F, -7.0F, 3, 3, 2),
				PartPose.ZERO);
		head.addOrReplaceChild("ear_l",
				CubeListBuilder.create().texOffs(34, 0).addBox(1.0F, -4.0F, -2.0F, 2, 2, 1),
				PartPose.ZERO);
		head.addOrReplaceChild("ear_r",
				CubeListBuilder.create().texOffs(34, 0).addBox(-3.0F, -4.0F, -2.0F, 2, 2, 1),
				PartPose.ZERO);
		root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 11).addBox(-3.0F, -2.5F, -6.0F, 6, 5, 13),
				PartPose.offset(0.0F, 19.0F, 0.0F));
		root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 31).addBox(-2.0F, -2.0F, 0.0F, 4, 4, 11),
				PartPose.offsetAndRotation(0.0F, 18.5F, 6.5F, 0.2F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 48).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(2.5F, 19.0F, -4.5F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 48).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(-2.5F, 19.0F, -4.5F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 48).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(2.5F, 19.0F, 5.0F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 48).addBox(-1.0F, 0.0F, -1.0F, 2, 5, 2),
				PartPose.offset(-2.5F, 19.0F, 5.0F));
	}

	private static void buildStitchedSkin(PartDefinition root) {
		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8, 8, 8),
				PartPose.offset(0.0F, -2.0F, -2.0F));
		head.addOrReplaceChild("shroud",
				CubeListBuilder.create().texOffs(34, 0).addBox(-5.0F, -6.0F, -1.0F, 10, 10, 4),
				PartPose.ZERO);
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 17).addBox(-5.0F, 0.0F, -3.5F, 10, 14, 7),
				PartPose.offsetAndRotation(0.0F, -2.0F, 0.0F, 0.14F, 0.0F, 0.0F));
		body.addOrReplaceChild("tail_pelt",
				CubeListBuilder.create().texOffs(0, 40).addBox(-4.0F, 2.0F, 3.0F, 8, 12, 2),
				PartPose.rotation(0.25F, 0.0F, 0.0F));
		root.addOrReplaceChild("arm_l",
				CubeListBuilder.create().texOffs(36, 17).addBox(-1.5F, -1.0F, -1.5F, 3, 17, 3),
				PartPose.offset(6.5F, 0.0F, 0.0F));
		root.addOrReplaceChild("arm_r",
				CubeListBuilder.create().texOffs(36, 17).addBox(-1.5F, -1.0F, -1.5F, 3, 17, 3),
				PartPose.offset(-6.5F, 0.0F, 0.0F));
		root.addOrReplaceChild("leg_l",
				CubeListBuilder.create().texOffs(50, 17).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(3.0F, 12.0F, 0.0F));
		root.addOrReplaceChild("leg_r",
				CubeListBuilder.create().texOffs(50, 17).addBox(-1.5F, 0.0F, -1.5F, 3, 12, 3),
				PartPose.offset(-3.0F, 12.0F, 0.0F));
	}

	private static void buildLizard(PartDefinition root) {
		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -2.5F, -7.0F, 7, 5, 7),
				PartPose.offset(0.0F, 17.5F, -7.0F));
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 13).addBox(-5.0F, -3.5F, -7.0F, 10, 7, 14),
				PartPose.offset(0.0F, 18.0F, 0.0F));
		body.addOrReplaceChild("spines",
				CubeListBuilder.create().texOffs(30, 0).addBox(-1.0F, -6.5F, -4.5F, 2, 3, 9),
				PartPose.ZERO);
		root.addOrReplaceChild("tail1",
				CubeListBuilder.create().texOffs(0, 36).addBox(-3.0F, -2.5F, 0.0F, 6, 5, 10),
				PartPose.offset(0.0F, 18.5F, 6.5F));
		root.addOrReplaceChild("tail2",
				CubeListBuilder.create().texOffs(34, 36).addBox(-2.0F, -1.5F, 0.0F, 4, 3, 9),
				PartPose.offset(0.0F, 19.0F, 16.0F));
		root.addOrReplaceChild("leg_fl", CubeListBuilder.create().texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(5.5F, 18.0F, -4.5F));
		root.addOrReplaceChild("leg_fr", CubeListBuilder.create().texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(-5.5F, 18.0F, -4.5F));
		root.addOrReplaceChild("leg_bl", CubeListBuilder.create().texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(5.5F, 18.0F, 4.5F));
		root.addOrReplaceChild("leg_br", CubeListBuilder.create().texOffs(0, 52).addBox(-2.0F, 0.0F, -2.0F, 4, 6, 4),
				PartPose.offset(-5.5F, 18.0F, 4.5F));
	}

	/** 通用灰界灾厄骨骼模型：根据 21 种 ModelKind 精准驱动各自部位动画。 */
	public static final class CalamityModel extends HierarchicalModel<GrayCalamityEntity> {
		private final ModelPart root;
		private final CalamitySpec.ModelKind kind;

		public CalamityModel(ModelPart root, CalamitySpec.ModelKind kind) {
			this.root = root;
			this.kind = kind;
		}

		@Override
		public ModelPart root() {
			return this.root;
		}

		private ModelPart child(String name) {
			return this.root.hasChild(name) ? this.root.getChild(name) : null;
		}

		@Override
		public void setupAnim(GrayCalamityEntity entity, float limbSwing, float limbSwingAmount,
				float ageInTicks, float netHeadYaw, float headPitch) {
			float yaw = netHeadYaw * Mth.DEG_TO_RAD;
			float pitch = headPitch * Mth.DEG_TO_RAD;

			ModelPart head = child("head");
			if (head != null) {
				head.yRot = yaw * 0.75F;
				head.xRot = pitch * 0.65F;
			}

			switch (this.kind) {
				case CENTIPEDE -> {
					for (int i = 0; i < 4; i++) {
						ModelPart seg = child("seg" + i);
						if (seg != null) {
							float wave = Mth.sin(ageInTicks * 0.25F + limbSwing * 0.6F - i * 0.9F);
							seg.yRot = wave * 0.24F;
							ModelPart ll = seg.getChild("leg_l");
							ModelPart lr = seg.getChild("leg_r");
							float legSwing = Mth.cos(limbSwing * 1.1F + i * 1.3F) * 0.5F * limbSwingAmount;
							ll.yRot = legSwing;
							lr.yRot = -legSwing;
						}
					}
				}
				case SCORPION -> {
					ModelPart tail1 = child("tail1");
					if (tail1 != null) {
						tail1.xRot = 1.05F + Mth.sin(ageInTicks * 0.14F) * 0.12F;
					}
					ModelPart armL = child("arm_l");
					ModelPart armR = child("arm_r");
					if (armL != null && armR != null) {
						float sway = Mth.sin(ageInTicks * 0.12F) * 0.15F;
						armL.yRot = -0.35F + sway;
						armR.yRot = 0.35F - sway;
					}
					for (int i = 0; i < 3; i++) {
						ModelPart ll = child("leg_l" + i);
						ModelPart lr = child("leg_r" + i);
						float s = Mth.cos(limbSwing * 0.9F + i * 1.4F) * 0.45F * limbSwingAmount;
						if (ll != null) {
							ll.yRot = (1 - i) * 0.25F + s;
						}
						if (lr != null) {
							lr.yRot = (i - 1) * 0.25F - s;
						}
					}
				}
				case SERPENT -> {
					ModelPart neck = child("neck");
					if (neck != null) {
						neck.yRot = yaw * 0.55F + Mth.sin(ageInTicks * 0.12F) * 0.12F;
						ModelPart innerHead = neck.getChild("head");
						innerHead.yRot = yaw * 0.35F;
						innerHead.xRot = -0.22F + pitch * 0.5F;
					}
					animateTailChain(ageInTicks, limbSwing, 0.26F, "body1", "tail1", "tail2");
				}
				case TOAD -> {
					if (head != null && head.hasChild("throat")) {
						float pulse = 1.0F + Mth.sin(ageInTicks * 0.22F) * 0.14F;
						head.getChild("throat").yScale = pulse;
						head.getChild("throat").xScale = pulse;
					}
					float hop = Mth.cos(limbSwing * 0.7F) * 0.65F * limbSwingAmount;
					setXRot("leg_fl", hop);
					setXRot("leg_fr", hop);
					setXRot("thigh_l", -hop * 0.9F);
					setXRot("thigh_r", -hop * 0.9F);
				}
				case GECKO, LIZARD -> {
					animateQuadrupedLegs(limbSwing, limbSwingAmount, 0.7F);
					animateTailChain(ageInTicks, limbSwing, 0.22F, "tail1", "tail2");
				}
				case EEL -> animateTailChain(ageInTicks, limbSwing, 0.32F, "body1", "body2", "tail");
				case FLYING_FISH -> {
					float flap = Mth.sin(ageInTicks * 0.45F) * 0.55F;
					setZRot("wing_l", flap);
					setZRot("wing_r", -flap);
					setYRot("tail", Mth.sin(ageInTicks * 0.35F) * 0.35F);
				}
				case CATFISH -> {
					setYRot("tail", Mth.sin(ageInTicks * 0.25F + limbSwing * 0.5F) * 0.32F);
					float fin = Mth.sin(ageInTicks * 0.2F) * 0.22F;
					setZRot("fin_l", 0.35F + fin);
					setZRot("fin_r", -0.35F - fin);
				}
				case OCTOPUS -> {
					for (int i = 0; i < 8; i++) {
						ModelPart t = child("tent" + i);
						if (t != null) {
							t.xRot = 0.45F + Mth.sin(ageInTicks * 0.18F + i * 0.85F) * 0.35F;
						}
					}
				}
				case SEA_GIANT, STITCHED_SKIN -> {
					float swing = Mth.cos(limbSwing * 0.66F) * 0.75F * limbSwingAmount;
					setXRot("leg_l", swing);
					setXRot("leg_r", -swing);
					float attackArc = Mth.sin(this.attackTime * Mth.PI) * 1.4F;
					setXRot("arm_l", -swing * 0.8F + Mth.sin(ageInTicks * 0.08F) * 0.08F);
					setXRot("arm_r", swing * 0.8F - attackArc - (this.kind == CalamitySpec.ModelKind.SEA_GIANT ? 0.35F : 0.0F));
				}
				case TURTLE -> {
					float paddle = Mth.sin(ageInTicks * 0.16F + limbSwing * 0.45F) * 0.42F;
					setYRot("flip_fl", -0.25F + paddle);
					setYRot("flip_fr", 0.25F - paddle);
					setYRot("flip_bl", -0.45F - paddle * 0.6F);
					setYRot("flip_br", 0.45F + paddle * 0.6F);
				}
				case HORSE -> {
					ModelPart neck = child("neck");
					if (neck != null) {
						neck.yRot = yaw * 0.7F;
						neck.xRot = 0.45F + pitch * 0.4F + Mth.sin(limbSwing * 0.5F) * 0.15F * limbSwingAmount;
					}
					animateQuadrupedLegs(limbSwing, limbSwingAmount, 0.9F);
					setXRot("tail", 0.35F + Mth.sin(ageInTicks * 0.15F) * 0.18F);
				}
				case EAGLE -> {
					float beat = Mth.sin(ageInTicks * 0.38F) * 0.68F;
					ModelPart wl = child("wing_l");
					ModelPart wr = child("wing_r");
					if (wl != null) {
						wl.zRot = beat;
						wl.getChild("wing_tip_l").zRot = beat * 0.45F;
					}
					if (wr != null) {
						wr.zRot = -beat;
						wr.getChild("wing_tip_r").zRot = -beat * 0.45F;
					}
					setXRot("tail", Mth.sin(ageInTicks * 0.16F) * 0.12F);
				}
				case LION -> {
					ModelPart mane = child("mane");
					if (mane != null) {
						mane.yRot = yaw * 0.7F;
						mane.xRot = pitch * 0.5F;
					}
					animateQuadrupedLegs(limbSwing, limbSwingAmount, 0.85F);
					setYRot("tail", Mth.sin(ageInTicks * 0.18F) * 0.28F);
				}
				case BEHEMOTH, PUMPKIN, WEASEL -> {
					animateQuadrupedLegs(limbSwing, limbSwingAmount, this.kind == CalamitySpec.ModelKind.WEASEL ? 1.1F : 0.65F);
					setYRot("tail", Mth.sin(ageInTicks * 0.2F) * 0.25F);
				}
				case TENDRIL -> {
					ModelPart stem1 = child("stem1");
					if (stem1 != null) {
						float sway = Mth.sin(ageInTicks * 0.14F) * 0.16F;
						stem1.zRot = sway;
						ModelPart stem2 = stem1.getChild("stem2");
						stem2.zRot = -sway * 1.4F;
						stem2.xRot = Mth.cos(ageInTicks * 0.12F) * 0.15F;
					}
				}
				case WILLOW -> {
					ModelPart trunk = child("trunk");
					if (trunk != null) {
						trunk.zRot = Mth.sin(ageInTicks * 0.06F) * 0.04F;
						ModelPart canopy = trunk.getChild("canopy");
						for (int i = 0; i < 8; i++) {
							ModelPart b = canopy.getChild("branch" + i);
							b.xRot = Mth.sin(ageInTicks * 0.12F + i * 0.8F) * 0.22F;
							b.zRot = Mth.cos(ageInTicks * 0.11F + i * 0.8F) * 0.18F;
						}
					}
				}
			}
		}

		private void animateQuadrupedLegs(float limbSwing, float limbSwingAmount, float amp) {
			float s = Mth.cos(limbSwing * 0.66F) * amp * limbSwingAmount;
			setXRot("leg_fl", s);
			setXRot("leg_br", s);
			setXRot("leg_fr", -s);
			setXRot("leg_bl", -s);
		}

		private void animateTailChain(float ageInTicks, float limbSwing, float amp, String... parts) {
			for (int i = 0; i < parts.length; i++) {
				setYRot(parts[i], Mth.sin(ageInTicks * 0.22F + limbSwing * 0.5F - i * 0.9F) * amp);
			}
		}

		private void setXRot(String name, float val) {
			ModelPart p = child(name);
			if (p != null) {
				p.xRot = val;
			}
		}

		private void setYRot(String name, float val) {
			ModelPart p = child(name);
			if (p != null) {
				p.yRot = val;
			}
		}

		private void setZRot(String name, float val) {
			ModelPart p = child(name);
			if (p != null) {
				p.zRot = val;
			}
		}
	}
}
