package com.xishen.item;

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
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;

/**
 * 巫神道专属法器「巫祝铃」：对着亡灵生物右键摇铃镇魂超度（8 秒冷却），
 * 施加魂震击退与微弱镇魂伤害，并积累巫神道熟练度。
 */
public class ShamanBellItem extends Item {
	public ShamanBellItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult interactLivingEntity(ItemStack stack, Player player, LivingEntity target, InteractionHand hand) {
		if (!target.isAlive() || !target.getType().is(EntityTypeTags.UNDEAD)) {
			return InteractionResult.PASS;
		}
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResult.FAIL;
		}
		if (!player.level().isClientSide && player instanceof ServerPlayer sp
				&& player.level() instanceof ServerLevel sl) {
			Vec3 push = target.position().subtract(player.position()).normalize();
			target.push(push.x * 0.7, 0.25, push.z * 0.7);
			target.hurt(sl.damageSources().magic(), 2.0F);

			sl.sendParticles(ParticleTypes.SOUL, target.getX(), target.getY() + 1.0, target.getZ(),
					12, 0.35, 0.5, 0.35, 0.06);
			sl.playSound(null, target.getX(), target.getY(), target.getZ(),
					SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.9F, 1.35F);

			EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			stack.hurtAndBreak(1, player, slot);
			player.getCooldowns().addCooldown(this, 160); // 8 秒冷却

			PathProficiency.gain(sp, PathType.WU, PathValues.WU_PER_EXORCISE);
			sp.displayClientMessage(Component.translatable("message.xishen.shaman.exorcised",
					target.getDisplayName(), PathValues.WU_PER_EXORCISE).withStyle(ChatFormatting.DARK_AQUA), true);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}
}
