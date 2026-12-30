package com.xishen.path;

import net.minecraft.util.RandomSource;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/**
 * 十四神道下属的 41 条《我不是戏神》1922 章原著世界观细分路径（支持神道星邀请按权重随机抽取、拒邀 -50 重刷）。
 *
 * <p>设计原则：玩家均为独立步入超凡的个体，并非原著主角本人；所有路径均为世界观内可觉醒的独立途径
 * （【扭曲戏神道】仅作为极低权重的灰界异常变异彩蛋路径保留，不绑定主角身份、不附带吓退灾厄特权）。
 * 兼容全部历史路径 ID 映射，确保旧存档无缝迁移。
 */
public enum PathRoute {
	// ======================== 戏神道（4 条人类路径 + 1 条极低概率异常彩蛋） ========================
	XI_JINGWU("xi_jingwu", PathType.XI, "京武", "Peking Martial", false, 100,
			StatProfile.BRUISER_STRIKE, SecretStyle.MARTIAL_POSE, DomainStyle.OPERA_STAGE, UltimateStyle.OPERA_FINALE,
			PassiveTrait.AUDIENCE_FURY,
			new String[]{
					"千面", "真我演绎", "描魂", "将魂戏台", "袖手拨天",
					"枪挑千军", "戏骨霸体", "京韵震天", "京武半神"
			},
			"戏神道【京武】路径：借名将真我入戏，刀马枪挑正面无双，5阶【袖手拨天】共鸣角色爆发惊人战力"),
	XI_XINGSHI("xi_xingshi", PathType.XI, "醒狮", "Awakened Lion", false, 100,
			StatProfile.TANK_IMPACT, SecretStyle.LION_ROAR, DomainStyle.LION_FORTUNE, UltimateStyle.GOLDEN_LION,
			PassiveTrait.LION_DODGE,
			new String[]{
					"千面", "狮魂初醒", "描魂", "吉凶占", "烈焰醒狮",
					"瑞狮辟邪", "金狮踏岳", "醒狮镇煞", "醒狮半神"
			},
			"戏神道【醒狮】路径：烈焰醒狮腾跃辟邪，4阶领域【吉凶占】趋吉避凶、大凶引厄反制强敌"),
	XI_MOSHU("xi_moshu", PathType.XI, "魔术", "Stage Illusion", false, 90,
			StatProfile.TRICKSTER_RANGE, SecretStyle.CUTTING_TRICK, DomainStyle.MIRROR_HOUSE, UltimateStyle.OPERA_FINALE,
			PassiveTrait.BLINK_COUNTER,
			new String[]{
					"千面", "切割戏法", "描魂", "镜屋幻域", "纸牌飞刃",
					"大变活人", "移花接木", "诡术重构", "幻戏半神"
			},
			"戏神道【魔术】路径：2阶【切割戏法】折叠空间斩断目标、6阶【大变活人】奇诡闪避反击"),
	XI_GUJIN("xi_gujin", PathType.XI, "古今戏心", "Opera of Ages", true, 45,
			StatProfile.TRICKSTER_RANGE, SecretStyle.MARTIAL_POSE, DomainStyle.OPERA_STAGE, UltimateStyle.GRAND_ILLUSION,
			PassiveTrait.AUDIENCE_FURY,
			new String[]{
					"千面", "入戏", "描魂", "万象戏台", "生旦净末丑",
					"真我镜", "人物小传", "众生戏", "古今戏神"
			},
			"戏神道稀有【古今戏心】路径：生旦净末丑演绎万象，6阶【真我镜】守心不迷，8阶【众生戏】执笔小传重塑众生"),
	XI_NIUQU("xi_niuqu", PathType.XI, "扭曲戏神道", "Twisted Opera", true, 12,
			StatProfile.AGILE_BURST, SecretStyle.SCARLET_TRICK, DomainStyle.OPERA_CUT, UltimateStyle.SOUL_UMBRELLA,
			PassiveTrait.DEATH_DEFY_AUDIENCE,
			new String[]{
					"无相", "猩红戏法", "织命", "卡", "灾厄戏台",
					"渊鬼度", "红伞吞魂", "第四面墙", "无相之王"
			},
			"陈伶同款极低概率彩蛋路径：1阶【无相】变脸变物、4阶领域【卡】推翻现实、6阶【渊鬼度】囚魂，披戏袍入灰界威慑低中阶灾厄"),

	// ======================== 兵神道（5 条原著路径） ========================
	BING_SHENPAN("bing_shenpan", PathType.BING, "审判", "Judgement", false, 100,
			StatProfile.WARLORD_ARMOR, SecretStyle.ARMORY_STRIKE, DomainStyle.JUDGEMENT_COURT, UltimateStyle.EYE_OF_VERDICT,
			PassiveTrait.ARMOR_SHRED,
			new String[]{
					"铁衣", "械主", "杀戮舞曲", "审判庭", "宗罪判决",
					"律法制裁", "裁决之眼", "终极审判", "审判半神"
			},
			"兵神道【审判】路径：4阶【审判庭】解构重构物质，5阶【宗罪判决】锁链裁决，7阶【裁决之眼】洞悉现场破隐锁弱"),
	BING_XIULUO("bing_xiuluo", PathType.BING, "修罗", "Asura", true, 40,
			StatProfile.ASURA_BERSERK, SecretStyle.THUNDER_FINGER, DomainStyle.AVICI_INFERNO, UltimateStyle.SELFLESS_SWORD,
			PassiveTrait.BLOOD_LIFESTEAL,
			new String[]{
					"血衣", "滴血陀", "扼雷指", "无间炼狱", "冥轮夜舞",
					"无我剑", "杀神降世", "血海修罗", "修罗半神"
			},
			"兵神道稀有【修罗】路径：1阶【血衣】越战越狂、2阶【滴血陀】化血瞬遁、3阶【扼雷指】、5阶【冥轮夜舞】、6阶【无我剑】"),
	BING_TIANLANG("bing_tianlang", PathType.BING, "天狼", "Sirius Wolf", false, 100,
			StatProfile.HUNTER_SPEED, SecretStyle.RAZOR_WIRE, DomainStyle.HUNTING_GROUND, UltimateStyle.WOLF_DEVOUR,
			PassiveTrait.MARK_EXECUTE,
			new String[]{
					"铁衣", "锋丝", "狼瞳锁猎", "目野猎场", "狼群狩猎",
					"孤狼绝杀", "裂空锋网", "天狼噬月", "天狼半神"
			},
			"兵神道【天狼】路径：2阶【锋丝】浓缩极细一线斩杀、4阶领域【目野猎场】云间狼眸全图锁定绝杀"),
	BING_ZHIGE("bing_zhige", PathType.BING, "止戈", "Cease Arms", true, 45,
			StatProfile.WARLORD_ARMOR, SecretStyle.ZHIGE_DISARM, DomainStyle.ZHIGE_DOMAIN, UltimateStyle.ZHIGE_DECREE,
			PassiveTrait.KARMA_COUNTER,
			new String[]{
					"铁衣", "息兵", "镇武", "止戈之域", "万兵伏首",
					"化干戈", "定海平乱", "天下止戈", "止戈半神"
			},
			"兵神道稀有【止戈】路径：世间罕见的息兵之道，4阶【止戈之域】压制一切杀意兵刃并反震敌方攻势"),
	BING_WANYU("bing_wanyu", PathType.BING, "万御", "Myriad Control", false, 95,
			StatProfile.BRUISER_STRIKE, SecretStyle.WANYU_CRUSH, DomainStyle.WANYU_DOMAIN, UltimateStyle.SHATTER_PEAK,
			PassiveTrait.UNSTOPPABLE_FORCE,
			new String[]{
					"铁衣", "御物", "砖石解构", "万御兵域", "千军御器",
					"铁壁御天", "百吨镇压", "万象皆兵", "万御半神"
			},
			"兵神道【万御】路径：切割拆解周遭砖石与器物，构筑遮天蔽日的百吨巨手镇压轰击强敌"),

	// ======================== 盗神道（3 条原著路径） ========================
	DAO_JIEYUE("dao_jieyue", PathType.DAO, "借月", "Moon Borrower", true, 35,
			StatProfile.PHANTOM_SPEED, SecretStyle.STEAL_LIGHT, DomainStyle.AREA_THEFT, UltimateStyle.YESTERDAY_REVOLVER,
			PassiveTrait.LOOT_AND_STEAL,
			new String[]{
					"盗物", "盗脸", "盗光", "借月盗域", "窃影夺形",
					"心蟒", "窃运夺机", "昨日左轮", "终焉盗神"
			},
			"盗神道稀有【借月】路径：6阶【心蟒】盗取记忆神志，8阶【昨日左轮】转动轮盘无序交换昨日过往与状态"),
	DAO_NIANXING("dao_nianxing", PathType.DAO, "拈星", "Star Plucker", false, 100,
			StatProfile.PHANTOM_SPEED, SecretStyle.STAR_SNATCH, DomainStyle.AREA_THEFT, UltimateStyle.STARFALL_THEFT,
			PassiveTrait.SHADOW_EVADE,
			new String[]{
					"盗物", "盗脸", "盗光", "拈星窃域", "摘星手",
					"虚空窃步", "星辉盗影", "星坠窃天", "拈星半神"
			},
			"盗神道【拈星】路径：踏虚空窃步、摘星夺宝，专精极速闪避与范围窃取敌方增益"),
	DAO_DAOSHI("dao_daoshi", PathType.DAO, "盗尸", "Corpse Thief", false, 85,
			StatProfile.NECRO_ROGUE, SecretStyle.SOUL_HARVEST, DomainStyle.CORPSE_DOMAIN, UltimateStyle.UNDEAD_LEGION,
			PassiveTrait.KILL_SIPHON,
			new String[]{
					"盗物", "盗尸借力", "盗光", "骸尸法域", "窃骨强身",
					"尸军再起", "盗灵夺魄", "幽冥盗圣", "盗尸半神"
			},
			"盗神道【盗尸】路径：以尸体为媒介短暂重现死者生前力量，击杀敌手源源不断吸取护盾与战力"),

	// ======================== 医神道（3 条原著路径） ========================
	YI_ZHENYU("yi_zhenyu", PathType.YI, "针语", "Needle Whisper", false, 100,
			StatProfile.MEDIC_BALANCED, SecretStyle.SILVER_NEEDLES, DomainStyle.NEEDLE_SANCTUARY, UltimateStyle.THIRTEEN_NEEDLES,
			PassiveTrait.VENOM_AND_HEAL,
			new String[]{
					"银针渡穴", "封脉定痛", "毒针蚀骨", "针雨杏林", "金针度厄",
					"经脉逆行", "天女散针", "鬼门十三针", "针圣半神"
			},
			"医神道【针语】路径：银针渡穴可救人亦可封脉蚀骨，8阶【鬼门十三针】一念生死"),
	YI_MILIU("yi_miliu", PathType.YI, "弥留", "Lingering Grace", false, 100,
			StatProfile.VITAL_GUARDIAN, SecretStyle.LIFE_MEND, DomainStyle.LINGERING_REALM, UltimateStyle.LIFE_REVERSAL,
			PassiveTrait.AURA_REGEN,
			new String[]{
					"悬丝诊脉", "净秽祛污", "起死回生", "弥留之国", "滞魂回春",
					"渡厄医心", "杏林净土", "逆转生死", "医圣半神"
			},
			"医神道【弥留】路径：4阶领域【弥留之国】定桩无杀伤力，但赋予域内全员【群体不死】与灰界污染净化"),
	YI_XUETU("yi_xuetu", PathType.YI, "血屠", "Blood Butcher", true, 40,
			StatProfile.BLOOD_VANGUARD, SecretStyle.FLESH_DISSECT, DomainStyle.BLOOD_THEATER, UltimateStyle.BLOOD_REBIRTH,
			PassiveTrait.DEATH_DEFY_REBIRTH,
			new String[]{
					"秘瞳", "解剖刀锋", "外科重构", "血屠手术室", "换血续命",
					"暴血狂屠", "血海再生", "死境涅槃", "血屠半神"
			},
			"医神道稀有【血屠】路径：1阶【秘瞳】洞穿伪装与弱点，以医入杀、濒死触发涅槃暴血狂屠"),

	// ======================== 青神道（3 条原著路径） ========================
	QING_XIUZHU("qing_xiuzhu", PathType.QING, "绣主", "Embroidery Lord", false, 100,
			StatProfile.ARTISAN_STRIKE, SecretStyle.SILK_BIND, DomainStyle.EMBROIDERY_KINGDOM, UltimateStyle.BLOOD_PAINTING,
			PassiveTrait.SILK_BLEED,
			new String[]{
					"飞针走线", "彩丝缚魂", "绣影成兵", "万物绣国", "锦绣金身",
					"伏魔血图", "千丝镇岳", "山河刺绣", "绣主半神"
			},
			"青神道【绣主】路径：4阶领域【万物绣国】封绘天地，6阶【伏魔血图】锁死敌方精神令其持续跌落阶位"),
	QING_LIUYING("qing_liuying", PathType.QING, "留影", "Afterimage Sketch", false, 95,
			StatProfile.TRICKSTER_RANGE, SecretStyle.FLASH_FREEZE, DomainStyle.PANORAMA_FRAME, UltimateStyle.TIME_FILM,
			PassiveTrait.FREEZE_CRIT,
			new String[]{
					"留影定格", "倒放插画", "暗房显影", "万象留影", "焦距坍缩",
					"剪影替身", "时光画卷", "绝景封存", "留影半神"
			},
			"青神道【留影】路径：落笔成画如倒放插画般洞察一切伪装与行踪，堪称潜匿者天敌"),
	QING_MANGA("qing_manga", PathType.QING, "漫画家", "Cartoonist", false, 95,
			StatProfile.AGILE_BURST, SecretStyle.INK_SLASH, DomainStyle.INK_SCROLL_DOMAIN, UltimateStyle.INK_LANDSCAPE,
			PassiveTrait.PAINTING_BLESSING,
			new String[]{
					"素描具现", "气泡命令", "墨线斩击", "分镜画域", "橡皮抹除",
					"彩墨狂潮", "泼墨山河", "改写分镜", "丹青半神"
			},
			"青神道【漫画家】路径：2阶【气泡命令】赋予战意加速、分镜瞬步斩击、橡皮抹除负面状态"),

	// ======================== 弈神道（4 条原著路径） ========================
	YIX_QIHUN("yix_qihun", PathType.YIX, "棋魂", "Go Spirit", false, 100,
			StatProfile.TACTICIAN, SecretStyle.ATARI_STRIKE, DomainStyle.TENGEN_BOARD, UltimateStyle.DRAGON_CAPTURE,
			PassiveTrait.WEAKPOINT_MARK,
			new String[]{
					"落子先手", "劫材洞察", "气尽弱点", "天元棋域", "征子封锁",
					"珍珑棋势", "黑白绞杀", "大龙屠尽", "棋圣半神"
			},
			"弈神道【棋魂】路径：洞察敌阵气尽弱点，4阶【天元棋域】布7×7棋阵，8阶【大龙屠尽】一子提尽强敌"),
	YIX_TOUHU("yix_touhu", PathType.YIX, "投壶", "Pitch-Pot", false, 95,
			StatProfile.TRICKSTER_RANGE, SecretStyle.PIERCING_DART, DomainStyle.PITCHPOT_ARENA, UltimateStyle.ARROW_RAIN,
			PassiveTrait.RANGED_PRECISION,
			new String[]{
					"箭矢校准", "连珠投矢", "穿心急所", "投壶礼域", "百步穿杨",
					"逆矢反击", "箭雨落壶", "必中天矢", "投壶半神"
			},
			"弈神道【投壶】路径：精准穿心连珠投矢，4阶【投壶礼域】远近必中、漫天箭雨贯敌"),
	YIX_SHENGSIPAI("yix_shengsipai", PathType.YIX, "生死牌", "Life-Death Cards", true, 45,
			StatProfile.GAMBLER_CRIT, SecretStyle.FATE_CARD, DomainStyle.CARD_TABLE, UltimateStyle.ROYAL_FLUSH,
			PassiveTrait.GAMBLE_CRIT,
			new String[]{
					"发牌定运", "筹码押注", "诈牌惑敌", "生死牌桌", "底牌翻杀",
					"血筹回命", "命运抽牌", "绝杀同花", "生死牌半神"
			},
			"弈神道稀有【生死牌】路径：以命押注触发高倍率暴击与回血，4阶【生死牌桌】强行改写胜负"),
	YIX_DUOMAOMAO("yix_duomaomao", PathType.YIX, "躲猫猫", "Hide and Seek", true, 45,
			StatProfile.PHANTOM_SPEED, SecretStyle.HIDE_INTERLAYER, DomainStyle.INTERLAYER_DOMAIN, UltimateStyle.SILENT_EXECUTION,
			PassiveTrait.SHADOW_EVADE,
			new String[]{
					"藏形匿迹", "寻踪破隐", "夹层闪烁", "空间夹层", "鬼抓人",
					"虚空迷藏", "异界放逐", "捉迷藏终局", "躲猫猫半神"
			},
			"弈神道古老稀有【躲猫猫】路径：将自身或敌人塞入空间夹层，虚空隐匿、出其不意逐个点杀"),

	// ======================== 书神道（3 条原著路径） ========================
	SHU_FANYI("shu_fanyi", PathType.SHU, "翻译官", "Translator", false, 100,
			StatProfile.SCHOLAR_SAGE, SecretStyle.SEAL_CHARACTER, DomainStyle.LAW_POEM_DOMAIN, UltimateStyle.DECREE_WORD,
			PassiveTrait.XP_AND_MENDING,
			new String[]{
					"封字", "字义解构", "文字具象", "文字真界", "春秋笔伐",
					"语义篡改", "言出法随", "镇世文章", "昔文重碑"
			},
			"书神道【翻译官】路径：1阶【封字】落笔「定」石化强敌，4阶【文字真界】万物化字，9阶【昔文重碑】"),
	SHU_SHUXIN("shu_shuxin", PathType.SHU, "书信人", "Letter Bearer", false, 95,
			StatProfile.SCHOLAR_MOBILE, SecretStyle.LETTER_BLINK, DomainStyle.LETTER_SPACE, UltimateStyle.CAUSAL_POST,
			PassiveTrait.XP_AND_MENDING,
			new String[]{
					"封字", "鸿雁传书", "跨空借物", "尺素空间域", "信笺瞬移",
					"绝笔封印", "万里追魂信", "因果寄递", "书信半神"
			},
			"书神道【书信人】路径：尺素跨空瞬移追魂，4阶【尺素空间域】空间折跃与远距封镇"),
	SHU_CEZI("shu_cezi", PathType.SHU, "测字", "Glyph Diviner", false, 95,
			StatProfile.SCHOLAR_SAGE, SecretStyle.STAR_REVEAL, DomainStyle.BAGUA_DOMAIN, UltimateStyle.DESTINY_JUDGEMENT,
			PassiveTrait.XP_AND_MENDING,
			new String[]{
					"封字", "拆字辨凶", "追踪测位", "字相八卦域", "破字斩运",
					"点墨定魂", "字里乾坤", "天机测字", "测字半神"
			},
			"书神道【测字】路径：拆字辨凶、追踪定位与必暴破运，经验倍增并自动温养修补附魔装备"),

	// ======================== 力神道（4 条原著路径） ========================
	LI_KAIKEN("li_kaiken", PathType.LI, "开垦者", "Pioneer", false, 100,
			StatProfile.TITAN_MINER, SecretStyle.QUAKE_SLAM, DomainStyle.MOUNTAIN_PRESSURE, UltimateStyle.SHATTER_PEAK,
			PassiveTrait.VEIN_SMASH_IRONBODY,
			new String[]{
					"巨力开山", "陆地冲浪", "石中剑", "山岳重压域", "黑塔镇压",
					"金刚不坏", "崩山裂地", "撼岳神躯", "开垦半神"
			},
			"力神道【开垦者】路径：连锁碎矿、陆地冲浪拔石中剑，4阶【山岳重压域】如黑色巨塔碾压大地"),
	LI_FATIAN("li_fatian", PathType.LI, "伐天", "Heaven Slayer", true, 40,
			StatProfile.TITAN_DESTROYER, SecretStyle.DRAGON_PUNCH, DomainStyle.HEAVEN_SLAY_DOMAIN, UltimateStyle.FORCE_BREAK_ALL,
			PassiveTrait.UNSTOPPABLE_FORCE,
			new String[]{
					"蛮血沸腾", "破甲狂拳", "绞龙巨力", "伐天战域", "撼天震击",
					"逆命霸体", "碎星重拳", "力破万法", "伐天半神"
			},
			"力神道稀有【伐天】路径：纯粹暴力破法，一力降十会，8阶【力破万法】真伤狂拳横扫强敌"),
	LI_TUTIAN("li_tutian", PathType.LI, "涂天", "Sky Breaker", true, 45,
			StatProfile.TITAN_DESTROYER, SecretStyle.DRAGON_PUNCH, DomainStyle.AVICI_INFERNO, UltimateStyle.FORCE_BREAK_ALL,
			PassiveTrait.UNSTOPPABLE_FORCE,
			new String[]{
					"灼瞳破空", "震空重拳", "碎街尘爆", "炎旗涂天", "撕裂虚空",
					"焚天棍影", "空间坍塌", "乾坤震灭", "涂天半神"
			},
			"力神道罕见【涂天】路径：挥拳扭曲龟裂空间、燃烧炎旗横扫碎街，正面爆发极其狂烈"),
	LI_FUDI("li_fudi", PathType.LI, "拂地", "Earth Sweeper", true, 45,
			StatProfile.TITAN_MINER, SecretStyle.QUAKE_SLAM, DomainStyle.MOUNTAIN_PRESSURE, UltimateStyle.EARTH_BLESSING,
			PassiveTrait.EARTH_FORTITUDE,
			new String[]{
					"沉地如岳", "大地吞噬", "重耙翻土", "大地拂域", "地裂流沙",
					"撼地惊雷", "坤元吞天", "厚土灭绝", "拂地半神"
			},
			"力神道罕见【拂地】路径：挥兵令大地活化吞陷敌身，坐拥厚土不灭续航与震地威能"),

	// ======================== 黄神道（2 条原著路径） ========================
	HUANG_TUFU("huang_tufu", PathType.HUANG, "土夫", "Earth Shaper", false, 100,
			StatProfile.EARTH_GUARDIAN, SecretStyle.EARTH_BLOOM, DomainStyle.FERTILE_DOMAIN, UltimateStyle.EARTH_BLESSING,
			PassiveTrait.EARTH_FORTITUDE,
			new String[]{
					"沃土丰收", "土遁行地", "五谷丰登", "厚土生机域", "地龙翻身",
					"地戌归宗", "山川赐福", "大地不灭", "土夫半神"
			},
			"黄神道【土夫】路径：作物倍产自动补种，6阶【地戌归宗】令大地如翻滚地龙拔起整片地脉碾压敌群"),
	HUANG_TIANSI("huang_tiansi", PathType.HUANG, "天司", "Sky Arbiter", true, 40,
			StatProfile.WEATHER_MAGE, SecretStyle.SKY_LIGHTNING, DomainStyle.STORM_DOMAIN, UltimateStyle.NINE_HEAVEN_THUNDER,
			PassiveTrait.HARVEST_AND_STORM,
			new String[]{
					"祈晴呼风", "雷云引电", "甘霖润泽", "天象雷域", "狂雷天罚",
					"风调雨顺", "九霄神雷", "天威镇压", "天司半神"
			},
			"黄神道稀有【天司】路径：执掌天象雷霆与甘霖，4阶【天象雷域】万雷齐降，7阶【九霄神雷】灭杀强敌"),

	// ======================== 巧神道（2 条原著路径） ========================
	QIAO_FENGHE("qiao_fenghe", PathType.QIAO, "缝合家", "Stitcher", false, 100,
			StatProfile.CRAFTER_DURABLE, SecretStyle.STITCH_BIND, DomainStyle.STITCH_WORKSHOP, UltimateStyle.RECONSTRUCT_BODY,
			PassiveTrait.CRAFT_REPAIR_THORNS,
			new String[]{
					"巧手解构", "机械改造", "丝线缝伤", "缝合工坊域", "万物拼接",
					"躯壳重构", "缝天补裂", "上帝之手", "缝合半神"
			},
			"巧神道【缝合家】路径：改造拼接一切机械与躯壳，自愈缝伤并自动修复全身装备"),
	QIAO_HUOSHEN("qiao_huoshen", PathType.QIAO, "火神", "Pyro Artificer", false, 100,
			StatProfile.CRAFTER_REACH, SecretStyle.AUTO_TURRET_BOLT, DomainStyle.MECHANISM_DOMAIN, UltimateStyle.TRIPLE_TURRET_BARRAGE,
			PassiveTrait.CRAFT_REPAIR_THORNS,
			new String[]{
					"巧匠延距", "火药炼制", "爆裂机弩", "百工火域", "炎钢护甲",
					"连发火炮", "天工烈焰阵", "祝融神火", "火神半神"
			},
			"巧神道【火神】路径：超远交互与火器工造，4阶【百工火域】浮空机关炮阵齐射爆裂箭矢"),

	// ======================== 偶神道（2 条原著路径） ========================
	OU_ZHIOU("ou_zhiou", PathType.OU, "纸偶师", "Paper Effigy", false, 100,
			StatProfile.AGILE_BURST, SecretStyle.PAPER_BLADES, DomainStyle.PAPER_PHANTOM_DOMAIN, UltimateStyle.PAPER_SUBSTITUTE,
			PassiveTrait.DEATH_DEFY_PAPER,
			new String[]{
					"剪纸成形", "朱笔点睛", "纸人复生", "白纸棺域", "百纸分身",
					"焚纸爆破", "万纸蔽天", "扎纸替命", "纸偶半神"
			},
			"偶神道【纸偶师】路径：便签纸页化作白纸棺封敌，朱笔点睛控纸人，危急时【扎纸替命】化纸屑免死"),
	OU_CHONGGE("ou_chongge", PathType.OU, "重格", "Split-Persona Puppet", true, 55,
			StatProfile.CONTROLLER_REACH, SecretStyle.STRING_CONTROL, DomainStyle.PUPPET_THEATER, UltimateStyle.HUNDRED_PUPPETS,
			PassiveTrait.PUPPET_MASTER,
			new String[]{
					"灵丝初成", "人格分偶", "灵丝护主", "重格偶域", "百傀齐驱",
					"替身丝傀", "牵丝控魂", "千面百偶", "重格半神"
			},
			"偶神道稀有【重格】路径：将多重人格炼成「偶」，6阶木偶分摊 50% 伤害、百傀狂攻"),

	// ======================== 巫神道（2 条原著路径） ========================
	WU_JISI("wu_jisi", PathType.WU, "祭司", "Ritual Shaman", false, 100,
			StatProfile.MYSTIC_CASTER, SecretStyle.SOUL_FIRE_BELL, DomainStyle.SPIRIT_ALTAR, UltimateStyle.HEAVEN_RITUAL,
			PassiveTrait.NIGHT_GRAY_BOOST,
			new String[]{
					"通灵识幽", "魂火镇煞", "巫铃祭舞", "神祭祭坛", "招魂噬敌",
					"魂火护体", "祭天请神", "逆污化盾", "大巫半神"
			},
			"巫神道【祭司】路径：夜间与灰界战力暴涨、魂火重创亡灵，8阶将灰界污染反转为吸收护盾"),
	WU_LIANJIN("wu_lianjin", PathType.WU, "炼金", "Alchemist", false, 95,
			StatProfile.MYSTIC_CASTER, SecretStyle.CURSE_SWARM, DomainStyle.MIASMA_DOMAIN, UltimateStyle.PLAGUE_DETONATE,
			PassiveTrait.POISON_IMMUNE_LEECH,
			new String[]{
					"秘药调和", "百毒不侵", "炼金蚀雾", "炼金法阵", "贤者萃血",
					"咒印连爆", "万物嬗变", "永生炼金", "炼金半神"
			},
			"巫神道【炼金】路径：免疫剧毒与凋零，4阶【炼金法阵】叠加蚀毒，6阶【咒印连爆】引爆全屏吸血"),

	// ======================== 卜神道（2 条原著路径） ========================
	BU_XIANZHI("bu_xianzhi", PathType.BU, "先知", "Prophet", false, 100,
			StatProfile.FORTUNE_ORACLE, SecretStyle.STAR_REVEAL, DomainStyle.BAGUA_DOMAIN, UltimateStyle.FATE_REWRITE,
			PassiveTrait.FORESIGHT_DODGE,
			new String[]{
					"趋吉避凶", "预知凶兆", "预判闪避", "先知预景", "凶兆必暴",
					"窥天改命", "星轨锁命", "逆天改运", "先知半神"
			},
			"卜神道【先知】路径：预知未来趋吉避凶，高概率闪避攻击、6阶【窥天改命】免死瞬移"),
	BU_JINNANG("bu_jinnang", PathType.BU, "锦囊", "Oracle Sachet", true, 45,
			StatProfile.FORTUNE_ORACLE, SecretStyle.KARMA_REFLECT, DomainStyle.FATE_LINES_DOMAIN, UltimateStyle.DESTINY_JUDGEMENT,
			PassiveTrait.KARMA_COUNTER,
			new String[]{
					"心眼洞察", "破妄识隐", "因果反噬", "三策锦囊域", "截断敌运",
					"替厄转伤", "因果必杀", "命运终判", "卜圣半神"
			},
			"卜神道稀有【锦囊】路径：未卜先知三锦囊筹谋因果，受击触发【因果反噬】高额反弹"),

	// ======================== 娼神道（2 条原著路径） ========================
	CHANG_CIKE("chang_cike", PathType.CHANG, "刺客", "Shadow Assassin", false, 100,
			StatProfile.ASSASSIN_LETHAL, SecretStyle.SHADOW_STEP, DomainStyle.MAOHUA_TIME_GAP, UltimateStyle.SILENT_EXECUTION,
			PassiveTrait.BACKSTAB_LETHAL,
			new String[]{
					"暗影轻步", "背刺断喉", "月光匕影", "卯花时刻", "影袭瞬步",
					"致命连斩", "无声暗灭", "假死绝杀", "刺客半神"
			},
			"娼神道【刺客】路径：极致背刺倍率，4阶领域【卯花时刻】撕开时间间隙滞缓冰封敌方时间流速"),
	CHANG_NICHANG("chang_nichang", PathType.CHANG, "逆昌", "Defiant Will", false, 95,
			StatProfile.ALLURE_CONTROL, SecretStyle.CRIMSON_CHARM, DomainStyle.QUNCHANG_FREEZE, UltimateStyle.ALL_BESOTTED,
			PassiveTrait.CHARM_LEECH,
			new String[]{
					"逆流慧眼", "魅香清仇", "牵丝僵身", "群娼", "挑拨互残",
					"红尘幻影", "众生定格", "逆昌破局", "娼圣半神"
			},
			"娼神道逆「昌」而行意志：4阶领域【群娼】无形扩散，令域内所有敌怪如提线木偶般瞬间彻底僵硬定格");

	/** 属性底盘成长模板 */
	public enum StatProfile {
		AGILE_BURST, BRUISER_STRIKE, TANK_IMPACT, TRICKSTER_RANGE,
		WARLORD_ARMOR, ASURA_BERSERK, HUNTER_SPEED,
		PHANTOM_SPEED, NECRO_ROGUE,
		BLOOD_VANGUARD, MEDIC_BALANCED, VITAL_GUARDIAN,
		ARTISAN_STRIKE, TACTICIAN, GAMBLER_CRIT,
		SCHOLAR_SAGE, SCHOLAR_MOBILE,
		TITAN_MINER, TITAN_DESTROYER,
		WEATHER_MAGE, EARTH_GUARDIAN,
		CRAFTER_DURABLE, CRAFTER_REACH, CONTROLLER_REACH,
		MYSTIC_CASTER, FORTUNE_ORACLE, ASSASSIN_LETHAL, ALLURE_CONTROL
	}

	/** R 键【神道秘技】类型 */
	public enum SecretStyle {
		SCARLET_TRICK, MARTIAL_POSE, LION_ROAR, CUTTING_TRICK,
		ARMORY_STRIKE, THUNDER_FINGER, RAZOR_WIRE, ZHIGE_DISARM, WANYU_CRUSH,
		STEAL_LIGHT, STAR_SNATCH, SOUL_HARVEST,
		FLESH_DISSECT, SILVER_NEEDLES, LIFE_MEND,
		SILK_BIND, FLASH_FREEZE, INK_SLASH,
		ATARI_STRIKE, FATE_CARD, PIERCING_DART, HIDE_INTERLAYER,
		SEAL_CHARACTER, LETTER_BLINK,
		QUAKE_SLAM, DRAGON_PUNCH,
		SKY_LIGHTNING, EARTH_BLOOM,
		STITCH_BIND, AUTO_TURRET_BOLT,
		STRING_CONTROL, PAPER_BLADES,
		SOUL_FIRE_BELL, CURSE_SWARM,
		STAR_REVEAL, KARMA_REFLECT,
		SHADOW_STEP, CRIMSON_CHARM
	}

	/** V 键【四阶领域】类型 */
	public enum DomainStyle {
		OPERA_CUT, OPERA_STAGE, LION_FORTUNE, MIRROR_HOUSE,
		JUDGEMENT_COURT, AVICI_INFERNO, HUNTING_GROUND, ZHIGE_DOMAIN, WANYU_DOMAIN,
		AREA_THEFT, CORPSE_DOMAIN,
		BLOOD_THEATER, NEEDLE_SANCTUARY, LINGERING_REALM,
		EMBROIDERY_KINGDOM, PANORAMA_FRAME, INK_SCROLL_DOMAIN,
		TENGEN_BOARD, CARD_TABLE, PITCHPOT_ARENA, INTERLAYER_DOMAIN,
		LAW_POEM_DOMAIN, LETTER_SPACE,
		MOUNTAIN_PRESSURE, HEAVEN_SLAY_DOMAIN,
		STORM_DOMAIN, FERTILE_DOMAIN,
		STITCH_WORKSHOP, MECHANISM_DOMAIN,
		PUPPET_THEATER, PAPER_PHANTOM_DOMAIN,
		SPIRIT_ALTAR, MIASMA_DOMAIN,
		BAGUA_DOMAIN, FATE_LINES_DOMAIN,
		MAOHUA_TIME_GAP, QUNCHANG_FREEZE
	}

	/** G 键【高阶权柄】类型 */
	public enum UltimateStyle {
		SOUL_UMBRELLA, OPERA_FINALE, GOLDEN_LION, GRAND_ILLUSION,
		EYE_OF_VERDICT, SELFLESS_SWORD, WOLF_DEVOUR, ZHIGE_DECREE,
		YESTERDAY_REVOLVER, STARFALL_THEFT, UNDEAD_LEGION,
		BLOOD_REBIRTH, THIRTEEN_NEEDLES, LIFE_REVERSAL,
		BLOOD_PAINTING, TIME_FILM, INK_LANDSCAPE,
		DRAGON_CAPTURE, ROYAL_FLUSH, ARROW_RAIN,
		DECREE_WORD, CAUSAL_POST,
		SHATTER_PEAK, FORCE_BREAK_ALL,
		NINE_HEAVEN_THUNDER, EARTH_BLESSING,
		RECONSTRUCT_BODY, TRIPLE_TURRET_BARRAGE,
		HUNDRED_PUPPETS, PAPER_SUBSTITUTE,
		HEAVEN_RITUAL, PLAGUE_DETONATE,
		FATE_REWRITE, DESTINY_JUDGEMENT,
		SILENT_EXECUTION, ALL_BESOTTED
	}

	/** 专属常驻被动机制 */
	public enum PassiveTrait {
		DEATH_DEFY_AUDIENCE, AUDIENCE_FURY, LION_DODGE, BLINK_COUNTER,
		ARMOR_SHRED, BLOOD_LIFESTEAL, MARK_EXECUTE,
		LOOT_AND_STEAL, SHADOW_EVADE, KILL_SIPHON,
		DEATH_DEFY_REBIRTH, VENOM_AND_HEAL, AURA_REGEN,
		SILK_BLEED, FREEZE_CRIT, PAINTING_BLESSING,
		WEAKPOINT_MARK, GAMBLE_CRIT, RANGED_PRECISION,
		XP_AND_MENDING,
		VEIN_SMASH_IRONBODY, UNSTOPPABLE_FORCE,
		HARVEST_AND_STORM, EARTH_FORTITUDE,
		CRAFT_REPAIR_THORNS,
		PUPPET_MASTER, DEATH_DEFY_PAPER,
		NIGHT_GRAY_BOOST, POISON_IMMUNE_LEECH,
		FORESIGHT_DODGE, KARMA_COUNTER,
		BACKSTAB_LETHAL, CHARM_LEECH
	}

	public static final PathRoute[] ALL = values();

	/** 旧存档路径 ID 兼容映射表（确保更名后的老玩家存档无缝迁移） */
	private static final Map<String, PathRoute> LEGACY_ALIASES = Map.ofEntries(
			Map.entry("xi_chao", XI_NIUQU),
			Map.entry("xi_magician", XI_MOSHU),
			Map.entry("yi_tongyou", YI_MILIU),
			Map.entry("qing_photo", QING_LIUYING),
			Map.entry("shu_zhibi", SHU_FANYI),
			Map.entry("huang_jiase", HUANG_TUFU),
			Map.entry("qiao_jiguan", QIAO_HUOSHEN),
			Map.entry("ou_tixian", OU_CHONGGE),
			Map.entry("wu_guwu", WU_LIANJIN),
			Map.entry("bu_guanxing", BU_XIANZHI),
			Map.entry("bu_mangbu", BU_JINNANG),
			Map.entry("chang_qunchang", CHANG_NICHANG)
	);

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

	public String id() { return this.id; }
	public PathType path() { return this.path; }
	public String zhName() { return this.zhName; }
	public String enName() { return this.enName; }
	public boolean isRare() { return this.rare; }
	public int weight() { return this.weight; }
	public StatProfile statProfile() { return this.statProfile; }
	public SecretStyle secretStyle() { return this.secretStyle; }
	public DomainStyle domainStyle() { return this.domainStyle; }
	public UltimateStyle ultimateStyle() { return this.ultimateStyle; }
	public PassiveTrait passiveTrait() { return this.passiveTrait; }

	public String skillName(int level) {
		int idx = Math.max(0, Math.min(this.skillNames.length - 1, level - 1));
		return this.skillNames[idx];
	}

	public String[] skillNames() { return this.skillNames; }
	public String summaryZh() { return this.summaryZh; }
	public String translationKey() { return "route.xishen." + this.id; }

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
		return LEGACY_ALIASES.get(id);
	}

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
