package com.xishen.item;

import com.xishen.entity.PuppetEntity;
import com.xishen.entity.XishenEntities;
import com.xishen.path.PathProficiency;
import com.xishen.path.PathType;
import com.xishen.path.PathValues;

import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/**
 * 偶神道专属道具「提线木偶」：右键地面放置属于自己的木偶实体，可通过右键下达驻守/跟随/巡演指令。
 */
public class WoodenPuppetItem extends Item {
	public WoodenPuppetItem(Properties properties) {
		super(properties);
	}

	@Override
	public InteractionResult useOn(UseOnContext context) {
		Level level = context.getLevel();
		Direction face = context.getClickedFace();
		BlockPos placePos = context.getClickedPos().relative(face);
		Player player = context.getPlayer();
		if (player == null) {
			return InteractionResult.PASS;
		}
		Vec3 center = Vec3.atBottomCenterOf(placePos);
		PuppetEntity puppet = new PuppetEntity(XishenEntities.WOODEN_PUPPET, level);
		puppet.setPos(center.x, center.y, center.z);
		puppet.setYRot(player.getYRot() + 180.0F);
		puppet.setYHeadRot(puppet.getYRot());
		if (!level.noCollision(puppet, puppet.getBoundingBox())) {
			return InteractionResult.FAIL;
		}
		if (!level.isClientSide && player instanceof ServerPlayer sp) {
			puppet.setOwner(sp);
			level.addFreshEntity(puppet);
			level.playSound(null, center.x, center.y, center.z,
					SoundEvents.WOOD_PLACE, SoundSource.PLAYERS, 0.9F, 1.0F);
			ItemStack stack = context.getItemInHand();
			stack.consume(1, player);
			PathProficiency.gain(sp, PathType.OU, PathValues.OU_PER_PLACE);
		}
		return InteractionResult.sidedSuccess(level.isClientSide);
	}
}
