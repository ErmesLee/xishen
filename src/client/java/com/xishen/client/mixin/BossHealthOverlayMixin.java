package com.xishen.client.mixin;

import com.xishen.client.ApocalypseBossBarRenderer;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.BossHealthOverlay;
import net.minecraft.client.gui.components.LerpingBossEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.BossEvent;

import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.Map;
import java.util.UUID;

/**
 * 拦截原版 BossHealthOverlay：当存在六大灭世灾厄或灰界交汇进度条时，
 * 使用专属原版像素风自定义灭世血条渲染，并无缝兼容同时存在的原版 Boss 条。
 */
@Mixin(BossHealthOverlay.class)
public abstract class BossHealthOverlayMixin {
	@Shadow
	@Final
	private Minecraft minecraft;

	@Shadow
	@Final
	Map<UUID, LerpingBossEvent> events;

	@Shadow
	protected abstract void drawBar(GuiGraphics guiGraphics, int x, int y, BossEvent bossEvent);

	@Inject(method = "render", at = @At("HEAD"), cancellable = true)
	private void xishen$renderCustomBossBars(GuiGraphics guiGraphics, CallbackInfo ci) {
		if (this.events.isEmpty() || !ApocalypseBossBarRenderer.hasAnyCustomBar(this.events.values())) {
			return;
		}
		ApocalypseBossBarRenderer.tickFrame();
		ApocalypseBossBarRenderer.cleanupUnused(this.events.values());

		int screenW = guiGraphics.guiWidth();
		int centerX = screenW / 2;
		int y = 8;
		int maxY = guiGraphics.guiHeight() / 2;

		for (LerpingBossEvent event : this.events.values()) {
			ApocalypseBossBarRenderer.BarKind kind = ApocalypseBossBarRenderer.classify(event);
			if (kind == ApocalypseBossBarRenderer.BarKind.APOCALYPSE) {
				y += ApocalypseBossBarRenderer.renderApocalypseBar(guiGraphics, this.minecraft, event, centerX, y);
			} else if (kind == ApocalypseBossBarRenderer.BarKind.CONVERGENCE) {
				y += ApocalypseBossBarRenderer.renderConvergenceBar(guiGraphics, this.minecraft, event, centerX, y);
			} else {
				// 保持原版 Boss 条（末影龙/凋灵/袭击）正常渲染且不错位
				int barX = centerX - 91;
				int barY = y + 9;
				this.drawBar(guiGraphics, barX, barY, event);
				Component name = event.getName();
				int tw = this.minecraft.font.width(name);
				guiGraphics.drawString(this.minecraft.font, name, centerX - tw / 2, barY - 9, 0xFFFFFF);
				y += 19;
			}
			if (y >= maxY) {
				break;
			}
		}
		ci.cancel();
	}
}
