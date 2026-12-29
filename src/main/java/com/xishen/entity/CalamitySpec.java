package com.xishen.entity;

/**
 * 26 种全新《我不是戏神》原著 1~8 阶灰界原生生物档案（与既有 6 种共同组成 32 种灰界生态，不含五大灭世）。
 *
 * <p>严格依据 1922 章原著正文设定：
 * <ul>
 *   <li>鬼嘲深渊（+10）：影子蜈蚣子体、五阶蜈蚣母体、影毒蝎、七阶影子巨蟒/蟾蜍，以及八阶巅峰「五大毒首」</li>
 *   <li>禁忌之海（+6）：咒文鳝鱼（跃击火球）、五阶电光飞鱼、咒文鲶鱼、七阶凛冬海草章鱼、八阶咒文巨人与三眼巨龟</li>
 *   <li>叹息旷野（+4）：四阶骸骨烈马、五阶骨鹰（空中骨刺）、七阶叹息骨狮、八阶骸骨巨兽（全部接入亡灵标签）</li>
 *   <li>苦肉浊林（+3）：二阶血肉藤蔓、五阶苦肉南瓜怪、八阶血肉柳树（致幻幽绿瘴气与残血钻地回血）</li>
 *   <li>虚妄山脉（+2）：三阶虚妄黄皮子、八阶缝合画皮兽（无骨轻盈 + 兽瞳剥离凝视）</li>
 *   <li>常规灰雾带（+1）：五阶灰界黑火巨蜥（软刺反伤 + 黑火焚烧）</li>
 * </ul>
 */
public enum CalamitySpec {
	// ======================== 鬼嘲深渊（+10） ========================
	SHADOW_CENTIPEDE("shadow_centipede", "影子蜈蚣", "Shadow Centipede",
			2, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.CENTIPEDE, CombatKit.PACK_BITE,
			34, 6.5, 0.35, 3, 0.1, 24, 7, 0.95F, 0.55F, 1.0F, 0x101014, 0xC81D2E, true),
	CENTIPEDE_BROODMOTHER("centipede_broodmother", "影子蜈蚣母体", "Centipede Broodmother",
			5, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.CENTIPEDE, CombatKit.BROOD_SPAWN_TENDRIL,
			150, 14.0, 0.31, 10, 0.7, 30, 32, 1.85F, 1.15F, 1.85F, 0x140E14, 0xEE2238, true),
	SHADOW_SCORPION("shadow_scorpion", "影毒蝎", "Shadow Scorpion",
			5, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.SCORPION, CombatKit.VENOM_STING,
			96, 12.0, 0.34, 9, 0.45, 26, 22, 1.35F, 0.95F, 1.15F, 0x15121A, 0xB81834, true),
	SHADOW_PYTHON("shadow_python", "七阶影子巨蟒", "Shadow Abyssal Python",
			7, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.SERPENT, CombatKit.CONSTRICT_VENOM,
			220, 18.0, 0.36, 12, 0.65, 32, 55, 1.55F, 1.05F, 1.45F, 0x0E0E13, 0xE6263A, true),
	SHADOW_TOAD("shadow_toad", "七阶影子蟾蜍", "Shadow Abyssal Toad",
			7, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.TOAD, CombatKit.LEAP_CRUSH_POISON,
			240, 19.0, 0.30, 13, 0.75, 32, 58, 1.85F, 1.45F, 1.35F, 0x141218, 0xD42442, true),

	// 八阶巅峰 · 鬼嘲深渊五大毒首（无特殊 Boss 血条，保留给灭世灾厄）
	VENOM_LORD_CENTIPEDE("venom_lord_centipede", "蜈蚣毒首", "Venom Lord Centipede",
			8, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.CENTIPEDE, CombatKit.LORD_CENTIPEDE_GALE,
			380, 26.0, 0.36, 16, 0.9, 36, 110, 2.25F, 1.40F, 2.25F, 0x1C0A10, 0xFF2233, true),
	VENOM_LORD_TOAD("venom_lord_toad", "蟾蜍毒首", "Venom Lord Toad",
			8, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.TOAD, CombatKit.LORD_TOAD_TONGUE,
			420, 25.0, 0.31, 18, 0.95, 36, 115, 2.55F, 2.05F, 1.85F, 0x180C18, 0xFF3355, true),
	VENOM_LORD_GECKO("venom_lord_gecko", "壁虎毒首", "Venom Lord Gecko",
			8, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.GECKO, CombatKit.LORD_GECKO_AMBUSH,
			340, 27.0, 0.38, 15, 0.75, 36, 108, 1.75F, 1.05F, 1.55F, 0x26262C, 0xE83248, true),
	VENOM_LORD_SCORPION("venom_lord_scorpion", "蝎子毒首", "Venom Lord Scorpion",
			8, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.SCORPION, CombatKit.LORD_SCORPION_PIERCE,
			390, 28.0, 0.35, 18, 0.9, 36, 112, 2.10F, 1.45F, 1.70F, 0x18101C, 0xFF1A40, true),
	VENOM_LORD_SERPENT("venom_lord_serpent", "黑蛇毒首", "Venom Lord Serpent",
			8, Faction.GHOST_ABYSS, MoveKind.GROUND, ModelKind.SERPENT, CombatKit.LORD_SERPENT_STRIKE,
			360, 27.0, 0.40, 15, 0.8, 36, 110, 1.85F, 1.25F, 1.75F, 0x0B0B10, 0xFF2846, true),

	// ======================== 禁忌之海（+6） ========================
	CURSED_EEL("cursed_eel", "咒文鳝鱼", "Cursed Sea Eel",
			2, Faction.FORBIDDEN_SEA, MoveKind.AQUATIC, ModelKind.EEL, CombatKit.EEL_FIRE_LEAP,
			26, 6.0, 1.15, 2, 0.1, 20, 6, 0.75F, 0.45F, 0.95F, 0x121820, 0xFF6B2B, true),
	THUNDER_FLYING_FISH("thunder_flying_fish", "电光飞鱼", "Thunder Flying Fish",
			5, Faction.FORBIDDEN_SEA, MoveKind.FLYING, ModelKind.FLYING_FISH, CombatKit.FLYING_SHOCK,
			88, 11.5, 0.42, 6, 0.25, 28, 22, 1.15F, 0.75F, 1.15F, 0x1A2838, 0x5EE8FF, true),
	CURSED_CATFISH("cursed_catfish", "咒文鲶鱼", "Cursed Abyssal Catfish",
			5, Faction.FORBIDDEN_SEA, MoveKind.AQUATIC, ModelKind.CATFISH, CombatKit.CATFISH_SLAM,
			128, 14.0, 0.95, 9, 0.7, 24, 26, 1.85F, 1.05F, 1.35F, 0x1A2024, 0x62C8E8, true),
	ABYSSAL_KELP_OCTOPUS("abyssal_kelp_octopus", "凛冬海草章鱼", "Winter Kelp Octopus",
			7, Faction.FORBIDDEN_SEA, MoveKind.AQUATIC, ModelKind.OCTOPUS, CombatKit.OCTOPUS_BLACK_LIGHTNING,
			260, 20.0, 0.90, 12, 0.85, 32, 65, 2.35F, 1.95F, 1.65F, 0x121C1A, 0x70F0FF, true),
	CURSED_SEA_GIANT("cursed_sea_giant", "禁忌咒文巨人", "Cursed Sea Giant",
			8, Faction.FORBIDDEN_SEA, MoveKind.GROUND, ModelKind.SEA_GIANT, CombatKit.GIANT_CLUB_QUAKE,
			430, 29.0, 0.29, 18, 1.0, 34, 115, 2.15F, 4.10F, 2.15F, 0x10161E, 0x5CE0FF, true),
	THREE_EYED_SEA_TURTLE("three_eyed_sea_turtle", "深海三眼巨龟", "Three-Eyed Sea Turtle",
			8, Faction.FORBIDDEN_SEA, MoveKind.AQUATIC, ModelKind.TURTLE, CombatKit.TURTLE_FROST_TIDE,
			460, 23.0, 0.78, 22, 1.0, 30, 115, 2.75F, 1.65F, 1.95F, 0x182624, 0x8CF6FF, true),

	// ======================== 叹息旷野（+4，全亡灵） ========================
	BONE_STEED("bone_steed", "骸骨烈马", "Sigh Bone Steed",
			4, Faction.SIGH_PLAIN, MoveKind.GROUND, ModelKind.HORSE, CombatKit.STEED_CHARGE,
			86, 11.5, 0.43, 7, 0.4, 30, 18, 1.35F, 1.65F, 1.15F, 0xD2CEC4, 0x5E5B55, false),
	BONE_EAGLE("bone_eagle", "五阶骨鹰", "Sigh Bone Eagle",
			5, Faction.SIGH_PLAIN, MoveKind.FLYING, ModelKind.EAGLE, CombatKit.EAGLE_BONE_VOLLEY,
			108, 12.5, 0.45, 7, 0.3, 34, 28, 1.55F, 0.95F, 1.35F, 0xDCD8CE, 0x42403C, false),
	SIGH_BONE_LION("sigh_bone_lion", "叹息骨狮", "Sigh Bone Lion",
			7, Faction.SIGH_PLAIN, MoveKind.GROUND, ModelKind.LION, CombatKit.LION_SIGH_ROAR,
			235, 21.0, 0.40, 13, 0.75, 32, 60, 1.65F, 1.55F, 1.40F, 0xE0DBD0, 0x706B62, false),
	SIGH_BONE_BEHEMOTH("sigh_bone_behemoth", "八阶骸骨巨兽", "Sigh Bone Behemoth",
			8, Faction.SIGH_PLAIN, MoveKind.GROUND, ModelKind.BEHEMOTH, CombatKit.BEHEMOTH_TRAMPLE,
			440, 30.0, 0.34, 18, 1.0, 36, 118, 2.35F, 2.75F, 1.95F, 0xCFCAC0, 0x2C2A28, false),

	// ======================== 苦肉浊林（+3） ========================
	FLESH_TENDRIL("flesh_tendril", "血肉藤蔓", "Rot Flesh Tendril",
			2, Faction.ROT_FOREST, MoveKind.ROOTED, ModelKind.TENDRIL, CombatKit.TENDRIL_SNARE,
			38, 6.5, 0.0, 4, 1.0, 14, 7, 0.75F, 1.45F, 0.95F, 0x541820, 0x9C2C3A, false),
	ROT_FLESH_PUMPKIN("rot_flesh_pumpkin", "苦肉南瓜怪", "Rot Flesh Pumpkin",
			5, Faction.ROT_FOREST, MoveKind.GROUND, ModelKind.PUMPKIN, CombatKit.PUMPKIN_MIASMA_ROLL,
			124, 13.0, 0.29, 9, 0.65, 24, 24, 1.35F, 1.35F, 1.25F, 0x6E2218, 0x6CE068, false),
	ROT_FLESH_WILLOW("rot_flesh_willow", "八阶血肉柳树", "Rot Flesh Willow",
			8, Faction.ROT_FOREST, MoveKind.ROOTED, ModelKind.WILLOW, CombatKit.WILLOW_MIASMA_BURROW,
			450, 26.0, 0.0, 18, 1.0, 26, 118, 2.15F, 3.85F, 2.05F, 0x4A121C, 0x62E678, false),

	// ======================== 虚妄山脉（+2） ========================
	VAIN_WEASEL_SKIN("vain_weasel_skin", "虚妄黄皮子", "Vain Weasel Skin",
			3, Faction.VAIN_RANGE, MoveKind.GROUND, ModelKind.WEASEL, CombatKit.WEASEL_HALLUCINATE,
			46, 8.0, 0.39, 3, 0.1, 26, 10, 0.85F, 0.75F, 1.0F, 0xB8A67C, 0x18171A, false),
	VAIN_STITCHED_BEHEMOTH("vain_stitched_behemoth", "八阶缝合画皮兽", "Vain Stitched Behemoth",
			8, Faction.VAIN_RANGE, MoveKind.GROUND, ModelKind.STITCHED_SKIN, CombatKit.SKIN_PEEL_GAZE,
			395, 27.0, 0.37, 15, 0.85, 36, 114, 1.95F, 2.85F, 1.85F, 0xABA395, 0x141318, true),

	// ======================== 常规灰雾带（+1） ========================
	BLACKFIRE_LIZARD("blackfire_lizard", "灰界黑火巨蜥", "Gray Blackfire Lizard",
			5, Faction.GRAY_FOG, MoveKind.GROUND, ModelKind.LIZARD, CombatKit.LIZARD_BLACKFIRE,
			135, 14.0, 0.35, 10, 0.55, 28, 28, 1.65F, 1.05F, 1.35F, 0x222026, 0xFF5522, true);

	public enum Faction {
		GHOST_ABYSS, FORBIDDEN_SEA, SIGH_PLAIN, ROT_FOREST, VAIN_RANGE, GRAY_FOG
	}

	public enum MoveKind {
		GROUND, AQUATIC, FLYING, ROOTED
	}

	public enum ModelKind {
		CENTIPEDE, SCORPION, SERPENT, TOAD, GECKO,
		EEL, FLYING_FISH, CATFISH, OCTOPUS, SEA_GIANT, TURTLE,
		HORSE, EAGLE, LION, BEHEMOTH,
		TENDRIL, PUMPKIN, WILLOW,
		WEASEL, STITCHED_SKIN, LIZARD
	}

	public enum CombatKit {
		PACK_BITE, BROOD_SPAWN_TENDRIL, VENOM_STING, CONSTRICT_VENOM, LEAP_CRUSH_POISON,
		LORD_CENTIPEDE_GALE, LORD_TOAD_TONGUE, LORD_GECKO_AMBUSH, LORD_SCORPION_PIERCE, LORD_SERPENT_STRIKE,
		EEL_FIRE_LEAP, FLYING_SHOCK, CATFISH_SLAM, OCTOPUS_BLACK_LIGHTNING, GIANT_CLUB_QUAKE, TURTLE_FROST_TIDE,
		STEED_CHARGE, EAGLE_BONE_VOLLEY, LION_SIGH_ROAR, BEHEMOTH_TRAMPLE,
		TENDRIL_SNARE, PUMPKIN_MIASMA_ROLL, WILLOW_MIASMA_BURROW,
		WEASEL_HALLUCINATE, SKIN_PEEL_GAZE, LIZARD_BLACKFIRE
	}

	public static final CalamitySpec[] ALL = values();

	public final String id;
	public final String zhName;
	public final String enName;
	public final int tier;
	public final Faction faction;
	public final MoveKind moveKind;
	public final ModelKind modelKind;
	public final CombatKit combatKit;
	public final double maxHealth;
	public final double attackDamage;
	public final double moveSpeed;
	public final double armor;
	public final double knockbackRes;
	public final double followRange;
	public final int xpReward;
	public final float hitboxW;
	public final float hitboxH;
	public final float renderScale;
	public final int eggPrimary;
	public final int eggSecondary;
	public final boolean hasGlowLayer;

	CalamitySpec(String id, String zhName, String enName, int tier, Faction faction, MoveKind moveKind,
			ModelKind modelKind, CombatKit combatKit, double maxHealth, double attackDamage, double moveSpeed,
			double armor, double knockbackRes, double followRange, int xpReward,
			float hitboxW, float hitboxH, float renderScale, int eggPrimary, int eggSecondary, boolean hasGlowLayer) {
		this.id = id;
		this.zhName = zhName;
		this.enName = enName;
		this.tier = tier;
		this.faction = faction;
		this.moveKind = moveKind;
		this.modelKind = modelKind;
		this.combatKit = combatKit;
		this.maxHealth = maxHealth;
		this.attackDamage = attackDamage;
		this.moveSpeed = moveSpeed;
		this.armor = armor;
		this.knockbackRes = knockbackRes;
		this.followRange = followRange;
		this.xpReward = xpReward;
		this.hitboxW = hitboxW;
		this.hitboxH = hitboxH;
		this.renderScale = renderScale;
		this.eggPrimary = eggPrimary;
		this.eggSecondary = eggSecondary;
		this.hasGlowLayer = hasGlowLayer;
	}

	public boolean isVenomLord() {
		return this == VENOM_LORD_CENTIPEDE || this == VENOM_LORD_TOAD || this == VENOM_LORD_GECKO
				|| this == VENOM_LORD_SCORPION || this == VENOM_LORD_SERPENT;
	}
}
