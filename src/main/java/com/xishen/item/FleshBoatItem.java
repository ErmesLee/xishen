package com.xishen.item;

import com.xishen.entity.FleshBoat;
import com.xishen.entity.XishenEntities;

import net.minecraft.core.BlockPos;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySelector;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

import java.util.List;
import java.util.function.Predicate;

/**
 * 血肉船物品：对齐原版 {@code BoatItem} 放置逻辑（含实体阻挡校验与创造模式不扣物品）。
 */
public class FleshBoatItem extends Item {
	private static final Predicate<Entity> ENTITY_PREDICATE =
			EntitySelector.NO_SPECTATORS.and(Entity::isPickable);

	public FleshBoatItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
		ItemStack stack = player.getItemInHand(hand);
		HitResult hit = getPlayerPOVHitResult(level, player, ClipContext.Fluid.ANY);
		if (hit.getType() == HitResult.Type.MISS) {
			return InteractionResultHolder.pass(stack);
		}
		Vec3 view = player.getViewVector(1.0F);
		List<Entity> blocking = level.getEntities(player,
				player.getBoundingBox().expandTowards(view.scale(5.0D)).inflate(1.0D), ENTITY_PREDICATE);
		if (!blocking.isEmpty()) {
			Vec3 eyePos = player.getEyePosition();
			for (Entity entity : blocking) {
				AABB box = entity.getBoundingBox().inflate(entity.getPickRadius());
				if (box.contains(eyePos)) {
					return InteractionResultHolder.pass(stack);
				}
			}
		}
		if (hit.getType() != HitResult.Type.BLOCK) {
			return InteractionResultHolder.pass(stack);
		}

		Vec3 location = hit.getLocation();
		FleshBoat boat = new FleshBoat(XishenEntities.FLESH_BOAT, level);
		boat.setPos(location.x, location.y, location.z);
		boat.setYRot(player.getYRot());
		if (!level.noCollision(boat, boat.getBoundingBox())) {
			return InteractionResultHolder.fail(stack);
		}
		if (!level.isClientSide) {
			level.addFreshEntity(boat);
			level.gameEvent(player, GameEvent.ENTITY_PLACE, BlockPos.containing(location));
			stack.consume(1, player);
			level.playSound(null, location.x, location.y, location.z,
					SoundEvents.BOAT_PADDLE_WATER, SoundSource.NEUTRAL, 1.0F, 1.0F);
		}
		player.awardStat(Stats.ITEM_USED.get(this));
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide());
	}
}
