package com.xishen.client.mob;

import com.xishen.entity.SighBoneHoundEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 叹息骨狼 3D 像素模型：风化惨白骨架巨狼，高大修长、疾奔扑咬。 */
public class SighBoneHoundModel extends HierarchicalModel<SighBoneHoundEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart tail;
	private final ModelPart legFL;
	private final ModelPart legFR;
	private final ModelPart legBL;
	private final ModelPart legBR;

	public SighBoneHoundModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.tail = root.getChild("tail");
		this.legFL = root.getChild("leg_fl");
		this.legFR = root.getChild("leg_fr");
		this.legBL = root.getChild("leg_bl");
		this.legBR = root.getChild("leg_br");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-3.5F, -3.0F, -7.0F, 7.0F, 6.0F, 7.0F),
				PartPose.offset(0.0F, 10.0F, -6.5F));
		head.addOrReplaceChild("snout",
				CubeListBuilder.create().texOffs(0, 14).addBox(-2.0F, 0.0F, -11.0F, 4.0F, 3.0F, 5.0F),
				PartPose.ZERO);
		head.addOrReplaceChild("ear_l",
				CubeListBuilder.create().texOffs(20, 14).addBox(1.5F, -6.0F, -2.0F, 2.0F, 3.0F, 1.0F),
				PartPose.ZERO);
		head.addOrReplaceChild("ear_r",
				CubeListBuilder.create().texOffs(20, 14).addBox(-3.5F, -6.0F, -2.0F, 2.0F, 3.0F, 1.0F),
				PartPose.ZERO);

		root.addOrReplaceChild("ribcage",
				CubeListBuilder.create().texOffs(28, 0).addBox(-4.0F, -3.5F, -4.5F, 8.0F, 7.0F, 9.0F),
				PartPose.offset(0.0F, 11.0F, -2.0F));
		root.addOrReplaceChild("spine",
				CubeListBuilder.create().texOffs(28, 18).addBox(-2.0F, -2.0F, 0.0F, 4.0F, 4.0F, 8.0F),
				PartPose.offset(0.0F, 11.0F, 2.5F));
		root.addOrReplaceChild("tail",
				CubeListBuilder.create().texOffs(28, 32).addBox(-1.0F, -1.0F, 0.0F, 2.0F, 2.0F, 9.0F),
				PartPose.offsetAndRotation(0.0F, 10.5F, 10.0F, -0.35F, 0.0F, 0.0F));

		CubeListBuilder legCube = CubeListBuilder.create().texOffs(0, 24).addBox(-1.0F, 0.0F, -1.0F, 2.0F, 12.0F, 2.0F);
		root.addOrReplaceChild("leg_fl", legCube, PartPose.offset(2.6F, 12.0F, -4.5F));
		root.addOrReplaceChild("leg_fr", legCube, PartPose.offset(-2.6F, 12.0F, -4.5F));
		root.addOrReplaceChild("leg_bl", legCube, PartPose.offset(2.4F, 12.0F, 8.5F));
		root.addOrReplaceChild("leg_br", legCube, PartPose.offset(-2.4F, 12.0F, 8.5F));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(SighBoneHoundEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
		this.head.xRot = headPitch * Mth.DEG_TO_RAD;
		this.legFL.xRot = Mth.cos(limbSwing * 0.7F) * 1.35F * limbSwingAmount;
		this.legBR.xRot = Mth.cos(limbSwing * 0.7F) * 1.35F * limbSwingAmount;
		this.legFR.xRot = Mth.cos(limbSwing * 0.7F + Mth.PI) * 1.35F * limbSwingAmount;
		this.legBL.xRot = Mth.cos(limbSwing * 0.7F + Mth.PI) * 1.35F * limbSwingAmount;
		this.tail.yRot = Mth.sin(ageInTicks * 0.16F) * 0.25F;
	}
}
