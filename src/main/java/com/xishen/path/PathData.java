package com.xishen.path;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 玩家的神道数据：14 条职业熟练度 + 唯一主修神道 + 待响应的神道星邀请。
 *
 * <p>核心规则：
 * <ul>
 *   <li>每位玩家只能选择<strong>一条唯一主修神道</strong></li>
 *   <li>未觉醒前，各职业熟练度范围 0~100；满 100 时触发「神道星邀请」选择界面</li>
 *   <li>接受邀请后绑定为唯一主修神道，熟练度上限开放至 900（每 100 一阶，最高 9 阶）</li>
 *   <li>拒绝邀请会直接扣除 {@link PathValues#DECLINE_INVITE_PENALTY}(50) 点熟练度，之后可重新积累或等待其他神道星</li>
 *   <li>已觉醒后，其余 13 条仅记录普通职业熟练度（上限 100，不再觉醒或升阶）</li>
 * </ul>
 */
public record PathData(List<Integer> proficiency, String chosenPathId, String pendingInviteId) {
	public static final Codec<PathData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.INT.listOf().optionalFieldOf("proficiency", Collections.emptyList()).forGetter(PathData::proficiency),
			Codec.STRING.optionalFieldOf("chosen_path", "").forGetter(PathData::chosenPathId),
			Codec.STRING.optionalFieldOf("pending_invite", "").forGetter(PathData::pendingInviteId)
	).apply(instance, PathData::ofNormalized));

	public static final StreamCodec<FriendlyByteBuf, PathData> STREAM_CODEC = StreamCodec.of(
			(buf, data) -> {
				buf.writeUtf(data.chosenPathId());
				buf.writeUtf(data.pendingInviteId());
				for (int i = 0; i < PathType.COUNT; i++) {
					buf.writeVarInt(data.proficiency(i));
				}
			},
			buf -> {
				String chosen = buf.readUtf();
				String pending = buf.readUtf();
				List<Integer> values = new ArrayList<>(PathType.COUNT);
				for (int i = 0; i < PathType.COUNT; i++) {
					values.add(buf.readVarInt());
				}
				return ofNormalized(values, chosen, pending);
			});

	private static PathData ofNormalized(List<Integer> rawProf, String rawChosen, String rawPending) {
		PathType chosen = PathType.byId(rawChosen == null ? "" : rawChosen);
		String safeChosen = chosen == null ? "" : chosen.id();
		PathType pending = chosen != null ? null : PathType.byId(rawPending == null ? "" : rawPending);
		String safePending = pending == null ? "" : pending.id();

		List<Integer> values = new ArrayList<>(PathType.COUNT);
		for (int i = 0; i < PathType.COUNT; i++) {
			int v = (rawProf != null && i < rawProf.size()) ? rawProf.get(i) : 0;
			int cap = (chosen != null && chosen.ordinal() == i)
					? PathType.MAX_PROFICIENCY
					: PathType.ACTIVATION_PROFICIENCY;
			values.add(Math.max(0, Math.min(cap, v)));
		}
		if (chosen != null && values.get(chosen.ordinal()) < PathType.ACTIVATION_PROFICIENCY) {
			values.set(chosen.ordinal(), PathType.ACTIVATION_PROFICIENCY);
		}
		if (pending != null && values.get(pending.ordinal()) < PathType.ACTIVATION_PROFICIENCY) {
			safePending = "";
		}
		return new PathData(Collections.unmodifiableList(values), safeChosen, safePending);
	}

	/** 全新空数据：未觉醒、无待响应邀请、14 条熟练度均为 0 */
	public static PathData empty() {
		List<Integer> values = new ArrayList<>(PathType.COUNT);
		for (int i = 0; i < PathType.COUNT; i++) {
			values.add(0);
		}
		return new PathData(Collections.unmodifiableList(values), "", "");
	}

	public PathType chosenPath() {
		return PathType.byId(this.chosenPathId);
	}

	public boolean hasChosenPath() {
		return chosenPath() != null;
	}

	public boolean isChosen(PathType type) {
		return type != null && type == chosenPath();
	}

	public PathType pendingInvite() {
		return hasChosenPath() ? null : PathType.byId(this.pendingInviteId);
	}

	/** 该神道是否已攒满 100 且当前处于可响应邀请状态（尚未觉醒主修神道） */
	public boolean canRespondInvite(PathType type) {
		return !hasChosenPath() && type != null && proficiency(type) >= PathType.ACTIVATION_PROFICIENCY;
	}

	/** 该神道当前熟练度上限：主修神道 900，其余/未觉醒 100 */
	public int maxProficiency(PathType type) {
		return isChosen(type) ? PathType.MAX_PROFICIENCY : PathType.ACTIVATION_PROFICIENCY;
	}

	public int proficiency(PathType type) {
		return this.proficiency(type.ordinal());
	}

	public int proficiency(int index) {
		if (index < 0 || index >= this.proficiency.size()) {
			return 0;
		}
		return this.proficiency.get(index);
	}

	/** 仅主修神道拥有 1~9 阶；非主修或未觉醒均为 0 */
	public int level(PathType type) {
		if (!isChosen(type)) {
			return 0;
		}
		return PathType.levelFor(this.proficiency(type));
	}

	/** 仅已绑定的唯一主修神道视为激活 */
	public boolean activated(PathType type) {
		return isChosen(type) && PathType.isActivated(this.proficiency(type));
	}

	public PathData withProficiency(PathType type, int value) {
		List<Integer> copy = new ArrayList<>(this.proficiency);
		while (copy.size() < PathType.COUNT) {
			copy.add(0);
		}
		int clamped = Math.max(0, Math.min(maxProficiency(type), value));
		copy.set(type.ordinal(), clamped);
		return ofNormalized(copy, this.chosenPathId, this.pendingInviteId);
	}

	/** 增加熟练度（按是否主修自动夹紧至 100 或 900） */
	public PathData addProficiency(PathType type, int amount) {
		return withProficiency(type, this.proficiency(type) + amount);
	}

	/** 接受邀请并绑定唯一主修神道（至少保底 100 熟练度，同时清空待响应邀请） */
	public PathData withChosenPath(PathType type) {
		if (type == null) {
			return ofNormalized(this.proficiency, "", "");
		}
		List<Integer> copy = new ArrayList<>(this.proficiency);
		while (copy.size() < PathType.COUNT) {
			copy.add(0);
		}
		if (copy.get(type.ordinal()) < PathType.ACTIVATION_PROFICIENCY) {
			copy.set(type.ordinal(), PathType.ACTIVATION_PROFICIENCY);
		}
		return ofNormalized(copy, type.id(), "");
	}

	/** 设置当前待响应的神道星邀请 */
	public PathData withPendingInvite(PathType type) {
		if (hasChosenPath()) {
			return this;
		}
		return ofNormalized(this.proficiency, "", type == null ? "" : type.id());
	}

	/** 拒绝指定神道的邀请：熟练度直接扣除 50 点并清除该待响应邀请 */
	public PathData declineInvite(PathType type) {
		if (hasChosenPath() || type == null) {
			return this;
		}
		List<Integer> copy = new ArrayList<>(this.proficiency);
		while (copy.size() < PathType.COUNT) {
			copy.add(0);
		}
		int reduced = Math.max(0, copy.get(type.ordinal()) - PathValues.DECLINE_INVITE_PENALTY);
		copy.set(type.ordinal(), reduced);
		String nextPending = type.id().equals(this.pendingInviteId) ? "" : this.pendingInviteId;
		return ofNormalized(copy, "", nextPending);
	}
}
