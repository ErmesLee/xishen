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
 * 巫神道专属法器「巫祝铃」：
 * <ul>
 *   <li><b>未觉醒巫神道（凡人阶段）</b>：对着亡灵摇铃诵经祈福，仅为凡俗祭仪演练（无魔法伤害、无击退）</li>
 *   <li><b>已觉醒巫神道（超凡阶段）</b>：摇铃引动魂力，对亡灵造成魔法伤害与镇魂击退</li>
 * </ul>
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
			int wuLv = PathAttachments.get(sp).level(PathType.WU);
			boolean awakenedWu = wuLv >= 1;

			sl.playSound(null, target.getX(), target.getY(), target.getZ(),
					SoundEvents.BELL_BLOCK, SoundSource.PLAYERS, 0.9F, awakenedWu ? 1.35F : 1.1F);

			if (awakenedWu) {
				// 已觉醒巫神道：随阶飙升镇魂法力（3 阶起附带魂火点燃与高额法伤）
				Vec3 push = target.position().subtract(player.position()).normalize();
				target.push(push.x * (0.7 + wuLv * 0.12), 0.25 + wuLv * 0.04, push.z * (0.7 + wuLv * 0.12));
				target.hurt(sl.damageSources().indirectMagic(sp, sp), 3.0F + wuLv * 4.0F);
				if (wuLv >= 3) {
					target.igniteForSeconds(4 + wuLv);
				}
				sl.sendParticles(wuLv >= 3 ? ParticleTypes.SOUL_FIRE_FLAME : ParticleTypes.SOUL,
						target.getX(), target.getY() + 1.0, target.getZ(),
						12 + wuLv * 3, 0.35, 0.5, 0.35, 0.06);
				sp.displayClientMessage(Component.translatable("message.xishen.shaman.exorcised",
						target.getDisplayName(), PathValues.WU_PER_EXORCISE).withStyle(ChatFormatting.DARK_AQUA), true);
			} else {
				// 凡人阶段：仅摇铃祝祷，不具伤害与击退法术
				sl.sendParticles(ParticleTypes.NOTE, target.getX(), target.getY() + 1.8, target.getZ(),
						4, 0.25, 0.2, 0.25, 0.2);
				sp.displayClientMessage(Component.translatable("message.xishen.shaman.chanted",
						target.getDisplayName(), PathValues.WU_PER_EXORCISE).withStyle(ChatFormatting.GRAY), true);
			}

			EquipmentSlot slot = hand == InteractionHand.MAIN_HAND ? EquipmentSlot.MAINHAND : EquipmentSlot.OFFHAND;
			stack.hurtAndBreak(1, player, slot);
			player.getCooldowns().addCooldown(this, Math.max(60, 160 - wuLv * 12));
			PathProficiency.gain(sp, PathType.WU, PathValues.WU_PER_EXORCISE);
		}
		return InteractionResult.sidedSuccess(player.level().isClientSide);
	}
}
