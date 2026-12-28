package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.EnderEyeItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 真正投掷出末影之眼时才增加卜神道熟练度。
 */
@Mixin(EnderEyeItem.class)
public class EnderEyeUseMixin {
	@Inject(method = "use", at = @At("RETURN"))
	private void xishen$afterThrowEye(Level level, Player player, InteractionHand hand,
			CallbackInfoReturnable<InteractionResultHolder<ItemStack>> cir) {
		if (level.isClientSide || !(player instanceof ServerPlayer serverPlayer)) {
			return;
		}
		InteractionResultHolder<ItemStack> result = cir.getReturnValue();
		if (result != null && result.getResult().consumesAction()) {
			PathProficiency.gain(serverPlayer, PathType.BU, PathValues.BU_PER_EYE);
		}
	}
}
