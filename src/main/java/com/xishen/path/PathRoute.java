package com.xishen.path;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;

/**
 * 十四神道下属的 35 条原著/衍生细分路径（支持神道星邀请时按权重随机抽取、拒邀 -50 重刷）。
 *
 * <p>每条路径严格拥有 1~9 阶共 9 个具名技能（1 阶觉醒 → 4 阶展开领域 → 6~8 阶高阶权柄 → 9 阶半神自证），
 * 并分别映射到四大实战维度：
 * <ul>
 *   <li>高武常驻底盘属性（1~9 阶随阶飙升，7~9 阶形成高武压制）</li>
 *   <li>被动与战斗/道具触发（1/2/3/5/6/8/9 阶）</li>
 *   <li>主动按键 {@code R}【神道秘技】、{@code V}【四阶领域】、{@code G}【高阶权柄】</li>
 * </ul>
 */
public enum PathRoute {
	// ======================== 戏神道（4 条原著路径） ========================
	XI_CHAO("xi_chao", PathType.XI, "嘲戏", "Twisted Opera", true, 35,
			StatProfile.AGILE_BURST, SecretStyle.SCARLET_TRICK, DomainStyle.OPERA_CUT, UltimateStyle.SOUL_UMBRELLA,
			PassiveTrait.DEATH_DEFY_AUDIENCE,
			new String[]{
					"千面", "猩红戏法", "织命", "卡", "灾厄化·斩煞",
					"渊鬼度", "红伞纳魂", "戏假情真", "嘲戏半神"
			},
			"陈伶「扭曲戏神道」：以观众期待与红纸灾厄改写剧本，4阶【卡】定格万象、7阶【红伞纳魂】吞魂续战"),
	XI_JINGWU("xi_jingwu", PathType.XI, "京武", "Peking Martial", false, 100,
			StatProfile.BRUISER_STRIKE, SecretStyle.MARTIAL_POSE, DomainStyle.OPERA_STAGE, UltimateStyle.OPERA_FINALE,
			PassiveTrait.AUDIENCE_FURY,
			new String[]{
					"千面", "真我演绎", "描魂", "刀马戏台", "武生登堂",
					"枪挑千军", "戏骨霸体", "京韵震天", "京武半神"
			},
			"李青山「京武」路径：借名将真我入戏，刀马枪挑正面无双，越是众目睽睽战力越暴涨"),
	XI_XINGSHI("xi_xingshi", PathType.XI, "醒狮", "Awakened Lion", false, 100,
			StatProfile.TANK_IMPACT, SecretStyle.LION_ROAR, DomainStyle.LION_FORTUNE, UltimateStyle.GOLDEN_LION,
			PassiveTrait.LION_DODGE,
			new String[]{
					"狮魂初醒", "鼓点震煞", "梅花桩步", "吉凶占", "雄狮咆哮",
					"瑞狮避祸", "金狮踏岳", "狮王威压", "醒狮半神"
			},
			"孙不眠「醒狮」路径：鼓点驱煞、梅花桩腾跃，4阶【吉凶占】趋吉避凶并震慑群魔"),
	XI_MAGICIAN("xi_magician", PathType.XI, "魔术师", "Magician", false, 90,
			StatProfile.TRICKSTER_RANGE, SecretStyle.CUTTING_TRICK, DomainStyle.MIRROR_HOUSE, UltimateStyle.GRAND_ILLUSION,
			PassiveTrait.BLINK_COUNTER,
			new String[]{
					"千面", "切割戏法", "移花接木", "镜屋幻域", "纸牌飞刃",
					"大变活人", "众生戏", "诡术重构", "幻戏半神"
			},
			"梅花J「魔术师」路径：2阶【切割戏法】空间斩断、移形换位，7阶【众生戏】拉众生入局"),

	// ======================== 兵神道（3 条原著路径） ========================
	BING_SHENPAN("bing_shenpan", PathType.BING, "审判", "Judgement", false, 100,
			StatProfile.WARLORD_ARMOR, SecretStyle.ARMORY_STRIKE, DomainStyle.JUDGEMENT_COURT, UltimateStyle.EYE_OF_VERDICT,
			PassiveTrait.ARMOR_SHRED,
			new String[]{
					"铁衣", "械主", "杀戮舞曲", "审判庭", "宗罪判决",
					"裁决之眼", "律法重剑", "极光裁决", "审判半神"
			},
			"韩蒙「审判」路径：铁衣护体、械主御兵，4阶【审判庭】立罪压制，6阶【裁决之眼】天罚斩罪"),
	BING_XIULUO("bing_xiuluo", PathType.BING, "修罗", "Asura", true, 40,
			StatProfile.ASURA_BERSERK, SecretStyle.THUNDER_FINGER, DomainStyle.AVICI_INFERNO, UltimateStyle.SELFLESS_SWORD,
			PassiveTrait.BLOOD_LIFESTEAL,
			new String[]{
					"血衣", "滴血陀", "扼雷指", "无间炼狱", "冥轮夜舞",
					"无我剑", "杀神降世", "血海滔天", "修罗半神"
			},
			"简长生/白起「修罗」路径：血衣越战越狂、扼雷破甲，4阶【无间炼狱】焚尽强敌，6阶【无我剑】横绝八方"),
	BING_TIANLANG("bing_tianlang", PathType.BING, "天狼", "Sirius Wolf", false, 100,
			StatProfile.HUNTER_SPEED, SecretStyle.RAZOR_WIRE, DomainStyle.HUNTING_GROUND, UltimateStyle.WOLF_DEVOUR,
			PassiveTrait.MARK_EXECUTE,
			new String[]{
					"铁衣", "锋丝", "猎瞳", "目野猎场", "狼群狩猎",
					"孤狼绝杀", "裂空锋网", "天狼噬月", "天狼半神"
			},
			"聂雨「天狼」路径：2阶【锋丝】割裂、3阶【猎瞳】锁敌，4阶【目野猎场】全图猎杀"),

	// ======================== 盗神道（3 条原著路径） ========================
	DAO_JIEYUE("dao_jieyue", PathType.DAO, "借月", "Moon Borrower", true, 35,
			StatProfile.PHANTOM_SPEED, SecretStyle.STEAL_LIGHT, DomainStyle.AREA_THEFT, UltimateStyle.YESTERDAY_REVOLVER,
			PassiveTrait.LOOT_AND_STEAL,
			new String[]{
					"盗物", "盗脸", "盗光", "范围盗取", "切割盗取",
					"心蟒", "窃运夺机", "昨日左轮", "盗圣半神"
			},
			"白也/白银之王「借月」路径：盗物盗光、6阶【心蟒】噬心，8阶【昨日左轮】回溯满态六发真伤连射"),
	DAO_NIANXING("dao_nianxing", PathType.DAO, "拈星", "Star Plucker", false, 100,
			StatProfile.PHANTOM_SPEED, SecretStyle.STAR_SNATCH, DomainStyle.AREA_THEFT, UltimateStyle.STARFALL_THEFT,
			PassiveTrait.SHADOW_EVADE,
			new String[]{
					"盗物", "盗脸", "盗光", "范围盗取", "切割盗取",
					"摘星手", "虚空窃步", "星坠窃影", "拈星半神"
			},
			"墨连「拈星」路径：踏虚空窃步、摘星夺宝，专精极速闪避与范围窃取敌方增益"),
	DAO_DAOSHI("dao_daoshi", PathType.DAO, "盗尸", "Corpse Thief", false, 85,
			StatProfile.NECRO_ROGUE, SecretStyle.SOUL_HARVEST, DomainStyle.CORPSE_DOMAIN, UltimateStyle.UNDEAD_LEGION,
			PassiveTrait.KILL_SIPHON,
			new String[]{
					"敛骸", "借尸还魂", "阴步潜行", "尸骸法域", "窃骨强身",
					"亡魂驱使", "盗灵夺魄", "幽冥窃主", "盗尸半神"
			},
			"黄和「盗尸」路径：汲取亡者骸骨之力强身，4阶【尸骸法域】役使亡灵、窃夺敌魂"),

	// ======================== 医神道（3 条原著路径） ========================
	YI_XUETU("yi_xuetu", PathType.YI, "血屠", "Blood Butcher", true, 40,
			StatProfile.BLOOD_VANGUARD, SecretStyle.FLESH_DISSECT, DomainStyle.BLOOD_THEATER, UltimateStyle.BLOOD_REBIRTH,
			PassiveTrait.DEATH_DEFY_REBIRTH,
			new String[]{
					"秘瞳", "血肉解构", "嗜血新生", "血屠手术室", "换血续命",
					"暴血狂屠", "血海再生", "死境涅槃", "血屠半神"
			},
			"楚牧云「血屠」路径：以医入杀、血肉解构，濒死触发【嗜血新生/死境涅槃】逆境暴血狂屠"),
	YI_ZHENYU("yi_zhenyu", PathType.YI, "针语", "Needle Whisper", false, 100,
			StatProfile.MEDIC_BALANCED, SecretStyle.SILVER_NEEDLES, DomainStyle.NEEDLE_SANCTUARY, UltimateStyle.THIRTEEN_NEEDLES,
			PassiveTrait.VENOM_AND_HEAL,
			new String[]{
					"银针渡穴", "封脉定痛", "毒针蚀骨", "针雨杏林", "金针度厄",
					"经脉逆行", "天女散针", "鬼门十三针", "针圣半神"
			},
			"宋木「针语」路径：银针渡穴可救人亦可封脉蚀骨，8阶【鬼门十三针】一念生死"),
	YI_TONGYOU("yi_tongyou", PathType.YI, "通幽", "Soul Healer", false, 100,
			StatProfile.VITAL_GUARDIAN, SecretStyle.LIFE_MEND, DomainStyle.LINGERING_REALM, UltimateStyle.LIFE_REVERSAL,
			PassiveTrait.AURA_REGEN,
			new String[]{
					"悬丝诊脉", "净秽驱瘟", "借寿还阳", "弥留之国", "幽冥药引",
					"死生契阔", "杏林净土", "逆转生死", "通幽半神"
			},
			"韩先生「通幽」路径：专精大范围疗愈与灰蚀净化，4阶【弥留之国】稳固生机、反杀亡灵"),

	// ======================== 青神道（3 条原著路径） ========================
	QING_XIUZHU("qing_xiuzhu", PathType.QING, "绣主", "Embroidery Lord", false, 100,
			StatProfile.ARTISAN_STRIKE, SecretStyle.SILK_BIND, DomainStyle.EMBROIDERY_KINGDOM, UltimateStyle.BLOOD_PAINTING,
			PassiveTrait.SILK_BLEED,
			new String[]{
					"飞针走线", "彩丝缚魂", "绣影成兵", "万物绣国", "锦绣金身",
					"伏魔血图", "千丝镇岳", "山河刺绣", "绣主半神"
			},
			"肖春萍「绣主」路径：4阶【万物绣国】封绘天地万物，6阶【伏魔血图】赤丝伏魔无双"),
	QING_PHOTO("qing_photo", PathType.QING, "摄影师", "Photographer", false, 95,
			StatProfile.TRICKSTER_RANGE, SecretStyle.FLASH_FREEZE, DomainStyle.PANORAMA_FRAME, UltimateStyle.TIME_FILM,
			PassiveTrait.FREEZE_CRIT,
			new String[]{
					"留影定格", "曝光致盲", "暗房显影", "万象取景", "焦距坍缩",
					"剪影替身", "时光胶片", "绝景封存", "留影半神"
			},
			"749局「摄影师」路径：强光曝光致盲定格，4阶【万象取景】定帧压制，7阶【时光胶片】逆转伤势"),
	QING_MANGA("qing_manga", PathType.QING, "漫画家", "Cartoonist", false, 95,
			StatProfile.AGILE_BURST, SecretStyle.INK_SLASH, DomainStyle.INK_SCROLL_DOMAIN, UltimateStyle.INK_LANDSCAPE,
			PassiveTrait.PAINTING_BLESSING,
			new String[]{
					"素描具现", "分镜瞬移", "墨线斩击", "绘卷画域", "橡皮抹除",
					"彩墨狂潮", "泼墨山河", "改写分镜", "丹青半神"
			},
			"杨牧犬「漫画家」路径：分镜瞬步、墨线斩击、橡皮抹除负面状态，7阶【泼墨山河】重绘战场"),

	// ======================== 弈神道（3 条原著路径） ========================
	YIX_QIHUN("yix_qihun", PathType.YIX, "棋魂", "Go Spirit", false, 100,
			StatProfile.TACTICIAN, SecretStyle.ATARI_STRIKE, DomainStyle.TENGEN_BOARD, UltimateStyle.DRAGON_CAPTURE,
			PassiveTrait.WEAKPOINT_MARK,
			new String[]{
					"落子先手", "劫材洞察", "气尽弱点", "天元棋域", "征子封锁",
					"珍珑棋势", "黑白绞杀", "大龙屠尽", "棋圣半神"
			},
			"弈道正统「棋魂」：洞察敌阵气尽弱点，4阶【天元棋域】布7×7棋阵，8阶【大龙屠尽】一子提尽强敌"),
	YIX_SHENGSIPAI("yix_shengsipai", PathType.YIX, "生死牌", "Life-Death Cards", true, 45,
			StatProfile.GAMBLER_CRIT, SecretStyle.FATE_CARD, DomainStyle.CARD_TABLE, UltimateStyle.ROYAL_FLUSH,
			PassiveTrait.GAMBLE_CRIT,
			new String[]{
					"发牌定运", "筹码押注", "诈牌惑敌", "生死牌桌", "底牌翻杀",
					"血筹回命", "命运抽牌", "绝杀同花", "赌圣半神"
			},
			"原著「生死牌」路径：以命押注触发高倍率暴击与回血，4阶【生死牌桌】强行改写胜负"),
	YIX_TOUHU("yix_touhu", PathType.YIX, "投壶", "Pitch-Pot", false, 95,
			StatProfile.TRICKSTER_RANGE, SecretStyle.PIERCING_DART, DomainStyle.PITCHPOT_ARENA, UltimateStyle.ARROW_RAIN,
			PassiveTrait.RANGED_PRECISION,
			new String[]{
					"箭矢校准", "连珠投矢", "穿心急所", "投壶礼域", "百步穿杨",
					"逆矢反击", "箭雨落壶", "必中天矢", "投壶半神"
			},
			"原著「投壶」路径：精准穿心连珠投矢，4阶【投壶礼域】远近必中、漫天箭雨贯敌"),

	// ======================== 书神道（2 条原著路径） ========================
	SHU_ZHIBI("shu_zhibi", PathType.SHU, "执笔人", "Calligrapher", false, 100,
			StatProfile.SCHOLAR_SAGE, SecretStyle.SEAL_CHARACTER, DomainStyle.LAW_POEM_DOMAIN, UltimateStyle.DECREE_WORD,
			PassiveTrait.XP_AND_MENDING,
			new String[]{
					"封字", "文气护身", "墨刃破邪", "律法诗域", "春秋笔伐",
					"文心自修", "言出法随", "镇世文章", "文圣半神"
			},
			"蒲文「执笔人」路径：1阶【封字】落笔「定」石化强敌，经验倍增自修装备，7阶【言出法随】文气镇世"),
	SHU_SHUXIN("shu_shuxin", PathType.SHU, "书信人", "Letter Bearer", false, 95,
			StatProfile.SCHOLAR_MOBILE, SecretStyle.LETTER_BLINK, DomainStyle.LETTER_SPACE, UltimateStyle.CAUSAL_POST,
			PassiveTrait.XP_AND_MENDING,
			new String[]{
					"鸿雁传书", "墨笺标记", "跨空借物", "尺素空间域", "信笺瞬移",
					"绝笔封印", "万里追魂信", "因果寄递", "书信半神"
			},
			"原著「书信人」路径：尺素跨空瞬移追魂，4阶【尺素空间域】空间折跃与远距封镇"),

	// ======================== 力神道（2 条原著路径） ========================
	LI_KAIKEN("li_kaiken", PathType.LI, "开垦者", "Pioneer", false, 100,
			StatProfile.TITAN_MINER, SecretStyle.QUAKE_SLAM, DomainStyle.MOUNTAIN_PRESSURE, UltimateStyle.SHATTER_PEAK,
			PassiveTrait.VEIN_SMASH_IRONBODY,
			new String[]{
					"巨力开山", "碎岩连震", "铜皮铁骨", "山岳重压域", "移山投石",
					"金刚不坏", "崩山裂地", "撼岳神躯", "开垦半神"
			},
			"王锦城/重七「开垦者」路径：极致挖矿连震与山岳重压，4阶【山岳重压域】碾压群魔、移山填海"),
	LI_FATIAN("li_fatian", PathType.LI, "伐天", "Heaven Slayer", true, 40,
			StatProfile.TITAN_DESTROYER, SecretStyle.DRAGON_PUNCH, DomainStyle.HEAVEN_SLAY_DOMAIN, UltimateStyle.FORCE_BREAK_ALL,
			PassiveTrait.UNSTOPPABLE_FORCE,
			new String[]{
					"蛮血沸腾", "破甲狂拳", "绞龙巨力", "伐天战域", "撼天震击",
					"逆命霸体", "碎星重拳", "力破万法", "伐天半神"
			},
			"苗锦绣「伐天」路径：纯粹暴力破法，一力降十会，8阶【力破万法】真伤狂拳横扫 Boss"),

	// ======================== 黄神道（2 条路径） ========================
	HUANG_TIANSI("huang_tiansi", PathType.HUANG, "天司", "Sky Arbiter", true, 40,
			StatProfile.WEATHER_MAGE, SecretStyle.SKY_LIGHTNING, DomainStyle.STORM_DOMAIN, UltimateStyle.NINE_HEAVEN_THUNDER,
			PassiveTrait.HARVEST_AND_STORM,
			new String[]{
					"祈晴呼风", "雷云引电", "甘霖润泽", "天象雷域", "狂雷天罚",
					"风调雨顺", "九霄神雷", "天威镇压", "天司半神"
			},
			"方块Q「天司」路径：执掌天象雷霆与甘霖，4阶【天象雷域】万雷齐降，7阶【九霄神雷】灭杀强敌"),
	HUANG_JIASE("huang_jiase", PathType.HUANG, "稼穑", "Harvest Earth", false, 100,
			StatProfile.EARTH_GUARDIAN, SecretStyle.EARTH_BLOOM, DomainStyle.FERTILE_DOMAIN, UltimateStyle.EARTH_BLESSING,
			PassiveTrait.EARTH_FORTITUDE,
			new String[]{
					"沃土丰收", "固本培元", "五谷丰登", "厚土生机域", "地脉护盾",
					"沧海桑田", "山川赐福", "大地不灭", "厚土半神"
			},
			"黄道正统「稼穑」：收割倍产自动补种、幸运拉满，4阶【厚土生机域】涌出巨额地脉护盾与不灭续航"),

	// ======================== 巧神道（2 条路径） ========================
	QIAO_FENGHE("qiao_fenghe", PathType.QIAO, "缝合家", "Stitcher", false, 100,
			StatProfile.CRAFTER_DURABLE, SecretStyle.STITCH_BIND, DomainStyle.STITCH_WORKSHOP, UltimateStyle.RECONSTRUCT_BODY,
			PassiveTrait.CRAFT_REPAIR_THORNS,
			new String[]{
					"巧手解构", "丝线缝伤", "拼接强躯", "缝合工坊域", "缝影锁敌",
					"躯壳重构", "缝天补裂", "万物拼装", "缝合半神"
			},
			"李尚风「缝合家」路径：解构重组、丝线缝合自身伤势并锁敌，触及距离与抗打能力双双暴涨"),
	QIAO_JIGUAN("qiao_jiguan", PathType.QIAO, "机关师", "Artificer", false, 100,
			StatProfile.CRAFTER_REACH, SecretStyle.AUTO_TURRET_BOLT, DomainStyle.MECHANISM_DOMAIN, UltimateStyle.TRIPLE_TURRET_BARRAGE,
			PassiveTrait.CRAFT_REPAIR_THORNS,
			new String[]{
					"巧匠延距", "鬼斧省材", "自动机弩", "百工机关域", "精钢护甲",
					"连发机匣", "天工炮阵", "永动机心", "巧圣半神"
			},
			"百工「机关师」路径：超远方块/实体交互距离，4阶【百工机关域】自动机弩齐射点杀敌群"),

	// ======================== 偶神道（2 条路径） ========================
	OU_TIXIAN("ou_tixian", PathType.OU, "提线师", "Puppeteer", false, 100,
			StatProfile.CONTROLLER_REACH, SecretStyle.STRING_CONTROL, DomainStyle.PUPPET_THEATER, UltimateStyle.HUNDRED_PUPPETS,
			PassiveTrait.PUPPET_MASTER,
			new String[]{
					"灵丝初成", "偶戏双傀", "灵丝护主", "傀儡剧场域", "丝线割裂",
					"替身丝傀", "牵丝控魂", "百戏提线", "偶圣半神"
			},
			"偶道正统「提线师」：木偶护主迎敌并替主人分摊 50% 伤害，7阶【牵丝控魂】强控敌怪自相残杀"),
	OU_ZHIOU("ou_zhiou", PathType.OU, "纸偶师", "Paper Effigy", false, 95,
			StatProfile.AGILE_BURST, SecretStyle.PAPER_BLADES, DomainStyle.PAPER_PHANTOM_DOMAIN, UltimateStyle.PAPER_SUBSTITUTE,
			PassiveTrait.DEATH_DEFY_PAPER,
			new String[]{
					"剪纸成形", "纸影轻身", "纸兵袭敌", "纸人百鬼域", "纸身化伤",
					"焚纸爆破", "万纸蔽天", "扎纸替命", "纸偶半神"
			},
			"诡秘「纸偶师」路径：万纸飞刃与焚纸爆破，危急时刻【扎纸替命】化作漫天纸屑免死脱身"),

	// ======================== 巫神道（2 条路径） ========================
	WU_JISI("wu_jisi", PathType.WU, "祭司", "Soul Shaman", false, 100,
			StatProfile.MYSTIC_CASTER, SecretStyle.SOUL_FIRE_BELL, DomainStyle.SPIRIT_ALTAR, UltimateStyle.HEAVEN_RITUAL,
			PassiveTrait.NIGHT_GRAY_BOOST,
			new String[]{
					"通灵识幽", "魂火镇煞", "巫铃驱亡", "幽冥祭坛域", "招魂噬敌",
					"魂火护体", "祭天请神", "逆蚀化盾", "大巫半神"
			},
			"巫道正统「祭司」：夜间与灰界全能暴涨，4阶【幽冥祭坛域】魂火雷击噬敌，8阶将灰蚀反转为护盾"),
	WU_GUWU("wu_guwu", PathType.WU, "蛊巫", "Venom Shaman", false, 95,
			StatProfile.MYSTIC_CASTER, SecretStyle.CURSE_SWARM, DomainStyle.MIASMA_DOMAIN, UltimateStyle.PLAGUE_DETONATE,
			PassiveTrait.POISON_IMMUNE_LEECH,
			new String[]{
					"毒蛊入体", "百毒不侵", "噬心毒雾", "万蛊瘴域", "血蛊反哺",
					"咒印连爆", "灭世蛊潮", "生死同蛊", "蛊祖半神"
			},
			"诡秘「蛊巫」路径：免疫剧毒凋零，4阶【万蛊瘴域】叠加咒毒，6阶【咒印连爆】引爆全屏吸血"),

	// ======================== 卜神道（2 条路径） ========================
	BU_GUANXING("bu_guanxing", PathType.BU, "观星", "Stargazer", false, 100,
			StatProfile.FORTUNE_ORACLE, SecretStyle.STAR_REVEAL, DomainStyle.BAGUA_DOMAIN, UltimateStyle.FATE_REWRITE,
			PassiveTrait.FORESIGHT_DODGE,
			new String[]{
					"趋吉避凶", "矿脉真灵", "预判闪避", "八卦窥天域", "凶兆必暴",
					"窥天改命", "星轨锁命", "逆天改运", "天机半神"
			},
			"卜道正统「观星」：高概率预判闪避攻击、6阶【窥天改命】免死瞬移，4阶【八卦窥天域】透视强敌与珍矿"),
	BU_MANGBU("bu_mangbu", PathType.BU, "盲卜", "Blind Diviner", true, 45,
			StatProfile.FORTUNE_ORACLE, SecretStyle.KARMA_REFLECT, DomainStyle.FATE_LINES_DOMAIN, UltimateStyle.DESTINY_JUDGEMENT,
			PassiveTrait.KARMA_COUNTER,
			new String[]{
					"心眼洞察", "破妄识隐", "因果反噬", "命线棋局域", "截断敌运",
					"替厄转伤", "因果必杀", "命运终判", "因果半神"
			},
			"原著瞎子「盲卜」路径：心眼洞察万物，受击触发【因果反噬】双倍奉还，8阶【命运终判】直斩因果"),

	// ======================== 娼神道（2 条原著路径） ========================
	CHANG_CIKE("chang_cike", PathType.CHANG, "刺客", "Shadow Assassin", false, 100,
			StatProfile.ASSASSIN_LETHAL, SecretStyle.SHADOW_STEP, DomainStyle.NIGHT_ASSASSIN_DOMAIN, UltimateStyle.SILENT_EXECUTION,
			PassiveTrait.BACKSTAB_LETHAL,
			new String[]{
					"暗影轻步", "背刺要害", "断喉绝杀", "暗夜刺杀域", "影袭瞬步",
					"致命连斩", "无声暗灭", "影王绝命", "灰王半神"
			},
			"灰王朱玉/崔染「刺客」路径：极致移速与背后斩杀倍率，5阶【影袭瞬步】闪至敌背一击断喉"),
	CHANG_QUNCHANG("chang_qunchang", PathType.CHANG, "群娼", "Crimson Allure", false, 95,
			StatProfile.ALLURE_CONTROL, SecretStyle.CRIMSON_CHARM, DomainStyle.ALLURE_MIRAGE, UltimateStyle.ALL_BESOTTED,
			PassiveTrait.CHARM_LEECH,
			new String[]{
					"红尘迷眼", "魅香清仇", "卯花时刻", "倾城幻域", "挑拨互残",
					"群娼幻影", "众生沉沦", "噬情汲血", "红尘半神"
			},
			"原著「群娼」路径：3阶【卯花时刻】挑动敌群自相残杀，4阶【倾城幻域】令敌手反噬沉沦并大量吸血");

	/** 属性底盘成长模板（9阶满配高武压制：攻击/血量/护甲/移速/功能维度各具锋芒） */
	public enum StatProfile {
		AGILE_BURST,        // 高攻 + 极速 + 攻速 + 高跳
		BRUISER_STRIKE,     // 极高攻 + 高血 + 护甲 + 击退抗性
		TANK_IMPACT,        // 极高血 + 极高甲 + 击退抗性 + 跳跃
		TRICKSTER_RANGE,    // 中高攻 + 移速 + 超远触及 + 幸运
		WARLORD_ARMOR,      // 极高攻 + 极高甲/韧性 + 横扫 + 击退抗性
		ASURA_BERSERK,      // 最高近战攻击 + 极高攻速 + 移速
		HUNTER_SPEED,       // 高攻 + 最高移速 + 实体触及
		PHANTOM_SPEED,      // 高移速 + 极高潜行速 + 摔落豁免 + 幸运
		NECRO_ROGUE,        // 高攻 + 高血 + 潜行速 + 移速
		BLOOD_VANGUARD,     // 最高血量 + 极高攻 + 攻速
		MEDIC_BALANCED,     // 极高血量 + 护甲 + 移速 + 中攻
		VITAL_GUARDIAN,     // 最高血量 + 高护甲韧性 + 击退抗性
		ARTISAN_STRIKE,     // 高攻 + 超远触及 + 高甲
		TACTICIAN,          // 高攻 + 攻速 + 移速 + 幸运
		GAMBLER_CRIT,       // 高攻 + 极高幸运 + 移速
		SCHOLAR_SAGE,       // 中高攻 + 高血 + 触及 + 幸运
		SCHOLAR_MOBILE,     // 中高攻 + 极速 + 跳跃 + 触及
		TITAN_MINER,        // 极致挖掘效率 + 极高血 + 击退抗性 + 极高攻
		TITAN_DESTROYER,    // 最高爆发近战 + 极高血 + 满击退抗性 + 击退
		WEATHER_MAGE,       // 高攻 + 移速 + 高跳 + 摔落豁免 + 幸运
		EARTH_GUARDIAN,     // 极高血 + 极高甲韧 + 极高幸运 + 满抗击退
		CRAFTER_DURABLE,    // 极高甲韧 + 超远方块触及 + 高挖掘 + 高血
		CRAFTER_REACH,      // 最远方块/实体触及 + 极高挖掘 + 高甲
		CONTROLLER_REACH,   // 超远实体触及 + 高血 + 移速
		MYSTIC_CASTER,      // 高血 + 移速 + 高抗性 + 触及
		FORTUNE_ORACLE,     // 最高幸运 + 高移速 + 摔落减免 + 中高攻
		ASSASSIN_LETHAL,    // 极高攻 + 极高移速/潜行速 + 攻速
		ALLURE_CONTROL      // 高移速 + 高攻 + 幸运 + 高血
	}

	/** R 键【神道秘技】类型（1 阶起即可施展，随阶位强化威力） */
	public enum SecretStyle {
		SCARLET_TRICK,      // 猩红戏法：瞬移换位+血纸斩+眩晕
		MARTIAL_POSE,       // 真我演绎：京武横扫重斩+战意爆发
		LION_ROAR,          // 鼓点震煞：醒狮咆哮震飞+驱散负面
		CUTTING_TRICK,      // 切割戏法：远程空间线切割穿透伤害
		ARMORY_STRIKE,      // 械主裁决：铁衣护盾+范围兵器震击
		THUNDER_FINGER,     // 扼雷指：落雷破甲指劲连击
		RAZOR_WIRE,         // 锋丝：前方扇形隐形锋丝割裂+拉拽
		STEAL_LIGHT,        // 盗光：致盲周遭敌怪+自身隐身加速+盗取增益
		STAR_SNATCH,        // 摘星手：远距拉扯敌怪+窃取掉落/回血
		SOUL_HARVEST,       // 敛骸：收割周遭亡气造成暗伤并叠吸收护盾
		FLESH_DISSECT,      // 血肉解构：斩出高额破甲真伤并大幅吸血
		SILVER_NEEDLES,     // 银针渡穴：射出多道封脉银针（定身+毒伤+自愈）
		LIFE_MEND,          // 净秽驱瘟：瞬间大幅自愈+净化负面/灰蚀+震退亡灵
		SILK_BIND,          // 彩丝缚魂：金红绣丝捆绑周遭敌怪并持续流血
		FLASH_FREEZE,       // 留影定格：曝光强光闪盲并彻底定身前方敌怪
		INK_SLASH,          // 墨线斩击：分镜瞬步突进并留墨线斩击
		ATARI_STRIKE,       // 落子先手：标记最近强敌为气尽弱点并瞬发破防一击
		FATE_CARD,          // 发牌定运：随机翻出红桃(回血)/黑桃(暴击雷斩)/方块(巨盾)/梅花(连击)
		PIERCING_DART,      // 连珠投矢：连发三道高伤穿透箭矢
		SEAL_CHARACTER,     // 封字：落笔巨大「定」字石化禁锢前方敌怪并造文气伤
		LETTER_BLINK,       // 信笺瞬移：化作墨笺朝视线瞬移 12 格并震伤落点敌怪
		QUAKE_SLAM,         // 巨力开山：重踏地面引发环形地震波掀飞敌怪
		DRAGON_PUNCH,       // 绞龙巨力：前冲蓄力轰出破盾冲击重拳
		SKY_LIGHTNING,      // 雷云引电：召唤多道天雷精准劈击周遭敌怪
		EARTH_BLOOM,        // 沃土丰收：催熟周围作物并获得厚土护盾与满饱食
		STITCH_BIND,        // 丝线缝伤：缝合自身伤势回血并将敌怪缝锁在原地
		AUTO_TURRET_BOLT,   // 自动机弩：连发追踪机关弩箭点杀周遭敌怪
		STRING_CONTROL,     // 灵丝控魂：操控目标敌怪调转矛头攻击同伴并拉来附近木偶
		PAPER_BLADES,       // 纸兵袭敌：射出漫天纸刃并附加轻身加速
		SOUL_FIRE_BELL,     // 魂火镇煞：爆出灵魂烈焰波重创敌怪（亡灵双倍）
		CURSE_SWARM,        // 噬心毒雾：扩散剧毒凋零蛊雾并回血
		STAR_REVEAL,        // 矿脉真灵：令 32 格敌怪发光并揭示最近珍矿+下击必暴
		KARMA_REFLECT,      // 因果反噬：开启因果反伤护盾（反弹伤害+震退）
		SHADOW_STEP,        // 影袭瞬步：瞬间闪现至视线目标背后造成高额背刺真伤
		CRIMSON_CHARM       // 卯花时刻：绽放绯红迷雾令周围非Boss敌怪立刻内讧互殴
	}

	/** V 键【四阶领域】类型（4 阶正式解锁，7 阶扩大增强，9 阶升华半神领域） */
	public enum DomainStyle {
		OPERA_CUT,          // 【卡】定格万象：大范围强力减速定身敌人，自身极速爆发
		OPERA_STAGE,        // 【刀马戏台】：聚光戏台，范围内按敌人数量大幅叠加战意与吸血
		LION_FORTUNE,       // 【吉凶占】：金色狮域，敌方虚弱失误、己方幸运抗性拉满
		MIRROR_HOUSE,       // 【镜屋幻域】：致盲迷惑敌怪并高频生成镜刃切割
		JUDGEMENT_COURT,    // 【审判庭】：肃穆金光法阵，定罪虚弱+每秒神圣裁决真伤
		AVICI_INFERNO,      // 【无间炼狱】：赤黑修罗火海，高频灼烧+破甲重伤+回血
		HUNTING_GROUND,     // 【目野猎场】：全敌发光显形+流血减速，击杀刷新加速
		AREA_THEFT,         // 【范围盗取】：持续偷取域内敌怪生命/增益并削弱其攻防
		CORPSE_DOMAIN,      // 【尸骸法域】：阴气领域凋零敌怪并持续为玩家叠加吸收盾
		BLOOD_THEATER,      // 【血屠手术室】：猩红解构域，每秒切割敌血反哺玩家生命
		NEEDLE_SANCTUARY,   // 【针雨杏林】：银针天降穿透敌怪，同时持续治疗友军
		LINGERING_REALM,    // 【弥留之国】：翡翠净土，大额群体治疗+清除普通灰蚀+反伤亡灵
		EMBROIDERY_KINGDOM, // 【万物绣国】：彩丝密布禁锢所有敌怪并持续切割
		PANORAMA_FRAME,     // 【万象取景】：灰度取景框冻结域内敌怪动作与投射物
		INK_SCROLL_DOMAIN,  // 【绘卷画域】：水墨长卷减速致盲敌怪、赋予玩家轻身与回血
		TENGEN_BOARD,       // 【天元棋域】：7x7 黑白星阵，敌怪露出弱点，结束时引爆提子斩杀
		CARD_TABLE,         // 【生死牌桌】：高频触发高额命运雷暴与随机护盾暴击
		PITCHPOT_ARENA,     // 【投壶礼域】：自动从空中降下追踪箭雨贯杀域内敌怪
		LAW_POEM_DOMAIN,    // 【律法诗域】：金色文气镇压，禁止敌怪暴走并持续造成文气真伤
		LETTER_SPACE,       // 【尺素空间域】：扭曲空间将敌怪反复拉扯定身并造成虚空伤
		MOUNTAIN_PRESSURE,  // 【山岳重压域】：千钧重力死死压住域内敌怪，无法跳跃并持续压伤
		HEAVEN_SLAY_DOMAIN, // 【伐天战域】：霸体狂战领域，玩家免疫控制且周遭持续爆裂雷震
		STORM_DOMAIN,       // 【天象雷域】：雷云密布，每隔 1.5 秒对域内敌怪降下真实天雷
		FERTILE_DOMAIN,     // 【厚土生机域】：催熟域内作物、源源不断补充吸收盾与生命并击退敌怪
		STITCH_WORKSHOP,    // 【缝合工坊域】：丝线缝锁域内敌怪并持续修补玩家装备与血量
		MECHANISM_DOMAIN,   // 【百工机关域】：浮空机关阵持续向域内敌怪齐射高伤箭矢
		PUPPET_THEATER,     // 【傀儡剧场域】：强化域内木偶狂暴围攻并强制敌怪互殴停滞
		PAPER_PHANTOM_DOMAIN,// 【纸人百鬼域】：漫天纸屑旋风割裂敌怪并给予玩家超高闪避
		SPIRIT_ALTAR,       // 【幽冥祭坛域】：魂火法阵重创亡灵与灰界敌怪并化灰蚀为护盾
		MIASMA_DOMAIN,      // 【万蛊瘴域】：浓烈毒瘴叠加剧毒凋零并持续汲取生命
		BAGUA_DOMAIN,       // 【八卦窥天域】：星盘发光标出 32 格全敌与珍矿，域内攻击必暴
		FATE_LINES_DOMAIN,  // 【命线棋局域】：因果线缠绕，敌怪所造成伤害大部分反弹回自身
		NIGHT_ASSASSIN_DOMAIN,// 【暗夜刺杀域】：深黑迷雾令玩家近乎隐匿，域内背刺伤害翻倍
		ALLURE_MIRAGE       // 【倾城幻域】：绯红幻雾令非Boss敌怪全员内讧、Boss 深度易伤
	}

	/** G 键【高阶权柄】类型（6 阶解锁，7~9 阶毁天灭地级高武杀招） */
	public enum UltimateStyle {
		SOUL_UMBRELLA,      // 【红伞纳魂】：展开血红伞域吞噬周遭敌怪巨量生命转化为满血+巨盾
		OPERA_FINALE,       // 【枪挑千军】：向前冲锋扫出三道毁灭性京武气浪横扫千军
		GOLDEN_LION,        // 【金狮踏岳】：腾空镇岳重击+超级霸体+震慑清空半径 14 格敌群
		GRAND_ILLUSION,     // 【众生戏】：令半径 16 格敌怪全部陷入混乱自残并引爆幻象斩杀
		EYE_OF_VERDICT,     // 【裁决之眼】：向准星与周遭高威胁目标降下巨量神圣天罚光柱斩杀
		SELFLESS_SWORD,     // 【无我剑】：瞬间释放九道修罗剑气风暴无视护甲横扫 Boss 与群怪
		WOLF_DEVOUR,        // 【天狼噬月】：化作银狼虚影连续闪袭范围内所有敌人造成巨量割裂真伤
		YESTERDAY_REVOLVER, // 【昨日左轮】：瞬间回溯至满血满状态、重置 R/V 冷却并连射六发必暴真伤弹
		STARFALL_THEFT,     // 【星坠窃影】：引动星辉坠落打击群敌并强夺大量战利品与护盾
		UNDEAD_LEGION,      // 【盗灵夺魄】：强行抽取周遭所有活体敌怪生机造成巨额凋零真伤并回满血
		BLOOD_REBIRTH,      // 【暴血狂屠】：瞬间补满生命+超额血盾，向四周爆出毁灭性血肉冲击
		THIRTEEN_NEEDLES,   // 【鬼门十三针】：十三道致命金针齐射，重创敌群并瞬间满血净化队友
		LIFE_REVERSAL,      // 【逆转生死】：自身与友军满血+巨额吸收盾+净化，对亡灵造成毁灭圣伤
		BLOOD_PAINTING,     // 【伏魔血图】：铺开巨幅猩红血图，对大范围敌怪施加禁锢+多段超高真伤
		TIME_FILM,          // 【时光胶片】：回溯自身血量与状态并冻结全屏敌人 5 秒
		INK_LANDSCAPE,      // 【泼墨山河】：山河墨浪冲击前方 18 格，击飞重创并免疫远程投射物
		DRAGON_CAPTURE,     // 【大龙屠尽】：直接引爆巨型棋盘提子裁决，对残血/标记目标超高斩杀
		ROYAL_FLUSH,        // 【绝杀同花】：连续抽出五张绝杀天牌轰击敌群（雷/火/冰/真伤/吸血）
		ARROW_RAIN,         // 【箭雨落壶】：在目标区降下 24 支高频破甲神箭覆盖轰炸
		DECREE_WORD,        // 【言出法随】：消耗少量经验立下敕令，大范围定身+清负面+高额文气天罚
		CAUSAL_POST,        // 【万里追魂信】：跨越 24 格直接锁定最远强敌降下空间追魂重击并瞬移收割
		SHATTER_PEAK,       // 【崩山裂地】：引动泰山压顶震爆半径 14 格敌群，附加巨额真伤与击飞
		FORCE_BREAK_ALL,    // 【力破万法】：进入 10 秒半神霸体并轰出粉碎护盾与 Boss 抗性的终极重拳
		NINE_HEAVEN_THUNDER,// 【九霄神雷】：连续召唤 9 道灭世神雷轰击范围内所有敌怪
		EARTH_BLESSING,     // 【山川赐福】：大地复苏，满血满饱食+巨额护盾+幸运爆发+震退全敌
		RECONSTRUCT_BODY,   // 【躯壳重构】：瞬间修复全身耐久+满血护盾+解构震爆周遭敌怪
		TRIPLE_TURRET_BARRAGE,// 【天工炮阵】：三联机关炮阵瞬间齐射 18 发追踪破甲弩箭
		HUNDRED_PUPPETS,    // 【百戏提线】：召齐并狂暴强化所有提线木偶，同时灵丝绞杀半径 14 格敌怪
		PAPER_SUBSTITUTE,   // 【万纸蔽天】：漫天纸刃风暴切割全屏敌怪并赋予长效替命金盾
		HEAVEN_RITUAL,      // 【祭天请神】：召唤幽冥魂火雷暴席卷全场并吸收巨量护盾
		PLAGUE_DETONATE,    // 【灭世蛊潮】：引爆周遭敌怪身上所有负面状态造成成吨真伤与吸血
		FATE_REWRITE,       // 【逆天改运】：10 秒命运庇护（大幅减伤+攻击全暴击+反制敌方增益）
		DESTINY_JUDGEMENT,  // 【命运终判】：对范围内血量最高的 Boss/强敌降下因果终判真伤
		SILENT_EXECUTION,   // 【影王绝命】：瞬隐并连续背刺斩杀半径 12 格内最多 5 名敌人
		ALL_BESOTTED        // 【众生沉沦】：全屏魅惑停滞+深度易伤+抽取所有敌人生命回复己身
	}

	/** 专属常驻被动机制（实战触发，不靠空名字充数） */
	public enum PassiveTrait {
		DEATH_DEFY_AUDIENCE,  // 嘲戏：戴戏面/有观众或 5阶灾厄化时免死脱壳（冷却）
		AUDIENCE_FURY,        // 京武：附近生物越多，攻击额外附带高额戏势真伤
		LION_DODGE,           // 醒狮：受击概率梅花桩闪避并反震击退
		BLINK_COUNTER,        // 魔术师：受击概率切割戏法瞬移闪避并反击
		ARMOR_SHRED,          // 审判：连续命中叠加宗罪破甲真伤
		BLOOD_LIFESTEAL,      // 修罗：攻击高额吸血，血越低伤害越恐怖
		MARK_EXECUTE,         // 天狼：攻击标记猎瞳发光，对低血目标超高斩杀
		LOOT_AND_STEAL,       // 借月：攻击顺走经验/额外战利品并概率盗取增益
		SHADOW_EVADE,         // 拈星：潜行/高移速下极高概率虚空闪避伤害
		KILL_SIPHON,          // 盗尸：击杀生物永久吸取临时吸收盾与力量爆发
		DEATH_DEFY_REBIRTH,   // 血屠：濒死触发「嗜血新生/死境涅槃」满血暴走（冷却）
		VENOM_AND_HEAL,       // 针语：攻击附带封脉中毒/缓慢，同时缓慢回血
		AURA_REGEN,           // 通幽：持续自愈并缩短所有负面状态时长
		SILK_BLEED,           // 绣主：攻击附带彩丝束缚与持续流血伤
		FREEZE_CRIT,          // 摄影师：攻击减速/致盲中的目标必出高额暴击
		PAINTING_BLESSING,    // 漫画家：持有绘成画卷时大幅提升机动并免远程部分伤害
		WEAKPOINT_MARK,       // 棋魂：战斗中自动标记敌怪弱点，击中弱点必暴
		GAMBLE_CRIT,          // 生死牌：每次攻击随机翻倍暴击（最高 2.5 倍）或回血
		RANGED_PRECISION,     // 投壶：弓箭/投射物与远程攻击伤害巨幅飙升
		XP_AND_MENDING,       // 书道：经验获取倍增（最高 +200%）+ 自动缓慢修补附魔装备
		VEIN_SMASH_IRONBODY,  // 开垦者：挖矿连锁震碎同类矿石 + 极低摔落伤害
		UNSTOPPABLE_FORCE,    // 伐天：攻击附带巨额真实破甲与霸体击飞
		HARVEST_AND_STORM,    // 天司：攻击概率引落天雷 + 收割倍产
		EARTH_FORTITUDE,      // 稼穑：收割倍产自动补种 + 踏土/草方块持续回血加甲
		CRAFT_REPAIR_THORNS,  // 巧道：受击反震伤害 + 缓慢自动修复护甲耐久
		PUPPET_MASTER,        // 提线师：木偶护主迎敌 + 6阶起木偶替主人分摊 50% 伤害
		DEATH_DEFY_PAPER,     // 纸偶师：濒死触发「扎纸替命」化纸屑瞬移免死（冷却）
		NIGHT_GRAY_BOOST,     // 祭司：夜间与灰界内全攻击大幅增伤 + 亡灵双倍伤
		POISON_IMMUNE_LEECH,  // 蛊巫：免疫中毒/凋零 + 攻击附毒吸血
		FORESIGHT_DODGE,      // 观星：高概率预判闪避 + 6阶「窥天改命」免死瞬移
		KARMA_COUNTER,        // 盲卜：受击触发因果反噬，将高比例伤害反弹给攻击者
		BACKSTAB_LETHAL,      // 刺客：背后/潜行攻击触发毁灭性断喉倍伤
		CHARM_LEECH           // 群娼：攻击虚弱/魅惑/非注视目标附带高额暴击与吸血
	}

	public static final PathRoute[] ALL = values();

	private final String id;
	private final PathType path;
	private final String zhName;
	private final String enName;
	private final boolean rare;
	private final int weight;
	private final StatProfile statProfile;
	private final SecretStyle secretStyle;
	private final DomainStyle domainStyle;
	private final UltimateStyle ultimateStyle;
	private final PassiveTrait passiveTrait;
	private final String[] skillNames;
	private final String summaryZh;

	PathRoute(String id, PathType path, String zhName, String enName, boolean rare, int weight,
			StatProfile statProfile, SecretStyle secretStyle, DomainStyle domainStyle,
			UltimateStyle ultimateStyle, PassiveTrait passiveTrait,
			String[] skillNames, String summaryZh) {
		this.id = id;
		this.path = path;
		this.zhName = zhName;
		this.enName = enName;
		this.rare = rare;
		this.weight = weight;
		this.statProfile = statProfile;
		this.secretStyle = secretStyle;
		this.domainStyle = domainStyle;
		this.ultimateStyle = ultimateStyle;
		this.passiveTrait = passiveTrait;
		this.skillNames = skillNames;
		this.summaryZh = summaryZh;
	}

	public String id() {
		return this.id;
	}

	public PathType path() {
		return this.path;
	}

	public String zhName() {
		return this.zhName;
	}

	public String enName() {
		return this.enName;
	}

	public boolean isRare() {
		return this.rare;
	}

	public int weight() {
		return this.weight;
	}

	public StatProfile statProfile() {
		return this.statProfile;
	}

	public SecretStyle secretStyle() {
		return this.secretStyle;
	}

	public DomainStyle domainStyle() {
		return this.domainStyle;
	}

	public UltimateStyle ultimateStyle() {
		return this.ultimateStyle;
	}

	public PassiveTrait passiveTrait() {
		return this.passiveTrait;
	}

	/** 1~9 阶对应技能名称（level 为 1-based） */
	public String skillName(int level) {
		int idx = Math.max(0, Math.min(this.skillNames.length - 1, level - 1));
		return this.skillNames[idx];
	}

	public String[] skillNames() {
		return this.skillNames;
	}

	public String summaryZh() {
		return this.summaryZh;
	}

	public String translationKey() {
		return "route.xishen." + this.id;
	}

	/** 获取某条神道下的全部路径 */
	public static List<PathRoute> routesFor(PathType path) {
		List<PathRoute> list = new ArrayList<>();
		if (path == null) {
			return list;
		}
		for (PathRoute route : ALL) {
			if (route.path == path) {
				list.add(route);
			}
		}
		return list;
	}

	/** 获取某条神道的默认兜底路径（兼容旧存档迁移） */
	public static PathRoute defaultFor(PathType path) {
		List<PathRoute> list = routesFor(path);
		return list.isEmpty() ? XI_JINGWU : list.get(0);
	}

	public static PathRoute byId(String id) {
		if (id == null || id.isEmpty()) {
			return null;
		}
		for (PathRoute route : ALL) {
			if (route.id.equals(id)) {
				return route;
			}
		}
		return null;
	}

	/**
	 * 神道星降临时按权重随机抽取一条该神道下的细分路径。
	 * 若玩家刚刚拒邀过某条路径（avoidRoute），且该神道有 2 条以上路径，则优先排除刚拒掉的那条，保证「拒邀 -50 重刷」手感爽快。
	 */
	public static PathRoute rollFor(PathType path, RandomSource random, PathRoute avoidRoute) {
		List<PathRoute> pool = routesFor(path);
		if (pool.isEmpty()) {
			return null;
		}
		if (pool.size() == 1) {
			return pool.get(0);
		}
		List<PathRoute> candidates = new ArrayList<>(pool.size());
		for (PathRoute r : pool) {
			if (r != avoidRoute) {
				candidates.add(r);
			}
		}
		if (candidates.isEmpty()) {
			candidates = pool;
		}
		int totalWeight = 0;
		for (PathRoute r : candidates) {
			totalWeight += r.weight;
		}
		int roll = random.nextInt(totalWeight);
		int acc = 0;
		for (PathRoute r : candidates) {
			acc += r.weight;
			if (roll < acc) {
				return r;
			}
		}
		return candidates.get(candidates.size() - 1);
	}
}
