package com.xishen.client.mob;

import com.xishen.entity.RotFleshStalkEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 苦肉根株 3D 像素模型：扎根林地的畸变血肉花株，四瓣血肉花萼随呼吸规律张合。 */
public class RotFleshStalkModel extends HierarchicalModel<RotFleshStalkEntity> {
	private final ModelPart root;
	private final ModelPart stalk;
	private final ModelPart bulb;
	private final ModelPart petalN;
	private final ModelPart petalS;
	private final ModelPart petalE;
	private final ModelPart petalW;

	public RotFleshStalkModel(ModelPart root) {
		this.root = root;
		this.stalk = root.getChild("stalk");
		this.bulb = this.stalk.getChild("bulb");
		this.petalN = this.bulb.getChild("petal_n");
		this.petalS = this.bulb.getChild("petal_s");
		this.petalE = this.bulb.getChild("petal_e");
		this.petalW = this.bulb.getChild("petal_w");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		root.addOrReplaceChild("root_base",
				CubeListBuilder.create().texOffs(0, 0).addBox(-7.0F, -5.0F, -7.0F, 14.0F, 5.0F, 14.0F),
				PartPose.offset(0.0F, 24.0F, 0.0F));

		PartDefinition stalk = root.addOrReplaceChild("stalk",
				CubeListBuilder.create().texOffs(0, 20).addBox(-4.0F, -14.0F, -4.0F, 8.0F, 14.0F, 8.0F),
				PartPose.offset(0.0F, 19.0F, 0.0F));

		PartDefinition bulb = stalk.addOrReplaceChild("bulb",
				CubeListBuilder.create().texOffs(32, 20).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, -14.0F, 0.0F));

		CubeListBuilder petalCube = CubeListBuilder.create().texOffs(0, 44).addBox(-4.0F, -1.0F, -8.0F, 8.0F, 2.0F, 8.0F);
		bulb.addOrReplaceChild("petal_n", petalCube, PartPose.offsetAndRotation(0.0F, -4.0F, -4.0F, -0.55F, 0.0F, 0.0F));
		bulb.addOrReplaceChild("petal_s", petalCube, PartPose.offsetAndRotation(0.0F, -4.0F, 4.0F, -0.55F, Mth.PI, 0.0F));
		bulb.addOrReplaceChild("petal_e", petalCube, PartPose.offsetAndRotation(4.0F, -4.0F, 0.0F, -0.55F, -Mth.HALF_PI, 0.0F));
		bulb.addOrReplaceChild("petal_w", petalCube, PartPose.offsetAndRotation(-4.0F, -4.0F, 0.0F, -0.55F, Mth.HALF_PI, 0.0F));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(RotFleshStalkEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		this.stalk.zRot = Mth.sin(ageInTicks * 0.08F) * 0.09F;
		this.stalk.xRot = Mth.cos(ageInTicks * 0.06F) * 0.07F;
		this.bulb.yRot = netHeadYaw * Mth.DEG_TO_RAD * 0.6F;
		float breathe = -0.55F + Mth.sin(ageInTicks * 0.16F) * 0.28F;
		this.petalN.xRot = breathe;
		this.petalS.xRot = breathe;
		this.petalE.xRot = breathe;
		this.petalW.xRot = breathe;
	}
}
