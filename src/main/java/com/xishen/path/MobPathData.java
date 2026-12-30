package com.xishen.path;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;

/**
 * 原版生物觉醒神道的持久化数据（路径 ID + 阶位 1~9；未觉醒为空）。
 *
 * <p>仅对实际觉醒神道的实体写入附件，未觉醒生物不分配持久化附件数据以保持存档轻量。
 */
public record MobPathData(String routeId, int tier) {

	public static final int MAX_RANDOM_TIER = 8;
	public static final int MAX_TIER = PathType.MAX_LEVEL;

	private static final MobPathData EMPTY = new MobPathData("", 0);

	private static final String[] TIER_ZH = {
			"", "一阶", "二阶", "三阶", "四阶", "五阶", "六阶", "七阶", "八阶", "九阶"
	};

	public static final Codec<MobPathData> CODEC = RecordCodecBuilder.create(instance -> instance.group(
			Codec.STRING.optionalFieldOf("route", "").forGetter(MobPathData::routeId),
			Codec.INT.optionalFieldOf("tier", 0).forGetter(MobPathData::tier)
	).apply(instance, MobPathData::ofNormalized));

	public static final StreamCodec<FriendlyByteBuf, MobPathData> STREAM_CODEC = StreamCodec.of(
			(buf, data) -> {
				buf.writeUtf(data.routeId());
				buf.writeVarInt(data.tier());
			},
			buf -> ofNormalized(buf.readUtf(), buf.readVarInt()));

	private static MobPathData ofNormalized(String rawRouteId, int rawTier) {
		PathRoute route = PathRoute.byId(rawRouteId);
		if (route == null || rawTier <= 0) {
			return EMPTY;
		}
		int clampedTier = Math.max(1, Math.min(MAX_TIER, rawTier));
		return new MobPathData(route.id(), clampedTier);
	}

	public static MobPathData empty() {
		return EMPTY;
	}

	public static MobPathData of(PathRoute route, int tier) {
		if (route == null || tier <= 0) {
			return EMPTY;
		}
		return new MobPathData(route.id(), Math.max(1, Math.min(MAX_TIER, tier)));
	}

	public boolean isAwakened() {
		return this.tier > 0 && route() != null;
	}

	public PathRoute route() {
		return PathRoute.byId(this.routeId);
	}

	public PathType path() {
		PathRoute r = route();
		return r == null ? null : r.path();
	}

	public String tierLabelZh() {
		int idx = Math.max(0, Math.min(TIER_ZH.length - 1, this.tier));
		return TIER_ZH[idx];
	}
}
