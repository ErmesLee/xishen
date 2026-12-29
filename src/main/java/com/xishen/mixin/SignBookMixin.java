package com.xishen.mixin;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.network.FilteredText;
import net.minecraft.server.network.ServerGamePacketListenerImpl;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

/**
 * 玩家用「书与笔」正式签字成书时，增加高额书神道熟练度。
 */
@Mixin(ServerGamePacketListenerImpl.class)
public class SignBookMixin {
	@Shadow
	public ServerPlayer player;

	@Inject(method = "signBook", at = @At("HEAD"))
	private void xishen$onSignBook(FilteredText title, List<FilteredText> pages, int slot, CallbackInfo ci) {
		if (this.player != null) {
			PathProficiency.gain(this.player, PathType.SHU, PathValues.SHU_PER_SIGN_BOOK);
		}
	}
}
