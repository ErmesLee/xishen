package com.xishen.item;

import com.xishen.entity.ApocalypseBossEntity;
import com.xishen.entity.ApocalypseSpec;
import com.xishen.entity.XishenEntities;
import com.xishen.world.GrayRealmBiomeSource;
import com.xishen.world.GrayRealmLayout;
import com.xishen.world.GrayRealmTicker;

import net.minecraft.ChatFormatting;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 灭世注词卷轴（生存召唤六大灭世 Boss）：
 * 在灰界各领地潜行右键诵念对应十六字注词，即可引动该领地的灭世灾厄降临
 * （鬼嘲深渊→嘲灾、禁忌之海→忌灾、叹息旷野→息灾、苦肉浊林→浊灾、虚妄山脉→妄灾、风暴孤岛/高空/灰雾带→思灾）。
 */
public class ApocalypseScrollItem extends Item {
	public ApocalypseScrollItem(Properties properties) {
		super(properties.stacksTo(8).rarity(Rarity.RARE));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.pass(stack);
		}
		if (!player.isShiftKeyDown()) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.apocalypse_scroll.sneak_hint")
						.withStyle(ChatFormatting.DARK_RED), true);
			}
			return InteractionResultHolder.pass(stack);
		}
		if (!level.dimension().equals(GrayRealmTicker.GRAY_REALM)) {
			if (!level.isClientSide && player instanceof ServerPlayer sp) {
				sp.displayClientMessage(Component.translatable("message.xishen.apocalypse_scroll.need_gray_realm")
						.withStyle(ChatFormatting.GRAY), true);
			}
			return InteractionResultHolder.fail(stack);
		}

		if (!level.isClientSide && player instanceof ServerPlayer sp && level instanceof ServerLevel sl) {
			AABB check = sp.getBoundingBox().inflate(128.0D);
			if (!sl.getEntitiesOfClass(ApocalypseBossEntity.class, check, ApocalypseBossEntity::isAlive).isEmpty()) {
				sp.displayClientMessage(Component.translatable("message.xishen.apocalypse_scroll.already_active")
						.withStyle(ChatFormatting.RED), true);
				return InteractionResultHolder.fail(stack);
			}

			String territory = resolveTerritoryAt(sl, sp);
			ApocalypseSpec spec = ApocalypseSpec.forTerritory(territory);
			EntityType<ApocalypseBossEntity> type = XishenEntities.getApocalypse(spec);
			ApocalypseBossEntity boss = type.create(sl);
			if (boss == null) {
				return InteractionResultHolder.fail(stack);
			}

			Vec3 look = sp.getLookAngle();
			double flat = Math.hypot(look.x, look.z);
			double dx = flat > 0.05 ? look.x / flat : 1.0;
			double dz = flat > 0.05 ? look.z / flat : 0.0;
			double sx = sp.getX() + dx * 16.0;
			double sz = sp.getZ() + dz * 16.0;
			double sy = sp.getY() + (spec.flying ? 6.0 : 1.0);

			boss.moveTo(sx, sy, sz, sp.getYRot() + 180.0F, 0.0F);
			sl.addFreshEntity(boss);

			sl.sendParticles(ParticleTypes.EXPLOSION_EMITTER, sx, sy + 1.5, sz, 2, 1.0, 1.0, 1.0, 0.0);
			sl.playSound(null, sp.blockPosition(), SoundEvents.WITHER_SPAWN, SoundSource.HOSTILE, 1.5F, 0.55F);

			for (ServerPlayer nearby : sl.players()) {
				if (nearby.distanceToSqr(boss) <= 128.0D * 128.0D) {
					nearby.sendSystemMessage(Component.translatable("message.xishen.apocalypse.summoned",
							spec.zhName, spec.epithetZh).withStyle(ChatFormatting.DARK_RED, ChatFormatting.BOLD));
				}
			}

			stack.consume(1, player);
			player.getCooldowns().addCooldown(this, 200);
		}
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}

	private static String resolveTerritoryAt(ServerLevel grayLevel, ServerPlayer sp) {
		if (grayLevel.getChunkSource().getGenerator().getBiomeSource() instanceof GrayRealmBiomeSource src) {
			GrayRealmLayout layout = src.layout(grayLevel.getChunkSource().randomState().sampler());
			if (layout.isOnStormIsle(sp.getX(), sp.getY(), sp.getZ()) || sp.getY() >= GrayRealmLayout.STORM_ISLE_Y - 12) {
				return "storm_isle";
			}
			String reg = layout.regionIdAt(sp.getX(), sp.getZ());
			return reg != null ? reg : "storm_isle";
		}
		return "storm_isle";
	}

	@Override
	public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
		tooltip.add(Component.translatable("tooltip.xishen.apocalypse_scroll").withStyle(ChatFormatting.GRAY));
	}
}
