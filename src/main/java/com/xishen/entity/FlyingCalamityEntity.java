package com.xishen.entity;

import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.control.FlyingMoveControl;
import net.minecraft.world.entity.ai.goal.LookAtPlayerGoal;
import net.minecraft.world.entity.ai.goal.MeleeAttackGoal;
import net.minecraft.world.entity.ai.goal.WaterAvoidingRandomFlyingGoal;
import net.minecraft.world.entity.ai.goal.target.HurtByTargetGoal;
import net.minecraft.world.entity.ai.goal.target.NearestAttackableTargetGoal;
import net.minecraft.world.entity.ai.navigation.FlyingPathNavigation;
import net.minecraft.world.entity.ai.navigation.PathNavigation;
import net.minecraft.world.entity.monster.Monster;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** 飞行类灰界灾厄（五阶电光飞鱼、五阶骨鹰）：高空盘旋俯冲并施放远程雷弧/穿透骨刺。 */
public class FlyingCalamityEntity extends GrayCalamityEntity {
	public FlyingCalamityEntity(EntityType<? extends Monster> type, Level level, CalamitySpec spec) {
		super(type, level, spec);
		this.moveControl = new FlyingMoveControl(this, 20, true);
		this.setNoGravity(true);
	}

	@Override
	protected PathNavigation createNavigation(Level level) {
		FlyingPathNavigation nav = new FlyingPathNavigation(this, level);
		nav.setCanOpenDoors(false);
		nav.setCanFloat(true);
		nav.setCanPassDoors(true);
		return nav;
	}

	@Override
	protected void registerCalamityGoals() {
		this.goalSelector.addGoal(2, new MeleeAttackGoal(this, 1.25, true));
		this.goalSelector.addGoal(5, new WaterAvoidingRandomFlyingGoal(this, 1.0));
		this.goalSelector.addGoal(6, new LookAtPlayerGoal(this, Player.class, 16.0F));
		this.targetSelector.addGoal(1, new HurtByTargetGoal(this));
		this.targetSelector.addGoal(2, new NearestAttackableTargetGoal<>(this, Player.class, true));
		if (this.spec.faction == CalamitySpec.Faction.SIGH_PLAIN) {
			this.targetSelector.addGoal(3, new NearestAttackableTargetGoal<>(this, LivingEntity.class, 15, true, false,
					e -> isRivalFaction(this.spec.faction, e)));
		}
	}

	@Override
	public void aiStep() {
		super.aiStep();
		if (!this.level().isClientSide && this.isAlive()) {
			LivingEntity target = this.getTarget();
			if (target != null && target.isAlive()) {
				// 维持在目标上方 4~6 格高空俯冲盘旋
				double desiredY = target.getY() + 4.5;
				double dy = desiredY - this.getY();
				Vec3 cur = this.getDeltaMovement();
				this.setDeltaMovement(cur.x, Math.max(-0.25, Math.min(0.28, dy * 0.08)), cur.z);
			}
		}
	}

	@Override
	protected void checkFallDamage(double y, boolean onGround, BlockState state, BlockPos pos) {
	}
}
