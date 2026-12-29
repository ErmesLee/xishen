package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.EnchantmentMenu;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 真正消耗经验完成附魔时增加书神道熟练度（不再右键打开附魔台就白涨）。
 */
@Mixin(EnchantmentMenu.class)
public class EnchantmentMenuMixin {
	@Inject(method = "clickMenuButton", at = @At("RETURN"))
	private void xishen$afterEnchant(Player player, int id, CallbackInfoReturnable<Boolean> cir) {
		if (Boolean.TRUE.equals(cir.getReturnValue()) && player instanceof ServerPlayer serverPlayer) {
			PathProficiency.gain(serverPlayer, PathType.SHU, PathValues.SHU_PER_REAL_ENCHANT);
		}
	}
}
