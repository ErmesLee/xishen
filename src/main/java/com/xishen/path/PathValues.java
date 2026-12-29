package com.xishen.path;

/**
 * 十四神道熟练度的所有数值集中在这里，调平衡只改这个文件。
 */
public final class PathValues {
	private PathValues() {
	}

	// ---------------- 保留的四大直觉行为（力 / 兵 / 黄 / 巧）

	/** 挖任意方块 → 力 */
	public static final int LI_PER_BLOCK = 1;
	/** 普通正面击杀 → 兵 */
	public static final int BING_PER_KILL = 3;
	/** 收割成熟作物 → 黄 */
	public static final int HUANG_PER_CROP = 1;
	/** 与村民交易一次 → 黄 */
	public static final int HUANG_PER_TRADE = 2;
	/** 取走合成成品 → 巧 */
	public static final int QIAO_PER_CRAFT = 2;
	/** 真实放置方块 → 巧 */
	public static final int QIAO_PER_PLACE = 1;

	// ---------------- 十条神道的专属自定义交互与真实行为

	/** 戏面当众起腔献艺基础喝彩（按观众数额外加分） → 戏 */
	public static final int XI_PER_PERFORM_BASE = 3;
	/** 戴戏面残血反杀（生命 ≤ 40%）赢得满堂喝彩 → 戏 */
	public static final int XI_PER_CLUTCH_KILL = 8;
	/** 戴戏面陷阵围攻击杀赢得喝彩 → 戏 */
	public static final int XI_PER_DRAMATIC_KILL = 6;

	/** 金疮绷带受伤自救 → 医 */
	public static final int YI_PER_HEAL_SELF = 4;
	/** 金疮绷带救治受伤生物/队友 → 医 */
	public static final int YI_PER_HEAL_OTHER = 6;
	/** 清毒药散驱散负面状态 → 医 */
	public static final int YI_PER_CURE = 6;

	/** 棋盘破除一道围棋吃子残局 → 弈 */
	public static final int YIX_PER_GO_PUZZLE = 6;

	/** 刻偶刀削原木造素胚木偶 → 偶 */
	public static final int OU_PER_CARVE = 3;
	/** 放置提线木偶实体 → 偶 */
	public static final int OU_PER_PLACE = 4;
	/** 下达提线操控指令 → 偶 */
	public static final int OU_PER_COMMAND = 3;
	/** 木板修补受损木偶 → 偶 */
	public static final int OU_PER_REPAIR = 4;

	/** 丹青画卷首次描摹新生物/新群系 → 青 */
	public static final int QING_PER_NEW_SKETCH = 8;
	/** 丹青画卷重复题材写生 → 青 */
	public static final int QING_PER_REPEAT_SKETCH = 2;

	/** 铜钱龟甲摇卦占卜 → 卜 */
	public static final int BU_PER_DIVINE = 6;
	/** 卦象指引矿脉应验（抵近所卜方位） → 卜 */
	public static final int BU_PER_OMEN_FULFILLED = 4;
	/** 首次踏足全新群系 → 卜 */
	public static final int BU_PER_NEW_BIOME = 3;

	/** 狼毫墨笔研读抄录书架 → 书 */
	public static final int SHU_PER_BOOKSHELF_STUDY = 4;
	/** 狼毫墨笔研读含书讲台 → 书 */
	public static final int SHU_PER_LECTERN_STUDY = 6;
	/** 真正消耗经验完成附魔 → 书 */
	public static final int SHU_PER_REAL_ENCHANT = 5;
	/** 书与笔正式签字成书 → 书 */
	public static final int SHU_PER_SIGN_BOOK = 10;

	/** 夜晚焚烧引魂香祝祷 → 巫 */
	public static final int WU_PER_INCENSE_NIGHT = 5;
	/** 灰界焚烧引魂香祝祷 → 巫 */
	public static final int WU_PER_INCENSE_GRAY = 8;
	/** 巫祝铃超度亡灵 → 巫 */
	public static final int WU_PER_EXORCISE = 5;
	/** 酿造台取出真正酿好的药水 → 巫 */
	public static final int WU_PER_REAL_BREW = 4;

	/** 首次开启自然遗迹/地牢战利品箱 → 盗 */
	public static final int DAO_PER_LOOT_CHEST = 8;
	/** 细铁撬钩潜行探囊取物得手 → 盗 */
	public static final int DAO_PER_PICKPOCKET = 6;
	/** 探囊失手惊动目标（少量手法积累） → 盗 */
	public static final int DAO_PER_PICKPOCKET_FAIL = 1;

	/** 魅香粉迷心清仇恨脱战 → 娼 */
	public static final int CHANG_PER_ALLURE = 5;
	/** 潜行击杀 → 娼 */
	public static final int CHANG_PER_SNEAK_KILL = 5;
	/** 背后/未警觉伏杀 → 娼 */
	public static final int CHANG_PER_BACKSTAB_KILL = 7;

	// ---------------- 神道星邀请与创造调试

	/** 拒绝神道星邀请时扣除的职业熟练度（之后需重新积累到 100 再次触发邀请） */
	public static final int DECLINE_INVITE_PENALTY = 50;

	/** 创造模式面板点击「+」每次增加的熟练度（仅用于调试） */
	public static final int CREATIVE_PROFICIENCY_STEP = 10;
}
