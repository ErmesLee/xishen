package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;
import net.minecraft.world.item.alchemy.Potions;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 从酿造台取出真正酿好的药水（排除普通水瓶）时增加巫神道熟练度。
 */
@Mixin(targets = "net.minecraft.world.inventory.BrewingStandMenu$PotionSlot")
public class BrewingStandPotionMixin {
	@Inject(method = "onTake", at = @At("HEAD"))
	private void xishen$onTakePotion(Player player, ItemStack stack, CallbackInfo ci) {
		if (!(player instanceof ServerPlayer serverPlayer) || stack.isEmpty()) {
			return;
		}
		PotionContents contents = stack.get(DataComponents.POTION_CONTENTS);
		if (contents != null && !contents.is(Potions.WATER)) {
			PathProficiency.gain(serverPlayer, PathType.WU, PathValues.WU_PER_REAL_BREW);
		}
	}
}
