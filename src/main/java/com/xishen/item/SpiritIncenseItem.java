package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;
import com.xishen.world.GrayRealmTicker;

import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * 巫神道专属道具「引魂香」：于夜晚或灰界地面焚香祝祷（12 秒冷却）。
 * 凡人阶段仅升起普通祭祀青烟；觉醒巫神道后引动幽蓝魂火共鸣。
 */
public class SpiritIncenseItem extends Item {
	public SpiritIncenseItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Player player = context.getPlayer();
		if (player == null || player.getCooldowns().isOnCooldown(this)) {
			return InteractionResult.PASS;
		}
		boolean inGrayRealm = level.dimension().equals(GrayRealmTicker.GRAY_REALM);
		boolean isNight = level.isNight();
		if (!inGrayRealm && !isNight) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.shaman.need_night")
						.withStyle(ChatFormatting.GRAY), true);
			}
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			BlockPos pos = context.getClickedPos().relative(context.getClickedFace());
			double px = pos.getX() + 0.5;
			double py = pos.getY() + 0.2;
			double pz = pos.getZ() + 0.5;
			boolean awakenedWu = PathAttachments.get(sp).isChosen(PathType.WU);

			sl.sendParticles(ParticleTypes.CAMPFIRE_COSY_SMOKE, px, py + 0.4, pz, 8, 0.15, 0.4, 0.15, 0.03);
			if (awakenedWu) {
				sl.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, px, py + 0.3, pz, 14, 0.25, 0.5, 0.25, 0.02);
				level.playSound(null, px, py, pz, SoundEvents.SOUL_ESCAPE.value(), SoundSource.PLAYERS, 1.0F, 0.9F);
			}
			level.playSound(null, px, py, pz, SoundEvents.FLINTANDSTEEL_USE, SoundSource.PLAYERS, 0.7F, 1.2F);

			context.getItemInHand().consume(1, player);
			player.getCooldowns().addCooldown(this, 240); // 12 秒冷却

			int gain = inGrayRealm ? PathValues.WU_PER_INCENSE_GRAY : PathValues.WU_PER_INCENSE_NIGHT;
			PathProficiency.gain(sp, PathType.WU, gain);
			sp.displayClientMessage(Component.translatable(
					inGrayRealm ? "message.xishen.shaman.incense_gray" : "message.xishen.shaman.incense_night", gain)
					.withStyle(awakenedWu ? ChatFormatting.DARK_AQUA : ChatFormatting.GRAY), true);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
