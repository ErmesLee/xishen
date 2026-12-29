package com.xishen.item;

import com.xishen.XishenMod;
import com.xishen.path.PathAttachments;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/**
 * 医神道专属道具「清毒药散」：
 * <ul>
 *   <li><b>未觉醒医神道（凡人阶段）</b>：普通草药仅可解中毒、饥饿、反胃、虚弱、缓慢等凡俗病痛，无法驱散凋零/灰蚀等超凡侵蚀</li>
 *   <li><b>已觉醒医神道（超凡阶段）</b>：升格为神医药散，亦可驱散凋零、黑暗与普通灰蚀（边界灰蚀仍不可驱散）</li>
 * </ul>
 */
public class HerbalPoulticeItem extends Item {
	public HerbalPoulticeItem(Properties properties) {
		super(properties);
	}

	private static boolean isMundaneAilment(Holder<MobEffect> holder) {
		return holder.equals(MobEffects.POISON)
				|| holder.equals(MobEffects.HUNGER)
				|| holder.equals(MobEffects.CONFUSION)
				|| holder.equals(MobEffects.WEAKNESS)
				|| holder.equals(MobEffects.MOVEMENT_SLOWDOWN)
				|| holder.equals(MobEffects.DIG_SLOWDOWN)
				|| holder.equals(MobEffects.BLINDNESS);
	}

	private static Holder<MobEffect> findCurableHarmful(LivingEntity patient, boolean awakenedYi) {
		for (MobEffectInstance inst : patient.getActiveEffects()) {
			Holder<MobEffect> holder = inst.getEffect();
			MobEffect effect = holder.value();
			if (effect.getCategory() != MobEffectCategory.HARMFUL || effect == XishenMod.GRAY_EROSION_EDGE) {
				continue;
			}
			if (awakenedYi || isMundaneAilment(holder)) {
				return holder;
			}
		}
		return null;
	}

	private boolean cure(ServerPlayer doctor, LivingEntity patient, ItemStack stack) {
		int yiLv = PathAttachments.get(doctor).level(PathType.YI);
		boolean awakenedYi = yiLv >= 1;
		Holder<MobEffect> targetEffect = findCurableHarmful(patient, awakenedYi);
		if (targetEffect == null) {
			return false;
		}
		if (yiLv >= 3) {
			// 3 阶起【妙手回春】：一次净化全部可驱散负面状态并附加伤害吸收护盾
			for (MobEffectInstance inst : new java.util.ArrayList<>(patient.getActiveEffects())) {
				Holder<MobEffect> h = inst.getEffect();
				MobEffect ef = h.value();
				if (ef.getCategory() == MobEffectCategory.HARMFUL && ef != XishenMod.GRAY_EROSION_EDGE) {
					patient.removeEffect(h);
				}
			}
			float shield = 4.0F + yiLv * 1.5F;
			patient.setAbsorptionAmount(Math.max(patient.getAbsorptionAmount(), shield));
		} else {
			patient.removeEffect(targetEffect);
		}
		patient.heal(2.0F + yiLv * 1.5F);
		stack.consume(1, doctor);
		doctor.getCooldowns().addCooldown(this, Math.max(15, 40 - yiLv * 3));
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
		boolean awakenedYi = PathAttachments.get(player).isChosen(PathType.YI);
		if (findCurableHarmful(player, awakenedYi) == null) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				boolean hasSupernatural = findCurableHarmful(player, true) != null;
				sp.displayClientMessage(Component.translatable(
						hasSupernatural ? "message.xishen.medicine.supernatural_ailment" : "message.xishen.medicine.no_ailment")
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
		boolean awakenedYi = PathAttachments.get(player).isChosen(PathType.YI);
		if (findCurableHarmful(target, awakenedYi) == null) {
			return InteractionResult.PASS;
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp) {
			cure(sp, target, stack);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}
}
