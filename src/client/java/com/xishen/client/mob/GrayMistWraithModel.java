package com.xishen.client.mob;

import com.xishen.entity.GrayMistWraithEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 灰雾游荡诡影 3D 像素模型：浮空无足、破败烟袍飘荡的灰雾怨念残影。 */
public class GrayMistWraithModel extends HierarchicalModel<GrayMistWraithEntity> {
	private final ModelPart root;
	private final ModelPart head;
	private final ModelPart wisp;
	private final ModelPart armL;
	private final ModelPart armR;

	public GrayMistWraithModel(ModelPart root) {
		this.root = root;
		this.head = root.getChild("head");
		this.wisp = root.getChild("wisp");
		this.armL = root.getChild("arm_l");
		this.armR = root.getChild("arm_r");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		root.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -8.0F, -4.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("cloak",
				CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, 0.0F, -3.0F, 10.0F, 14.0F, 6.0F),
				PartPose.offset(0.0F, 0.0F, 0.0F));
		root.addOrReplaceChild("wisp",
				CubeListBuilder.create().texOffs(32, 16).addBox(-4.0F, 0.0F, -2.0F, 8.0F, 8.0F, 4.0F),
				PartPose.offset(0.0F, 14.0F, 0.5F));

		CubeListBuilder armCube = CubeListBuilder.create().texOffs(0, 36).addBox(-1.5F, 0.0F, -1.5F, 3.0F, 12.0F, 3.0F);
		root.addOrReplaceChild("arm_l", armCube, PartPose.offsetAndRotation(6.5F, 1.5F, 0.0F, -0.75F, 0.0F, -0.15F));
		root.addOrReplaceChild("arm_r", armCube, PartPose.offsetAndRotation(-6.5F, 1.5F, 0.0F, -0.75F, 0.0F, 0.15F));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(GrayMistWraithEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		this.head.yRot = netHeadYaw * Mth.DEG_TO_RAD;
		this.head.xRot = headPitch * Mth.DEG_TO_RAD;
		float hover = Mth.sin(ageInTicks * 0.14F) * 1.4F;
		this.root.y = hover;
		this.wisp.xRot = 0.22F + Mth.sin(ageInTicks * 0.18F) * 0.18F;
		this.armL.xRot = -0.85F + Mth.sin(ageInTicks * 0.12F) * 0.15F;
		this.armR.xRot = -0.85F - Mth.sin(ageInTicks * 0.12F) * 0.15F;
	}
}
