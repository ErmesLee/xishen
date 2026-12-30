package com.xishen.entity;

import com.xishen.path.PathType;

import net.minecraft.world.BossEvent;

/**
 * 《我不是戏神》1922 章原著「六大灭世灾厄」完整档案（九阶灭世级世界 Boss）：
 *
 * <ol>
 *   <li><b>嘲灾</b>（鬼嘲深渊 · 类心属火）：【鬼嘲深渊的猩红主宰，戏谑命运的无相之王】</li>
 *   <li><b>忌灾</b>（禁忌之海 · 类肾属水）：【沉沦永夜的深海咒影，散播禁忌的溟庞尸骸】</li>
 *   <li><b>息灾</b>（叹息旷野 · 类肺属金）：【咏叹毁灭的旷野歌者，拂散文明的尘埃巨龙】</li>
 *   <li><b>浊灾</b>（苦肉浊林 · 类肝属木）：【苦肉浊林的蠕动霸主，追猎光明的拈花佛陀】</li>
 *   <li><b>妄灾</b>（虚妄山脉 · 痴妄画皮）：【永堕痴妄的原初之母，画皮贪相的欲望图腾】</li>
 *   <li><b>思灾</b>（风暴孤岛 · 类脑奇恒）：【长眠风暴的孤岛梦魇，思绪尽头的诡谲幽魂】</li>
 * </ol>
 */
public enum ApocalypseSpec {
	CHAO(
			"apoc_chao", "chao", "嘲灾", "Apocalyptic Chao",
			"鬼嘲深渊的猩红主宰，戏谑命运的无相之王",
			"ghost_abyss", false,
			1600.0, 34.0, 0.36, 20.0, 12.0, 0.95, 48.0, 600,
			1.45F, 3.20F, 1.35F,
			BossEvent.BossBarColor.RED,
			0x18080D, 0xFF1A36,
			PathType.XI, null,
			"chao_crimson_umbrella"),

	JI(
			"apoc_ji", "ji", "忌灾", "Apocalyptic Ji",
			"沉沦永夜的深海咒影，散播禁忌的溟庞尸骸",
			"forbidden_sea", true,
			1900.0, 32.0, 0.34, 24.0, 14.0, 1.0, 56.0, 650,
			3.80F, 2.75F, 1.75F,
			BossEvent.BossBarColor.BLUE,
			0x09131C, 0x4CE8FF,
			PathType.WU, PathType.BU,
			"ji_abyss_lantern"),

	XI(
			"apoc_xi", "xi", "息灾", "Apocalyptic Xi",
			"咏叹毁灭的旷野歌者，拂散文明的尘埃巨龙",
			"sigh_plain", true,
			1750.0, 35.0, 0.42, 20.0, 12.0, 0.95, 56.0, 620,
			3.50F, 3.00F, 1.65F,
			BossEvent.BossBarColor.WHITE,
			0xD8D4CA, 0x62C8FF,
			PathType.QIAO, null,
			"xi_dust_feather"),

	ZHUO(
			"apoc_zhuo", "zhuo", "浊灾", "Apocalyptic Zhuo",
			"苦肉浊林的蠕动霸主，追猎光明的拈花佛陀",
			"rot_forest", false,
			2100.0, 33.0, 0.24, 22.0, 14.0, 1.0, 48.0, 680,
			3.10F, 4.40F, 1.65F,
			BossEvent.BossBarColor.GREEN,
			0x48101A, 0xE6C24C,
			PathType.LI, null,
			"zhuo_flesh_lotus"),

	WANG(
			"apoc_wang", "wang", "妄灾", "Apocalyptic Wang",
			"永堕痴妄的原初之母，画皮贪相的欲望图腾",
			"vain_range", false,
			1650.0, 34.0, 0.44, 18.0, 12.0, 0.85, 52.0, 620,
			2.25F, 3.30F, 1.45F,
			BossEvent.BossBarColor.PURPLE,
			0x9E8E78, 0xD938FF,
			PathType.QING, PathType.SHU,
			"wang_eye_pelt"),

	SI(
			"apoc_si", "si", "思灾", "Apocalyptic Si",
			"长眠风暴的孤岛梦魇，思绪尽头的诡谲幽魂",
			"storm_isle", true,
			1550.0, 31.0, 0.38, 16.0, 14.0, 1.0, 56.0, 650,
			2.50F, 3.40F, 1.50F,
			BossEvent.BossBarColor.PINK,
			0x10111A, 0xD8E2FF,
			PathType.SHU, PathType.YIX,
			"si_storm_core");

	public static final ApocalypseSpec[] ALL = values();

	public final String id;
	public final String shortKey;
	public final String zhName;
	public final String enName;
	public final String epithetZh;
	public final String territoryId;
	public final boolean flying;
	public final double maxHealth;
	public final double attackDamage;
	public final double moveSpeed;
	public final double armor;
	public final double toughness;
	public final double knockbackRes;
	public final double followRange;
	public final int xpReward;
	public final float hitboxW;
	public final float hitboxH;
	public final float renderScale;
	public final BossEvent.BossBarColor bossBarColor;
	public final int eggPrimary;
	public final int eggSecondary;
	public final PathType counterPathPrimary;
	public final PathType counterPathSecondary;
	public final String relicId;

	ApocalypseSpec(String id, String shortKey, String zhName, String enName, String epithetZh,
			String territoryId, boolean flying,
			double maxHealth, double attackDamage, double moveSpeed, double armor, double toughness,
			double knockbackRes, double followRange, int xpReward,
			float hitboxW, float hitboxH, float renderScale,
			BossEvent.BossBarColor bossBarColor, int eggPrimary, int eggSecondary,
			PathType counterPathPrimary, PathType counterPathSecondary, String relicId) {
		this.id = id;
		this.shortKey = shortKey;
		this.zhName = zhName;
		this.enName = enName;
		this.epithetZh = epithetZh;
		this.territoryId = territoryId;
		this.flying = flying;
		this.maxHealth = maxHealth;
		this.attackDamage = attackDamage;
		this.moveSpeed = moveSpeed;
		this.armor = armor;
		this.toughness = toughness;
		this.knockbackRes = knockbackRes;
		this.followRange = followRange;
		this.xpReward = xpReward;
		this.hitboxW = hitboxW;
		this.hitboxH = hitboxH;
		this.renderScale = renderScale;
		this.bossBarColor = bossBarColor;
		this.eggPrimary = eggPrimary;
		this.eggSecondary = eggSecondary;
		this.counterPathPrimary = counterPathPrimary;
		this.counterPathSecondary = counterPathSecondary;
		this.relicId = relicId;
	}

	public boolean isCounteredBy(PathType path) {
		return path != null && (path == this.counterPathPrimary || path == this.counterPathSecondary);
	}

	public static ApocalypseSpec byKey(String key) {
		if (key == null) {
			return null;
		}
		String k = key.toLowerCase();
		for (ApocalypseSpec spec : ALL) {
			if (spec.shortKey.equals(k) || spec.id.equals(k)) {
				return spec;
			}
		}
		return null;
	}

	public static ApocalypseSpec forTerritory(String regionId) {
		if (regionId == null) {
			return SI;
		}
		return switch (regionId) {
			case "ghost_abyss" -> CHAO;
			case "forbidden_sea" -> JI;
			case "sigh_plain" -> XI;
			case "rot_forest" -> ZHUO;
			case "vain_range" -> WANG;
			default -> SI;
		};
	}
}
