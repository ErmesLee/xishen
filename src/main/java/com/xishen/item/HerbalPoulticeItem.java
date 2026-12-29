package com.xishen.item;

import com.xishen.XishenMod;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 医神道专属道具「清毒药散」：驱散自身或目标身上 1 个有害负面效果（边界灰蚀除外），并积累医神道熟练度。
 */
public class HerbalPoulticeItem extends Item {
	public HerbalPoulticeItem(Properties properties) {
		super(properties);
	}

	private static Holder<MobEffect> findCurableHarmful(LivingEntity entity) {
		for (MobEffectInstance inst : entity.getActiveEffects()) {
			MobEffect effect = inst.getEffect().value();
			if (effect.getCategory() == MobEffectCategory.HARMFUL && effect != XishenMod.GRAY_EROSION_EDGE) {
				return inst.getEffect();
			}
		}
		return null;
	}

	private boolean cure(ServerPlayer doctor, LivingEntity patient, ItemStack stack) {
		Holder<MobEffect> targetEffect = findCurableHarmful(patient);
		if (targetEffect == null) {
			return false;
		}
		patient.removeEffect(targetEffect);
		patient.heal(2.0F);
		stack.consume(1, doctor);
		doctor.getCooldowns().addCooldown(this, 40);
		if (patient.level() instanceof ServerLevel sl) {
			sl.sendParticles(ParticleTypes.HAPPY_VILLAGER,
					patient.getX(), patient.getY() + 1.1, patient.getZ(),
					10, 0.4, 0.5, 0.4, 0.05);
			sl.playSound(null, patient.getX(), patient.getY(), patient.getZ(),
					SoundEvents.BREWING_STAND_BREW, SoundSource.PLAYERS, 0.7F, 1.4F);
		}
		PathProficiency.gain(doctor, PathType.YI, PathValues.YI_PER_CURE);
		doctor.displayClientMessage(Component.translatable("message.xishen.medicine.cured",
				targetEffect.value().getDisplayName()).withStyle(ChatFormatting.GREEN), true);
		return true;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (findCurableHarmful(player) == null) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.medicine.no_ailment")
						.withStyle(ChatFormatting.GRAY), true);
			}
			return InteractionResultHolder.pass(stack);
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			cure(sp, sp, stack);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (findCurableHarmful(target) == null) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
			cure(sp, target, stack);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}
}
