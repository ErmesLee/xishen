package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.HangingEntityItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 真正成功挂上画作时才增加青神道熟练度（对着空气右键不触发）。
 */
@Mixin(HangingEntityItem.class)
public class HangingEntityPlaceMixin {
	@Inject(method = "useOn", at = @At("RETURN"))
	private void xishen$afterPlacePainting(UseOnContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if ((Object) this != Items.PAINTING) {
			return;
		}
		if (!(context.getPlayer() instanceof ServerPlayer player)) {
			return;
		}
		InteractionResult result = cir.getReturnValue();
		if (result != null && result.consumesAction()) {
			PathProficiency.gain(player, PathType.QING, PathValues.QING_PER_PAINTING);
		}
	}
}
