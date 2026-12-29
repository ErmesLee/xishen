package com.xishen.entity;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.goal.FloatGoal;
import net.minecraft.world.entity.ai.goal.LeapAtTargetGoal;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.RandomLookAroundGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomStrollGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

/** 陆行类灰界原生灾厄（含五大毒首、骸骨烈马/骨狮/巨兽、咒文巨人、南瓜怪、黄皮子/缝合画皮兽、黑火巨蜥等）。 */
public class GroundCalamityEntity extends GrayCalamityEntity {
	public GroundCalamityEntity(EntityType<? extends Monster> type, Level level, CalamitySpec spec) {
		super(type, level, spec);
	}

	@Override
	protected void registerCalamityGoals() {
		this.goalSelector.addGoal(0, new FloatGoal(this));
		if (this.spec.faction == CalamitySpec.Faction.VAIN_RANGE
				|| this.spec.modelKind == CalamitySpec.ModelKind.TOAD
				|| this.spec.modelKind == CalamitySpec.ModelKind.LION
				|| this.spec.combatKit == CalamitySpec.CombatKit.PACK_BITE) {
			this.goalSelector.addGoal(2, new LeapAtTargetGoal(this, this.spec.tier >= 7 ? 0.56F : 0.44F));
		}
		this.goalSelector.addGoal(3, new MeleeAttackGoal(this, 1.18, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomStrollGoal(this, 0.9));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 12.0F));
		this.goalSelector.addGoal(7, new RandomLookAroundGoal(this));

		HurtByTargetGoal hurtGoal = new HurtByTargetGoal(this);
		if (this.spec.faction == CalamitySpec.Faction.GHOST_ABYSS || this.spec == CalamitySpec.VAIN_WEASEL_SKIN) {
			hurtGoal.setAlertOthers();
		}
		this.targetSelector.addGoal(1, hurtGoal);
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, 10, true, false, this::shouldTargetPlayer));
		// 鬼嘲深渊 vs 叹息旷野天生死敌自动互殴
		if (this.spec.faction == CalamitySpec.Faction.GHOST_ABYSS || this.spec.faction == CalamitySpec.Faction.SIGH_PLAIN) {
			this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 15, true, false,
					e -> isRivalFaction(this.spec.faction, e)));
		}
	}
}
