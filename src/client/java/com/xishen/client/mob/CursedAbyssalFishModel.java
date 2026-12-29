package com.xishen.client.mob;

import com.xishen.entity.CursedAbyssalFishEntity;

import net.minecraft.client.model.HierarchicalModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.util.Mth;

/** 禁忌咒鱼 3D 像素模型：身披苍蓝发光咒文的庞大深海盲目巨鱼。 */
public class CursedAbyssalFishModel extends HierarchicalModel<CursedAbyssalFishEntity> {
	private final ModelPart root;
	private final ModelPart body;
	private final ModelPart tailMid;
	private final ModelPart tailFin;
	private final ModelPart finLeft;
	private final ModelPart finRight;

	public CursedAbyssalFishModel(ModelPart root) {
		this.root = root;
		this.body = root.getChild("body");
		this.tailMid = this.body.getChild("tail_mid");
		this.tailFin = this.tailMid.getChild("tail_fin");
		this.finLeft = this.body.getChild("fin_left");
		this.finRight = this.body.getChild("fin_right");
	}

	public static LayerDefinition createBodyLayer() {
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot();

		PartDefinition body = root.addOrReplaceChild("body",
				CubeListBuilder.create().texOffs(0, 16).addBox(-5.0F, -5.0F, -7.0F, 10.0F, 10.0F, 14.0F),
				PartPose.offset(0.0F, 16.0F, 0.0F));
		body.addOrReplaceChild("head",
				CubeListBuilder.create().texOffs(0, 0).addBox(-4.0F, -4.0F, -8.0F, 8.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, 0.5F, -7.0F));
		body.addOrReplaceChild("dorsal",
				CubeListBuilder.create().texOffs(32, 0).addBox(-1.0F, -5.0F, -5.0F, 2.0F, 5.0F, 10.0F),
				PartPose.offset(0.0F, -5.0F, 0.0F));
		body.addOrReplaceChild("fin_left",
				CubeListBuilder.create().texOffs(0, 56).addBox(0.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
				PartPose.offsetAndRotation(5.0F, 2.0F, -2.0F, 0.0F, -0.35F, 0.35F));
		body.addOrReplaceChild("fin_right",
				CubeListBuilder.create().texOffs(0, 56).addBox(-6.0F, -1.0F, -2.0F, 6.0F, 2.0F, 4.0F),
				PartPose.offsetAndRotation(-5.0F, 2.0F, -2.0F, 0.0F, 0.35F, -0.35F));

		PartDefinition tailMid = body.addOrReplaceChild("tail_mid",
				CubeListBuilder.create().texOffs(0, 40).addBox(-3.0F, -4.0F, 0.0F, 6.0F, 8.0F, 8.0F),
				PartPose.offset(0.0F, 0.0F, 7.0F));
		tailMid.addOrReplaceChild("tail_fin",
				CubeListBuilder.create().texOffs(32, 40).addBox(-1.0F, -6.0F, 0.0F, 2.0F, 12.0F, 6.0F),
				PartPose.offset(0.0F, 0.0F, 8.0F));

		return LayerDefinition.create(mesh, 64, 64);
	}

	@Override
	public ModelPart root() {
		return this.root;
	}

	@Override
	public void setupAnim(CursedAbyssalFishEntity entity, float limbSwing, float limbSwingAmount,
			float ageInTicks, float netHeadYaw, float headPitch) {
		float speed = entity.isInWater() ? 0.22F : 0.55F;
		float amp = entity.isInWater() ? 0.28F : 0.55F;
		this.body.yRot = Mth.sin(ageInTicks * speed) * amp * 0.45F;
		this.tailMid.yRot = Mth.sin(ageInTicks * speed - 0.9F) * amp;
		this.tailFin.yRot = Mth.sin(ageInTicks * speed - 1.8F) * amp * 1.4F;
		this.finLeft.zRot = 0.35F + Mth.cos(ageInTicks * speed) * 0.22F;
		this.finRight.zRot = -0.35F - Mth.cos(ageInTicks * speed) * 0.22F;
	}
}
