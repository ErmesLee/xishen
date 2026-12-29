package com.xishen.client.mob;

import com.xishen.entity.AbyssShadowBugEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 鬼嘲影虫 3D 像素模型：六足漆黑影虫，仅双眼与咧嘴呈猩红空洞。 */
public class AbyssShadowBugModel extends HierarchicalModel<AbyssShadowBugEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart abdomen;
	private final ModelPart[] leftLegs;
	private final ModelPart[] rightLegs;

	public AbyssShadowBugModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.abdomen = root.getChild("abdomen");
		this.leftLegs = new ModelPart[]{
				root.getChild("leg_l1"), root.getChild("leg_l2"), root.getChild("leg_l3")
		};
		this.rightLegs = new ModelPart[]{
				root.getChild("leg_r1"), root.getChild("leg_r2"), root.getChild("leg_r3")
		};
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -3.0F, -8.0F, 8.0F, 6.0F, 8.0F),
				PartPose.offset(0.0F, 18.0F, -5.0F));
		root.addOrReplaceChild("thorax",
				CubeListBuilder.create().texOffs(0, 14).addBox(-5.0F, -3.5F, -5.0F, 10.0F, 7.0F, 10.0F),
				PartPose.offset(0.0F, 18.0F, 0.0F));
		root.addOrReplaceChild("abdomen",
				CubeListBuilder.create().texOffs(0, 31).addBox(-6.0F, -4.5F, 0.0F, 12.0F, 9.0F, 14.0F),
				PartPose.offset(0.0F, 17.5F, 4.0F));

		float[] zOffsets = { -3.5F, 0.5F, 4.5F };
		for (int i = 0; i < 3; i++) {
			root.addOrReplaceChild("leg_l" + (i + 1),
					CubeListBuilder.create().texOffs(40, 0).addBox(0.0F, -1.0F, -1.0F, 10.0F, 2.0F, 2.0F),
					PartPose.offsetAndRotation(4.5F, 19.0F, zOffsets[i], 0.0F, (1 - i) * 0.25F, 0.45F));
			root.addOrReplaceChild("leg_r" + (i + 1),
					CubeListBuilder.create().texOffs(40, 0).addBox(-10.0F, -1.0F, -1.0F, 10.0F, 2.0F, 2.0F),
					PartPose.offsetAndRotation(-4.5F, 19.0F, zOffsets[i], 0.0F, (i - 1) * 0.25F, -0.45F));
		}
		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(AbyssShadowBugEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
		this.head.xRot = headPitch * Mth.DEG_TO_RAD;
		this.abdomen.xRot = Mth.sin(ageInTicks * 0.14F) * 0.08F;

		for (int i = 0; i < 3; i++) {
			float phase = limbSwing * 0.9F + i * 1.4F;
			float swingY = Mth.cos(phase) * 0.45F * limbSwingAmount;
			float liftZ = Math.abs(Mth.sin(phase)) * 0.25F * limbSwingAmount;
			this.leftLegs[i].yRot = (1 - i) * 0.25F + swingY;
			this.leftLegs[i].zRot = 0.45F - liftZ;
			this.rightLegs[i].yRot = (i - 1) * 0.25F - swingY;
			this.rightLegs[i].zRot = -0.45F + liftZ;
		}
	}
}
