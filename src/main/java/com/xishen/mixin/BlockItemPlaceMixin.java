package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.context.BlockPlaceContext;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * 真正放下方块成功时增加巧神道熟练度。
 */
@Mixin(BlockItem.class)
public class BlockItemPlaceMixin {
	@Inject(method = "place", at = @At("RETURN"))
	private void xishen$afterPlace(BlockPlaceContext context, CallbackInfoReturnable<InteractionResult> cir) {
		if (!(context.getPlayer() instanceof ServerPlayer player)) {
			return;
		}
		InteractionResult result = cir.getReturnValue();
		if (result != null && result.consumesAction()) {
			PathProficiency.gain(player, PathType.QIAO, PathValues.QIAO_PER_PLACE);
		}
	}
}
