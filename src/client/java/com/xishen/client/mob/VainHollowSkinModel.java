package com.xishen.client.mob;

import com.xishen.entity.VainHollowSkinEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 虚妄空皮 3D 像素模型：瘦长扁平、没有眼球的空洞动物皮囊，随山风摇曳攀崖。 */
public class VainHollowSkinModel extends HierarchicalModel<VainHollowSkinEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart torso;
	private final ModelPart armL;
	private final ModelPart armR;
	private final ModelPart legL;
	private final ModelPart legR;

	public VainHollowSkinModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.torso = root.getChild("torso");
		this.armL = root.getChild("arm_l");
		this.armR = root.getChild("arm_r");
		this.legL = root.getChild("leg_l");
		this.legR = root.getChild("leg_r");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition head = root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, 0.0F, 0.0F));
		head.addOrReplaceChild("ear_l",
				CubeListBuilder.create().texOffs(32, 0).addBox(3.5F, -6.0F, -1.0F, 2.0F, 5.0F, 2.0F),
				PartPose.rotation(0.0F, 0.0F, -0.35F));
		head.addOrReplaceChild("ear_r",
				CubeListBuilder.create().texOffs(32, 0).addBox(-5.5F, -6.0F, -1.0F, 2.0F, 5.0F, 2.0F),
				PartPose.rotation(0.0F, 0.0F, 0.35F));

		root.addOrReplaceChild("torso",
				CubeListBuilder.create().texOffs(0, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 13.0F, 4.0F),
				PartPose.offset(0.0F, 0.0F, 0.0F));

		CubeListBuilder armCube = CubeListBuilder.create().texOffs(26, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 14.0F, 3.0F);
		root.addOrReplaceChild("arm_l", armCube, PartPose.offset(5.5F, 1.0F, 0.0F));
		root.addOrReplaceChild("arm_r", armCube, PartPose.offset(-5.5F, 1.0F, 0.0F));

		CubeListBuilder legCube = CubeListBuilder.create().texOffs(40, 16).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 11.0F, 3.0F);
		root.addOrReplaceChild("leg_l", legCube, PartPose.offset(2.2F, 13.0F, 0.0F));
		root.addOrReplaceChild("leg_r", legCube, PartPose.offset(-2.2F, 13.0F, 0.0F));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(VainHollowSkinEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
		this.head.xRot = headPitch * Mth.DEG_TO_RAD;
		this.head.zRot = Mth.sin(ageInTicks * 0.11F) * 0.14F;
		this.torso.zRot = Mth.sin(ageInTicks * 0.09F) * 0.06F;

		this.armL.xRot = Mth.cos(limbSwing * 0.66F + Mth.PI) * 1.1F * limbSwingAmount - 0.15F;
		this.armR.xRot = Mth.cos(limbSwing * 0.66F) * 1.1F * limbSwingAmount - 0.15F;
		this.armL.zRot = -0.12F + Mth.sin(ageInTicks * 0.15F) * 0.12F;
		this.armR.zRot = 0.12F - Mth.sin(ageInTicks * 0.15F) * 0.12F;

		this.legL.xRot = Mth.cos(limbSwing * 0.66F) * 1.2F * limbSwingAmount;
		this.legR.xRot = Mth.cos(limbSwing * 0.66F + Mth.PI) * 1.2F * limbSwingAmount;
	}
}
