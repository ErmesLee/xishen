package com.xishen.item;

import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.ItemLore;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;

/**
 * 青神道专属道具「丹青画卷」：长按右键蓄力 1.5 秒对准生物或山水风景采风写生，
 * 绘成带题材与落款的「绘成画卷」，首次描摹新生物或新群系可获得高额青神道熟练度。
 */
public class SketchScrollItem extends Item {
	private static final int DRAW_TICKS = 30; // 1.5 秒运笔写生

	public SketchScrollItem(Properties properties) {
		super(properties);
	}

	@Override
	public int getUseDuration(ItemStack stack, LivingEntity entity) {
		return DRAW_TICKS;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack) {
		return UseAnim.BOW;
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		if (player.getCooldowns().isOnCooldown(this)) {
			return InteractionResultHolder.fail(stack);
		}
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(stack);
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity entity) {
		if (level.isClientSide || !(entity instanceof ServerPlayer player) || !(level instanceof ServerLevel sl)) {
			return stack;
		}

		// 射线检测 24 格内准星是否对准生物
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getViewVector(1.0F);
		Vec3 end = eye.add(look.scale(24.0));
		AABB search = player.getBoundingBox().expandTowards(look.scale(24.0)).inflate(1.2);
		EntityHitResult hit = ProjectileUtil.getEntityHitResult(
				player, eye, end, search, e -> e instanceof LivingEntity && e.isAlive() && !e.isSpectator(), 24.0 * 24.0);

		String subjectKey;
		Component title;
		Component subtitle;
		if (hit != null && hit.getEntity() instanceof LivingEntity target) {
			Entity e = hit.getEntity();
			subjectKey = "entity:" + net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(e.getType());
			title = Component.translatable("item.xishen.finished_painting.entity", target.getDisplayName());
			subtitle = Component.translatable("tooltip.xishen.painting.entity", target.getDisplayName(), player.getDisplayName());
		} else {
			ResourceKey<Biome> biomeKey = level.getBiome(player.blockPosition()).unwrapKey().orElse(null);
			String biomeId = biomeKey == null ? "unknown" : biomeKey.location().toString();
			String biomeLangKey = biomeKey == null ? "unknown"
					: "biome." + biomeKey.location().getNamespace() + "." + biomeKey.location().getPath();
			Component biomeName = Component.translatable(biomeLangKey);
			subjectKey = "biome:" + biomeId;
			title = Component.translatable("item.xishen.finished_painting.landscape", biomeName);
			subtitle = Component.translatable("tooltip.xishen.painting.landscape", biomeName, player.getDisplayName());
		}

		boolean isNewSubject = PathProficiency.recordSketchSubject(player.getUUID(), subjectKey);
		int gain = isNewSubject ? PathValues.QING_PER_NEW_SKETCH : PathValues.QING_PER_REPEAT_SKETCH;
		PathProficiency.gain(player, PathType.QING, gain);

		// 产出带专属落款的「绘成画卷」
		ItemStack finished = new ItemStack(XishenItems.FINISHED_PAINTING);
		finished.set(DataComponents.CUSTOM_NAME, title.copy().withStyle(ChatFormatting.AQUA));
		finished.set(DataComponents.LORE, new ItemLore(List.of(
				subtitle.copy().withStyle(ChatFormatting.GRAY))));

		stack.consume(1, player);
		if (!player.getInventory().add(finished)) {
			player.drop(finished, false);
		}
		player.getCooldowns().addCooldown(this, 100); // 5 秒冷却

		sl.sendParticles(ParticleTypes.SQUID_INK, player.getX(), player.getY() + 1.4, player.getZ(),
				12, 0.35, 0.35, 0.35, 0.04);
		level.playSound(null, player.getX(), player.getY(), player.getZ(),
				SoundEvents.UI_CARTOGRAPHY_TABLE_TAKE_RESULT, SoundSource.PLAYERS, 0.9F, 1.15F);

		String msgKey = isNewSubject ? "message.xishen.painting.new" : "message.xishen.painting.repeat";
		player.displayClientMessage(Component.translatable(msgKey, title, gain).withStyle(ChatFormatting.AQUA), true);
		return stack;
	}
}
