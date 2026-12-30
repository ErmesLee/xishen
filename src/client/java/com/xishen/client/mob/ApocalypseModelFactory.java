package com.xishen.client.mob;

import com.xishen.entity.ApocalypseBossEntity;
import com.xishen.entity.ApocalypseSpec;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/**
 * 六大灭世灾厄独立 3D 像素骨骼模型工厂（严格还原第 1396 章《灭世会议》六尊原著形态）：
 * <ul>
 *   <li>CHAO 嘲灾：大红戏袍人形黑影 + 擎大红纸伞 + 环绕红纸</li>
 *   <li>JI 忌灾：深海鲸形巨影 + 额前诡异溟灯 + 咒文背脊与触手</li>
 *   <li>XI 息灾：苍白骸骨尘埃巨龙 + 展翼骨翅 + 风洞眼眶</li>
 *   <li>ZHUO 浊灾：盘踞根茎 + 獠牙血肉向日葵佛头 + 旋转金环</li>
 *   <li>WANG 妄灾：展开的百瞳诡异血皮披翼 + 畸形兽肢</li>
 *   <li>SI 思灾：三层反向旋转风暴气旋 + 中央双瞳核心 + 环绕古堡黑石断块</li>
 * </ul>
 */
public final class ApocalypseModelFactory {
	private ApocalypseModelFactory() {
	}

	public static LayerDefinition createLayer(ApocalypseSpec spec) {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();
		switch (spec) {
			case CHAO -> buildChao(root);
			case JI -> buildJi(root);
			case XI -> buildXi(root);
			case ZHUO -> buildZhuo(root);
			case WANG -> buildWang(root);
			case SI -> buildSi(root);
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	// 1. 嘲灾：漆黑无相人影 + 猩红戏袍 + 大红纸伞 + 四张环绕红纸
	private static void buildChao(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-5.0F, -14.0F, -3.0F, 10.0F, 14.0F, 6.0F)
						.texOffs(0, 28).addBox(-6.0F, 0.0F, -4.0F, 12.0F, 14.0F, 8.0F),
				PartPose.offset(0.0F, 10.0F, 0.0F));
		body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(32, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F)
						.texOffs(0, 50).addBox(-3.0F, -5.5F, -4.2F, 6.0F, 2.0F, 1.0F),
				PartPose.offset(0.0F, -14.0F, 0.0F));
		body.addOrReplaceChild("arm_l",
				CubeListBuilder.create().texOffs(32, 28).addBox(0.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F),
				PartPose.offset(5.0F, -12.0F, 0.0F));
		PartDefinition armR = body.addOrReplaceChild("arm_r",
				CubeListBuilder.create().texOffs(32, 28).addBox(-4.0F, -2.0F, -2.0F, 4.0F, 14.0F, 4.0F),
				PartPose.offsetAndRotation(-5.0F, -12.0F, 0.0F, -0.75F, 0.0F, 0.15F));
		// 大红纸伞（高擎于肩头之上）
		PartDefinition umbrella = armR.addOrReplaceChild("umbrella",
				CubeListBuilder.create()
						.texOffs(48, 28).addBox(-0.8F, -20.0F, -0.8F, 1.6F, 22.0F, 1.6F)
						.texOffs(0, 28).addBox(-11.0F, -22.0F, -11.0F, 22.0F, 2.0F, 22.0F)
						.texOffs(0, 52).addBox(-7.0F, -24.0F, -7.0F, 14.0F, 2.0F, 14.0F),
				PartPose.offset(-2.0F, 8.0F, -1.0F));
		umbrella.addOrReplaceChild("umbrella_tip",
				CubeListBuilder.create().texOffs(48, 50).addBox(-1.5F, -26.5F, -1.5F, 3.0F, 3.0F, 3.0F),
				PartPose.ZERO);
		// 四张环绕飞舞的猩红戏纸
		PartDefinition orbit = root.addOrReplaceChild("orbit", CubeListBuilder.create(), PartPose.offset(0.0F, 6.0F, 0.0F));
		for (int i = 0; i < 4; i++) {
			float ang = (float) (Math.PI * 0.5 * i);
			orbit.addOrReplaceChild("paper_" + i,
					CubeListBuilder.create().texOffs(16, 50).addBox(-2.0F, -3.0F, -0.5F, 4.0F, 6.0F, 1.0F),
					PartPose.offset((float) Math.cos(ang) * 14.0F, (i % 2 == 0 ? -3.0F : 3.0F), (float) Math.sin(ang) * 14.0F));
		}
	}

	// 2. 忌灾：深海巨鲸咒影 + 额前悬吊发光溟灯 + 宽大胸鳍 + 尾鳍与深海触手
	private static void buildJi(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-10.0F, -8.0F, -14.0F, 20.0F, 14.0F, 26.0F)
						.texOffs(0, 50).addBox(-9.0F, -8.3F, -12.0F, 18.0F, 2.0F, 22.0F),
				PartPose.offset(0.0F, 10.0F, 0.0F));
		body.addOrReplaceChild("jaw",
				CubeListBuilder.create().texOffs(0, 28).addBox(-9.0F, 0.0F, -13.0F, 18.0F, 4.0F, 16.0F),
				PartPose.offset(0.0F, 4.0F, -1.0F));
		// 额前弯钩吊灯（原著第 1396 章：鲸鱼外形 + 硕大诡异的灯笼）
		PartDefinition stalk = body.addOrReplaceChild("lantern_stalk",
				CubeListBuilder.create()
						.texOffs(32, 28).addBox(-1.0F, -10.0F, -1.0F, 2.0F, 10.0F, 2.0F)
						.texOffs(32, 28).addBox(-1.0F, -10.0F, -11.0F, 2.0F, 2.0F, 10.0F),
				PartPose.offset(0.0F, -7.0F, -11.0F));
		stalk.addOrReplaceChild("lantern_orb",
				CubeListBuilder.create().texOffs(0, 50).addBox(-3.5F, -8.0F, -13.5F, 7.0F, 7.0F, 7.0F),
				PartPose.ZERO);
		body.addOrReplaceChild("fin_l",
				CubeListBuilder.create().texOffs(32, 28).addBox(0.0F, -1.0F, -4.0F, 12.0F, 2.0F, 9.0F),
				PartPose.offsetAndRotation(9.0F, 1.0F, -2.0F, 0.0F, -0.25F, 0.25F));
		body.addOrReplaceChild("fin_r",
				CubeListBuilder.create().texOffs(32, 28).addBox(-12.0F, -1.0F, -4.0F, 12.0F, 2.0F, 9.0F),
				PartPose.offsetAndRotation(-9.0F, 1.0F, -2.0F, 0.0F, 0.25F, -0.25F));
		PartDefinition tail = body.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(0, 28).addBox(-5.0F, -4.0F, 0.0F, 10.0F, 8.0F, 14.0F),
				PartPose.offset(0.0F, 0.0F, 12.0F));
		tail.addOrReplaceChild("fluke",
				CubeListBuilder.create().texOffs(32, 28).addBox(-13.0F, -1.5F, 0.0F, 26.0F, 3.0F, 8.0F),
				PartPose.offset(0.0F, 0.0F, 13.0F));
		for (int i = 0; i < 4; i++) {
			float ox = (i - 1.5F) * 4.5F;
			body.addOrReplaceChild("tentacle_" + i,
					CubeListBuilder.create().texOffs(40, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 14.0F, 3.0F),
					PartPose.offset(ox, 6.0F, 2.0F + (i % 2) * 4.0F));
		}
	}

	// 3. 息灾：遮天苍白骸骨尘埃巨龙 + 风洞眼瞳 + 巨大展翼骨翅
	private static void buildXi(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-6.0F, -5.0F, -10.0F, 12.0F, 10.0F, 20.0F)
						.texOffs(0, 28).addBox(-2.0F, -8.0F, -8.0F, 4.0F, 3.0F, 16.0F),
				PartPose.offset(0.0F, 10.0F, 0.0F));
		PartDefinition neck = body.addOrReplaceChild("neck",
				CubeListBuilder.create().texOffs(32, 0).addBox(-3.5F, -4.0F, -12.0F, 7.0F, 7.0F, 12.0F),
				PartPose.offset(0.0F, -2.0F, -10.0F));
		neck.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 28).addBox(-5.0F, -5.0F, -12.0F, 10.0F, 8.0F, 12.0F)
						.texOffs(0, 50).addBox(-4.2F, -3.5F, -12.3F, 8.4F, 2.5F, 1.0F)
						.texOffs(32, 28).addBox(-5.0F, -10.0F, -4.0F, 2.0F, 6.0F, 3.0F)
						.texOffs(32, 28).addBox(3.0F, -10.0F, -4.0F, 2.0F, 6.0F, 3.0F),
				PartPose.offset(0.0F, 0.0F, -11.0F));
		PartDefinition wingL = body.addOrReplaceChild("wing_l",
				CubeListBuilder.create()
						.texOffs(0, 28).addBox(0.0F, -1.5F, -3.0F, 18.0F, 2.5F, 6.0F)
						.texOffs(32, 28).addBox(2.0F, 0.5F, 2.0F, 15.0F, 1.0F, 10.0F),
				PartPose.offset(5.5F, -3.0F, -4.0F));
		wingL.addOrReplaceChild("wing_tip_l",
				CubeListBuilder.create().texOffs(32, 28).addBox(0.0F, -1.0F, -2.0F, 16.0F, 1.5F, 10.0F),
				PartPose.offset(17.5F, 0.0F, 0.0F));
		PartDefinition wingR = body.addOrReplaceChild("wing_r",
				CubeListBuilder.create()
						.texOffs(0, 28).addBox(-18.0F, -1.5F, -3.0F, 18.0F, 2.5F, 6.0F)
						.texOffs(32, 28).addBox(-17.0F, 0.5F, 2.0F, 15.0F, 1.0F, 10.0F),
				PartPose.offset(-5.5F, -3.0F, -4.0F));
		wingR.addOrReplaceChild("wing_tip_r",
				CubeListBuilder.create().texOffs(32, 28).addBox(-16.0F, -1.0F, -2.0F, 16.0F, 1.5F, 10.0F),
				PartPose.offset(-17.5F, 0.0F, 0.0F));
		PartDefinition tail = body.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(32, 0).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 16.0F),
				PartPose.offset(0.0F, 0.0F, 10.0F));
		tail.addOrReplaceChild("tail_tip",
				CubeListBuilder.create().texOffs(32, 28).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 14.0F),
				PartPose.offset(0.0F, 0.0F, 15.0F));
	}

	// 4. 浊灾：血肉根茎底座 + 獠牙向日葵血肉佛头 + 八瓣锯齿血瓣 + 背后旋转金光佛环
	private static void buildZhuo(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-7.0F, -16.0F, -7.0F, 14.0F, 24.0F, 14.0F),
				PartPose.offset(0.0F, 16.0F, 0.0F));
		for (int i = 0; i < 4; i++) {
			float ang = (float) (Math.PI * 0.5 * i + Math.PI * 0.25);
			body.addOrReplaceChild("root_" + i,
					CubeListBuilder.create().texOffs(32, 28).addBox(-3.0F, -3.0F, 0.0F, 6.0F, 6.0F, 14.0F),
					PartPose.offsetAndRotation(0.0F, 5.0F, 0.0F, -0.25F, ang, 0.0F));
		}
		PartDefinition head = body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 28).addBox(-7.5F, -7.5F, -6.5F, 15.0F, 15.0F, 13.0F)
						.texOffs(0, 50).addBox(-5.0F, -5.0F, -6.8F, 10.0F, 10.0F, 1.0F),
				PartPose.offset(0.0F, -22.0F, 0.0F));
		for (int i = 0; i < 8; i++) {
			float ang = (float) (Math.PI * 2.0 * i / 8.0);
			head.addOrReplaceChild("petal_" + i,
					CubeListBuilder.create().texOffs(32, 0).addBox(-2.5F, -15.5F, -2.0F, 5.0F, 9.0F, 3.0F),
					PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.12F, 0.0F, ang));
		}
		// 背后缓慢旋转的血肉浊佛神环
		PartDefinition halo = head.addOrReplaceChild("halo", CubeListBuilder.create(), PartPose.offset(0.0F, 0.0F, 8.0F));
		for (int i = 0; i < 8; i++) {
			float ang = (float) (Math.PI * 2.0 * i / 8.0);
			halo.addOrReplaceChild("halo_seg_" + i,
					CubeListBuilder.create().texOffs(16, 50).addBox(-2.5F, -19.0F, -1.0F, 5.0F, 3.0F, 2.0F),
					PartPose.offsetAndRotation(0.0F, 0.0F, 0.0F, 0.0F, 0.0F, ang));
		}
	}

	// 5. 妄灾：展开的无骨诡异血皮 + 蜂窝状密集兽瞳 + 垂落画皮翼与畸形四肢
	private static void buildWang(PartDefinition root) {
		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-6.0F, -14.0F, -3.5F, 12.0F, 18.0F, 7.0F)
						.texOffs(0, 50).addBox(-5.0F, -12.0F, -3.8F, 10.0F, 14.0F, 1.0F),
				PartPose.offset(0.0F, 12.0F, 0.0F));
		body.addOrReplaceChild("head",
				CubeListBuilder.create()
						.texOffs(0, 28).addBox(-5.0F, -9.0F, -5.0F, 10.0F, 9.0F, 9.0F)
						.texOffs(0, 50).addBox(-4.5F, -8.0F, -5.3F, 9.0F, 7.0F, 1.0F),
				PartPose.offset(0.0F, -14.0F, -1.0F));
		// 延展铺天的百瞳画皮膜翼
		body.addOrReplaceChild("skin_wing_l",
				CubeListBuilder.create()
						.texOffs(32, 0).addBox(0.0F, -13.0F, -1.0F, 16.0F, 22.0F, 2.0F)
						.texOffs(16, 50).addBox(2.0F, -10.0F, -1.3F, 12.0F, 16.0F, 1.0F),
				PartPose.offsetAndRotation(5.5F, -2.0F, 1.0F, 0.0F, -0.35F, 0.0F));
		body.addOrReplaceChild("skin_wing_r",
				CubeListBuilder.create()
						.texOffs(32, 0).addBox(-16.0F, -13.0F, -1.0F, 16.0F, 22.0F, 2.0F)
						.texOffs(16, 50).addBox(-14.0F, -10.0F, -1.3F, 12.0F, 16.0F, 1.0F),
				PartPose.offsetAndRotation(-5.5F, -2.0F, 1.0F, 0.0F, 0.35F, 0.0F));
		body.addOrReplaceChild("arm_l",
				CubeListBuilder.create().texOffs(32, 28).addBox(0.0F, -1.5F, -1.5F, 3.0F, 18.0F, 3.0F),
				PartPose.offset(6.0F, -11.0F, -1.0F));
		body.addOrReplaceChild("arm_r",
				CubeListBuilder.create().texOffs(32, 28).addBox(-3.0F, -1.5F, -1.5F, 3.0F, 18.0F, 3.0F),
				PartPose.offset(-6.0F, -11.0F, -1.0F));
		body.addOrReplaceChild("leg_l",
				CubeListBuilder.create().texOffs(44, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
				PartPose.offset(3.5F, 4.0F, 0.0F));
		body.addOrReplaceChild("leg_r",
				CubeListBuilder.create().texOffs(44, 28).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F),
				PartPose.offset(-3.5F, 4.0F, 0.0F));
	}

	// 6. 思灾：无物理肉身的旋转风暴团 + 中央空洞双瞳 + 环绕浮空古堡黑石断柱块
	private static void buildSi(PartDefinition root) {
		PartDefinition core = root.addOrReplaceChild("core",
				CubeListBuilder.create()
						.texOffs(0, 0).addBox(-6.0F, -6.0F, -6.0F, 12.0F, 12.0F, 12.0F)
						.texOffs(0, 50).addBox(-5.0F, -2.5F, -6.3F, 10.0F, 4.0F, 1.0F),
				PartPose.offset(0.0F, 6.0F, 0.0F));
		for (int ring = 0; ring < 3; ring++) {
			PartDefinition rPart = root.addOrReplaceChild("vortex_" + ring, CubeListBuilder.create(),
					PartPose.offset(0.0F, 16.0F - ring * 7.0F, 0.0F));
			float rad = 6.0F + ring * 4.5F;
			int segs = 6;
			for (int i = 0; i < segs; i++) {
				float ang = (float) (Math.PI * 2.0 * i / segs);
				rPart.addOrReplaceChild("seg_" + i,
						CubeListBuilder.create().texOffs(0, 28).addBox(-3.5F, -2.0F, -1.5F, 7.0F, 4.0F, 3.0F),
						PartPose.offsetAndRotation((float) Math.cos(ang) * rad, 0.0F, (float) Math.sin(ang) * rad, 0.0F, -ang, 0.0F));
			}
		}
		PartDefinition shards = core.addOrReplaceChild("shards", CubeListBuilder.create(), PartPose.ZERO);
		for (int i = 0; i < 4; i++) {
			float ang = (float) (Math.PI * 0.5 * i);
			shards.addOrReplaceChild("shard_" + i,
					CubeListBuilder.create().texOffs(32, 28).addBox(-2.0F, -4.5F, -2.0F, 4.0F, 9.0F, 4.0F),
					PartPose.offset((float) Math.cos(ang) * 14.0F, (i % 2 == 0 ? -5.0F : 4.0F), (float) Math.sin(ang) * 14.0F));
		}
	}

	public static final class ApocalypseModel extends HierarchicalModel<ApocalypseBossEntity> {
		private final ModelPart root;
		private final ApocalypseSpec spec;

		public ApocalypseModel(ModelPart root, ApocalypseSpec spec) {
			this.root = root;
			this.spec = spec;
		}

		@Override
		public ModelPart root() {
			return this.root;
		}

		@Override
		public void setupAnim(ApocalypseBossEntity entity, float limbSwing, float limbSwingAmount,
				float ageInTicks, float netHeadYaw, float headPitch) {
			float bob = Mth.sin(ageInTicks * 0.10F);
			switch (this.spec) {
				case CHAO -> {
					ModelPart body = this.root.getChild("body");
					ModelPart orbit = this.root.getChild("orbit");
					body.y = 10.0F + bob * 1.2F;
					body.getChild("head").yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
					body.getChild("arm_l").xRot = Mth.cos(limbSwing * 0.6F) * 0.5F * limbSwingAmount;
					orbit.yRot = ageInTicks * 0.08F;
				}
				case JI -> {
					ModelPart body = this.root.getChild("body");
					body.y = 10.0F + bob * 2.2F;
					body.getChild("tail").yRot = Mth.sin(ageInTicks * 0.12F) * 0.28F;
					body.getChild("fin_l").zRot = 0.25F + Mth.sin(ageInTicks * 0.12F) * 0.22F;
					body.getChild("fin_r").zRot = -0.25F - Mth.sin(ageInTicks * 0.12F) * 0.22F;
					body.getChild("jaw").xRot = 0.10F + Math.abs(Mth.sin(ageInTicks * 0.08F)) * 0.22F;
					for (int i = 0; i < 4; i++) {
						body.getChild("tentacle_" + i).xRot = 0.25F + Mth.sin(ageInTicks * 0.14F + i * 1.1F) * 0.35F;
					}
				}
				case XI -> {
					ModelPart body = this.root.getChild("body");
					body.y = 10.0F + bob * 2.0F;
					float flap = Mth.sin(ageInTicks * 0.24F) * 0.55F;
					body.getChild("wing_l").zRot = flap;
					body.getChild("wing_l").getChild("wing_tip_l").zRot = flap * 0.5F;
					body.getChild("wing_r").zRot = -flap;
					body.getChild("wing_r").getChild("wing_tip_r").zRot = -flap * 0.5F;
					body.getChild("tail").xRot = Mth.cos(ageInTicks * 0.16F) * 0.18F;
					body.getChild("neck").yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.45F;
				}
				case ZHUO -> {
					ModelPart body = this.root.getChild("body");
					ModelPart head = body.getChild("head");
					head.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
					head.getChild("halo").zRot = ageInTicks * 0.04F;
					for (int i = 0; i < 4; i++) {
						body.getChild("root_" + i).xRot = -0.25F + Mth.sin(ageInTicks * 0.12F + i) * 0.12F;
					}
				}
				case WANG -> {
					ModelPart body = this.root.getChild("body");
					body.y = 12.0F + bob * 1.4F;
					body.getChild("head").yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.7F;
					float flutter = Mth.sin(ageInTicks * 0.20F) * 0.32F;
					body.getChild("skin_wing_l").yRot = -0.35F + flutter;
					body.getChild("skin_wing_r").yRot = 0.35F - flutter;
					body.getChild("arm_l").xRot = Mth.cos(limbSwing * 0.7F) * 0.8F * limbSwingAmount;
					body.getChild("arm_r").xRot = -Mth.cos(limbSwing * 0.7F) * 0.8F * limbSwingAmount;
					body.getChild("leg_l").xRot = -Mth.cos(limbSwing * 0.7F) * 0.7F * limbSwingAmount;
					body.getChild("leg_r").xRot = Mth.cos(limbSwing * 0.7F) * 0.7F * limbSwingAmount;
				}
				case SI -> {
					ModelPart core = this.root.getChild("core");
					core.y = 6.0F + bob * 2.0F;
					core.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.5F;
					core.getChild("shards").yRot = -ageInTicks * 0.06F;
					this.root.getChild("vortex_0").yRot = ageInTicks * 0.14F;
					this.root.getChild("vortex_1").yRot = -ageInTicks * 0.11F;
					this.root.getChild("vortex_2").yRot = ageInTicks * 0.09F;
				}
			}
		}
	}
}
