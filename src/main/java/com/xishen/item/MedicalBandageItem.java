package com.xishen.item;

import com.xishen.path.PathAttachments;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 医神道专属道具「金疮绷带」：仅在自身或目标真实受伤时才可包扎回血并积累医神道熟练度（满血不可刷分）。
 */
public class MedicalBandageItem extends Item {
	public MedicalBandageItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getHealth() >= player.getMaxHealth()) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.medicine.full_health")
						.withStyle(ChatFormatting.GRAY), true);
			}
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			int yiLv = PathAttachments.get(sp).level(PathType.YI);
			player.heal(4.0F + yiLv * 2.5F);
			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, Math.max(15, 40 - yiLv * 3));
			sl.sendParticles(ParticleTypes.HEART, player.getX(), player.getY() + 1.2, player.getZ(),
					5 + yiLv, 0.35, 0.35, 0.35, 0.02);
			level.playSound(null, player.getX(), player.getY(), player.getZ(),
					SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.2F);
			PathProficiency.gain(sp, PathType.YI, PathValues.YI_PER_HEAL_SELF);
			sp.displayClientMessage(Component.translatable("message.xishen.medicine.healed_self")
					.withStyle(ChatFormatting.GREEN), true);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!target.isAlive() || target.getHealth() >= target.getMaxHealth()) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp
				&& player.level() instanceof ServerLevel sl) {
			int yiLv = PathAttachments.get(sp).level(PathType.YI);
			target.heal(6.0F + yiLv * 3.0F);
			if (yiLv >= 6) {
				player.heal(4.0F + yiLv); // 6 阶医道救人亦同步自愈
			}
			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, Math.max(12, 30 - yiLv * 2));
			sl.sendParticles(ParticleTypes.HEART, target.getX(), target.getY() + target.getBbHeight() * 0.7, target.getZ(),
					7 + yiLv, 0.4, 0.4, 0.4, 0.02);
			player.level().playSound(null, target.getX(), target.getY(), target.getZ(),
					SoundEvents.WOOL_PLACE, SoundSource.PLAYERS, 0.8F, 1.3F);
			PathProficiency.gain(sp, PathType.YI, PathValues.YI_PER_HEAL_OTHER);
			sp.displayClientMessage(Component.translatable("message.xishen.medicine.healed_other", target.getDisplayName())
					.withStyle(ChatFormatting.GREEN), true);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}
}
