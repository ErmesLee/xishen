package com.xishen.item;

import com.xishen.XishenMod;
import com.xishen.entity.ApocalypseSpec;
import com.xishen.entity.CalamitySpec;
import com.xishen.entity.XishenEntities;

import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.HoeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.SpawnEggItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * 模组物品注册：
 * <ul>
 *   <li>灰石工具 / 血肉工具（各全套 5 件）与血肉船</li>
 *   <li>十四神道专属职业道具（戏面、金疮绷带、清毒药散、刻偶刀、提线木偶、丹青画卷、绘成画卷、铜钱龟甲、狼毫墨笔、引魂香、巫祝铃、细铁撬钩、魅香粉）</li>
 * </ul>
 */
public final class XishenItems {
	private XishenItems() {
	}

	private static final List<Item> ALL = new ArrayList<>();

	// ---------------------------------------------------------------- 灰石工具（石级）

	public static final Item GRAY_STONE_SWORD = reg("gray_stone_sword", new SwordItem(Tiers.STONE,
			new Item.Properties().attributes(SwordItem.createAttributes(Tiers.STONE, 3, -2.4F))));

	public static final Item GRAY_STONE_PICKAXE = reg("gray_stone_pickaxe", new PickaxeItem(Tiers.STONE,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.STONE, 1.0F, -2.8F))));

	public static final Item GRAY_STONE_AXE = reg("gray_stone_axe", new AxeItem(Tiers.STONE,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.STONE, 7.0F, -3.2F))));

	public static final Item GRAY_STONE_SHOVEL = reg("gray_stone_shovel", new ShovelItem(Tiers.STONE,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.STONE, 1.5F, -3.0F))));

	public static final Item GRAY_STONE_HOE = reg("gray_stone_hoe", new HoeItem(Tiers.STONE,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.STONE, -1.0F, -2.0F))));

	// ---------------------------------------------------------------- 血肉工具（木级）

	public static final Item FLESH_SWORD = reg("flesh_sword", new SwordItem(Tiers.WOOD,
			new Item.Properties().attributes(SwordItem.createAttributes(Tiers.WOOD, 3, -2.4F))));

	public static final Item FLESH_PICKAXE = reg("flesh_pickaxe", new PickaxeItem(Tiers.WOOD,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.WOOD, 1.0F, -2.8F))));

	public static final Item FLESH_AXE = reg("flesh_axe", new AxeItem(Tiers.WOOD,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.WOOD, 7.0F, -3.2F))));

	public static final Item FLESH_SHOVEL = reg("flesh_shovel", new ShovelItem(Tiers.WOOD,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.WOOD, 1.5F, -3.0F))));

	public static final Item FLESH_HOE = reg("flesh_hoe", new HoeItem(Tiers.WOOD,
			new Item.Properties().attributes(DiggerItem.createAttributes(Tiers.WOOD, -1.0F, -2.0F))));

	// ---------------------------------------------------------------- 血肉船

	public static final Item FLESH_BOAT = reg("flesh_boat", new FleshBoatItem(new Item.Properties().stacksTo(1)));

	// ---------------------------------------------------------------- 神道专属职业道具

	/** 戏神道：戏面（可戴头上，潜行起腔献艺） */
	public static final Item OPERA_MASK = reg("opera_mask", new OperaMaskItem(new Item.Properties().stacksTo(1)));

	/** 戏神道：戏袍（胸甲位戏道通用红金戏服，强化登台演艺与入戏手感） */
	public static final Item OPERA_ROBE = reg("opera_robe", new OperaRobeItem(new Item.Properties().durability(240)));

	/** 医神道：金疮绷带（受伤时包扎回血/救治他人） */
	public static final Item MEDICAL_BANDAGE = reg("medical_bandage", new MedicalBandageItem(new Item.Properties().stacksTo(16)));

	/** 医神道：清毒药散（驱散有害状态效果） */
	public static final Item HERBAL_POULTICE = reg("herbal_poultice", new HerbalPoulticeItem(new Item.Properties().stacksTo(16)));

	/** 偶神道：刻偶刀（削刻原木制木偶） */
	public static final Item CARVING_KNIFE = reg("carving_knife", new CarvingKnifeItem(new Item.Properties().durability(128)));

	/** 偶神道：提线木偶（放置可操控木偶实体） */
	public static final Item WOODEN_PUPPET = reg("wooden_puppet", new WoodenPuppetItem(new Item.Properties().stacksTo(16)));

	/** 青神道：丹青画卷（长按采风写生） */
	public static final Item SKETCH_SCROLL = reg("sketch_scroll", new SketchScrollItem(new Item.Properties().stacksTo(16)));

	/** 青神道：绘成画卷（写生落款成品） */
	public static final Item FINISHED_PAINTING = reg("finished_painting", new FinishedPaintingItem(new Item.Properties().stacksTo(1)));

	/** 卜神道：铜钱龟甲（摇卦占卜） */
	public static final Item DIVINATION_SHELL = reg("divination_shell", new DivinationShellItem(new Item.Properties().stacksTo(1)));

	/** 书神道：狼毫墨笔（对着书架/讲台研墨抄录） */
	public static final Item CALLIGRAPHY_BRUSH = reg("calligraphy_brush", new CalligraphyBrushItem(new Item.Properties().durability(64)));

	/** 巫神道：引魂香（夜晚/灰界焚香祝祷） */
	public static final Item SPIRIT_INCENSE = reg("spirit_incense", new SpiritIncenseItem(new Item.Properties().stacksTo(16)));

	/** 巫神道：巫祝铃（对着亡灵摇铃超度） */
	public static final Item SHAMAN_BELL = reg("shaman_bell", new ShamanBellItem(new Item.Properties().durability(64)));

	/** 盗神道：细铁撬钩（潜行探囊取物） */
	public static final Item LOCKPICK = reg("lockpick", new LockpickItem(new Item.Properties().durability(32)));

	/** 娼神道：魅香粉（迷心清仇恨脱战） */
	public static final Item ALLURE_INCENSE = reg("allure_incense", new AllureIncenseItem(new Item.Properties().stacksTo(16)));

	/** 鬼嘲深渊特产：五毒酒（五大毒首掉落，饮用后狂暴增益伴随短暂眩晕） */
	public static final Item FIVE_VENOM_WINE = reg("five_venom_wine", new FiveVenomWineItem(new Item.Properties().stacksTo(16)));

	// ---------------------------------------------------------------- 灰界交汇专属道具

	/** 灾厄探测仪（原著第 3/7 章：探测交汇点方位与 96 格内最高灾厄阶位） */
	public static final Item CALAMITY_DETECTOR = reg("calamity_detector", new CalamityDetectorItem(new Item.Properties().stacksTo(1)));

	/** 镇界封印（削弱并提前封堵灰界交汇点，返还经验与熟练度） */
	public static final Item BREACH_SEAL = reg("breach_seal", new BreachSealItem(new Item.Properties().stacksTo(16)));

	/** 赤星引香（主世界主动引动灰界交汇；灰界内使用则引出回程旋涡雏形） */
	public static final Item CRIMSON_BEACON_INCENSE = reg("crimson_beacon_incense", new CrimsonBeaconIncenseItem(new Item.Properties().stacksTo(16)));

	/** 灭世注词卷轴（在灰界领地潜行右键诵念十六字注词召唤对应灭世灾厄） */
	public static final Item APOCALYPSE_SCROLL = reg("apocalypse_scroll", new ApocalypseScrollItem(new Item.Properties()));

	// ---------------------------------------------------------------- 六大灭世灾厄战利品遗物与刷怪蛋

	private static final Map<ApocalypseSpec, Item> APOCALYPSE_RELICS = new EnumMap<>(ApocalypseSpec.class);
	private static final Map<ApocalypseSpec, Item> APOCALYPSE_SPAWN_EGGS = new EnumMap<>(ApocalypseSpec.class);

	static {
		for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
			APOCALYPSE_RELICS.put(spec, reg(spec.relicId, new ApocalypseRelicItem(spec, new Item.Properties())));
			APOCALYPSE_SPAWN_EGGS.put(spec, reg(spec.id + "_spawn_egg", new SpawnEggItem(
					XishenEntities.getApocalypse(spec), spec.eggPrimary, spec.eggSecondary, new Item.Properties())));
		}
	}

	public static Item getApocalypseRelic(ApocalypseSpec spec) {
		return APOCALYPSE_RELICS.get(spec);
	}

	public static Item getApocalypseSpawnEgg(ApocalypseSpec spec) {
		return APOCALYPSE_SPAWN_EGGS.get(spec);
	}

	// ---------------------------------------------------------------- 灰界原生生物刷怪蛋（32 种）

	public static final Item ABYSS_SHADOW_BUG_SPAWN_EGG = reg("abyss_shadow_bug_spawn_egg",
			new SpawnEggItem(XishenEntities.ABYSS_SHADOW_BUG, 0x121216, 0xD81E2E, new Item.Properties()));

	public static final Item CURSED_ABYSSAL_FISH_SPAWN_EGG = reg("cursed_abyssal_fish_spawn_egg",
			new SpawnEggItem(XishenEntities.CURSED_ABYSSAL_FISH, 0x161E24, 0x62E6FF, new Item.Properties()));

	public static final Item SIGH_BONE_HOUND_SPAWN_EGG = reg("sigh_bone_hound_spawn_egg",
			new SpawnEggItem(XishenEntities.SIGH_BONE_HOUND, 0xCFCBC2, 0x4C4A46, new Item.Properties()));

	public static final Item ROT_FLESH_STALK_SPAWN_EGG = reg("rot_flesh_stalk_spawn_egg",
			new SpawnEggItem(XishenEntities.ROT_FLESH_STALK, 0x5C1922, 0xB8323E, new Item.Properties()));

	public static final Item VAIN_HOLLOW_SKIN_SPAWN_EGG = reg("vain_hollow_skin_spawn_egg",
			new SpawnEggItem(XishenEntities.VAIN_HOLLOW_SKIN, 0x9C978D, 0x18171A, new Item.Properties()));

	public static final Item GRAY_MIST_WRAITH_SPAWN_EGG = reg("gray_mist_wraith_spawn_egg",
			new SpawnEggItem(XishenEntities.GRAY_MIST_WRAITH, 0x3A3D42, 0xC8D2DC, new Item.Properties()));

	private static final Map<CalamitySpec, Item> CALAMITY_SPAWN_EGGS = new EnumMap<>(CalamitySpec.class);

	static {
		for (CalamitySpec spec : CalamitySpec.ALL) {
			Item egg = reg(spec.id + "_spawn_egg", new SpawnEggItem(
					XishenEntities.getCalamity(spec), spec.eggPrimary, spec.eggSecondary, new Item.Properties()));
			CALAMITY_SPAWN_EGGS.put(spec, egg);
		}
	}

	public static Item getCalamitySpawnEgg(CalamitySpec spec) {
		return CALAMITY_SPAWN_EGGS.get(spec);
	}

	public static void register() {
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.SPAWN_EGGS).register(entries -> {
			entries.accept(ABYSS_SHADOW_BUG_SPAWN_EGG);
			entries.accept(CURSED_ABYSSAL_FISH_SPAWN_EGG);
			entries.accept(SIGH_BONE_HOUND_SPAWN_EGG);
			entries.accept(ROT_FLESH_STALK_SPAWN_EGG);
			entries.accept(VAIN_HOLLOW_SKIN_SPAWN_EGG);
			entries.accept(GRAY_MIST_WRAITH_SPAWN_EGG);
			for (CalamitySpec spec : CalamitySpec.ALL) {
				entries.accept(CALAMITY_SPAWN_EGGS.get(spec));
			}
			for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
				entries.accept(APOCALYPSE_SPAWN_EGGS.get(spec));
			}
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.FOOD_AND_DRINKS).register(entries -> {
			entries.accept(FIVE_VENOM_WINE);
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.COMBAT).register(entries -> {
			entries.accept(GRAY_STONE_SWORD);
			entries.accept(FLESH_SWORD);
			entries.accept(OPERA_MASK);
			entries.accept(OPERA_ROBE);
			entries.accept(FIVE_VENOM_WINE);
			for (ApocalypseSpec spec : ApocalypseSpec.ALL) {
				entries.accept(APOCALYPSE_RELICS.get(spec));
			}
		});
		ItemGroupEvents.modifyEntriesEvent(CreativeModeTabs.TOOLS_AND_UTILITIES).register(entries -> {
			entries.accept(GRAY_STONE_PICKAXE);
			entries.accept(GRAY_STONE_AXE);
			entries.accept(GRAY_STONE_SHOVEL);
			entries.accept(GRAY_STONE_HOE);
			entries.accept(FLESH_PICKAXE);
			entries.accept(FLESH_AXE);
			entries.accept(FLESH_SHOVEL);
			entries.accept(FLESH_HOE);
			entries.accept(FLESH_BOAT);
			entries.accept(OPERA_MASK);
			entries.accept(OPERA_ROBE);
			entries.accept(MEDICAL_BANDAGE);
			entries.accept(HERBAL_POULTICE);
			entries.accept(CARVING_KNIFE);
			entries.accept(WOODEN_PUPPET);
			entries.accept(SKETCH_SCROLL);
			entries.accept(FINISHED_PAINTING);
			entries.accept(DIVINATION_SHELL);
			entries.accept(CALLIGRAPHY_BRUSH);
			entries.accept(SPIRIT_INCENSE);
			entries.accept(SHAMAN_BELL);
			entries.accept(LOCKPICK);
			entries.accept(ALLURE_INCENSE);
			entries.accept(CALAMITY_DETECTOR);
			entries.accept(BREACH_SEAL);
			entries.accept(CRIMSON_BEACON_INCENSE);
			entries.accept(APOCALYPSE_SCROLL);
		});
	}

	private static Item reg(String name, Item item) {
		Registry.register(BuiltInRegistries.ITEM, XishenMod.id(name), item);
		ALL.add(item);
		return item;
	}
}
