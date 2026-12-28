package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.TamableAnimal;
import net.minecraft.world.entity.player.Player;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 动物真正被驯服时才增加偶神道熟练度（不再因手持杂物点击未驯服生物误触发）。
 */
@Mixin(TamableAnimal.class)
public class TamableAnimalTameMixin {
	@Inject(method = "tame", at = @At("TAIL"))
	private void xishen$afterTame(Player player, CallbackInfo ci) {
		if (player instanceof ServerPlayer serverPlayer) {
			PathProficiency.gain(serverPlayer, PathType.OU, PathValues.OU_PER_TAME);
		}
	}
}
