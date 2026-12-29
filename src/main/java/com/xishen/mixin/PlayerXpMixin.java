package com.xishen.mixin;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathData;
import com.xishen.path.PathType;

import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 书神道被动：已觉醒书神道的玩家获取经验值随阶位倍增（1 阶 +25% → 9 阶半神 +200%）。
 */
@Mixin(Player.class)
public abstract class PlayerXpMixin {
	@ModifyVariable(method = "giveExperiencePoints", at = @At("HEAD"), argsOnly = true)
	private int xishen$multiplyBookPathXp(int points) {
		if (points <= 0) {
			return points;
		}
		Player self = (Player) (Object) this;
		if (self.level().isClientSide) {
			return points;
		}
		PathData data = PathAttachments.get(self);
		if (!data.isChosen(PathType.SHU)) {
			return points;
		}
		int lv = data.level(PathType.SHU);
		double multiplier = 1.0 + lv * 0.22; // 1阶 1.22x -> 9阶 2.98x
		return Math.max(points + 1, (int) Math.round(points * multiplier));
	}
}
