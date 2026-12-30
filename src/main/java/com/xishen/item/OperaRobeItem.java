package com.xishen.item;

import com.xishen.XishenMod;

import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 戏神道通用服饰「戏袍」（胸甲位可穿戴）：
 * <ul>
 *   <li>世界观内戏神道行者通用红金绣纹戏服，并非主角专属外挂，不具备吓退灾厄特权</li>
 *   <li>穿戴后配合「戏面」起腔献艺可额外获得戏神道熟练度并延长登台增益，且提升戏神道各路径的入戏手感</li>
 * </ul>
 */
public class OperaRobeItem extends ArmorItem {
	public static final Holder<ArmorMaterial> MATERIAL = registerMaterial();

	private static Holder<ArmorMaterial> registerMaterial() {
		Map<ArmorItem.Type, Integer> defense = new EnumMap<>(ArmorItem.Type.class);
		defense.put(ArmorItem.Type.BOOTS, 1);
		defense.put(ArmorItem.Type.LEGGINGS, 3);
		defense.put(ArmorItem.Type.CHESTPLATE, 4);
		defense.put(ArmorItem.Type.HELMET, 2);
		defense.put(ArmorItem.Type.BODY, 4);
		ArmorMaterial mat = new ArmorMaterial(
				defense,
				18,
				SoundEvents.ARMOR_EQUIP_LEATHER,
				() -> Ingredient.of(Items.RED_WOOL),
				List.of(new ArmorMaterial.Layer(XishenMod.id("opera_robe"))),
				1.0F,
				0.0F);
		return Registry.registerForHolder(BuiltInRegistries.ARMOR_MATERIAL, XishenMod.id("opera_robe"), mat);
	}

	public OperaRobeItem(Properties properties) {
		super(MATERIAL, ArmorItem.Type.CHESTPLATE, properties);
	}

	/** 判断玩家当前是否穿着戏袍（胸甲栏） */
	public static boolean isWearing(Player player) {
		return player.getItemBySlot(EquipmentSlot.CHEST).is(XishenItems.OPERA_ROBE);
	}
}
