package com.xishen.client;

import com.xishen.client.mob.GrayRealmMobRenderers;
import com.xishen.entity.XishenEntities;
import com.xishen.path.PathNetworking;
import com.xishen.path.PathRoute;
import com.xishen.path.PathSkillSystem;
import com.xishen.path.PathType;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.Screens;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

import org.lwjgl.glfw.GLFW;

/**
 * 仅客户端入口：实体渲染、按键绑定（K 面板 / R 秘技 / V 领域 / G 权柄）、原版像素 HUD 与邀请/残局界面接收。
 */
public class XishenClient implements ClientModInitializer {
	/** 打开神道界面的按键（默认 K） */
	public static final KeyMapping OPEN_PATHS = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.xishen.paths", GLFW.GLFW_KEY_K, "category.xishen"));

	/** 主动技：神道秘技（默认 R，1 阶解锁） */
	public static final KeyMapping SKILL_SECRET = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.xishen.skill_secret", GLFW.GLFW_KEY_R, "category.xishen"));

	/** 主动技：四阶领域（默认 V，4 阶解锁） */
	public static final KeyMapping SKILL_DOMAIN = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.xishen.skill_domain", GLFW.GLFW_KEY_V, "category.xishen"));

	/** 主动技：高阶权柄（默认 G，6 阶解锁） */
	public static final KeyMapping SKILL_ULTIMATE = KeyBindingHelper.registerKeyBinding(new KeyMapping(
			"key.xishen.skill_ultimate", GLFW.GLFW_KEY_G, "category.xishen"));

	private record QueuedInvite(PathType path, PathRoute route) {
	}

	/** 若收到邀请时玩家正在使用容器界面，暂存至关闭后再安全弹出 */
	private static QueuedInvite queuedInvite = null;

	@Override
	public void onInitializeClient() {
		EntityRendererRegistry.register(XishenEntities.FLESH_BOAT, FleshBoatRenderer::new);
		EntityRendererRegistry.register(XishenEntities.WOODEN_PUPPET, PuppetRenderer::new);
		GrayRealmMobRenderers.register();
		HudRenderCallback.EVENT.register(PathHudOverlay::render);

		// 接收服务端「神道星邀请」通知（含随机抽中的原著细分路径）
		ClientPlayNetworking.registerGlobalReceiver(PathNetworking.OpenPathInvite.TYPE, (payload, context) -> {
			PathType type = PathType.byId(payload.pathId());
			if (type == null) {
				return;
			}
			PathRoute route = PathRoute.byId(payload.routeId());
			context.client().execute(() -> {
				if (context.client().player == null) {
					return;
				}
				if (context.client().screen == null || context.client().screen instanceof PathScreen) {
					queuedInvite = null;
					context.client().setScreen(new PathInviteScreen(type, route));
				} else {
					queuedInvite = new QueuedInvite(type, route);
				}
			});
		});

		// 接收服务端「棋盘残局」打开指令
		ClientPlayNetworking.registerGlobalReceiver(PathNetworking.OpenGoBoard.TYPE, (payload, context) ->
				context.client().execute(() -> {
					if (context.client().player != null) {
						context.client().setScreen(new GoBoardScreen(payload.boardPos(), payload.puzzleId()));
					}
				}));

		// 接收服务端技能冷却与活跃领域状态同步
		ClientPlayNetworking.registerGlobalReceiver(PathNetworking.SyncSkillState.TYPE, (payload, context) ->
				context.client().execute(() -> PathHudOverlay.syncFromServer(
						payload.secretCd(), payload.domainCd(), payload.ultimateCd(), payload.activeDomainTicks())));

		// 按键响应 + 冷却倒数 + 延迟弹出容器关闭后的神道星邀请
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.player == null) {
				queuedInvite = null;
				PathHudOverlay.syncFromServer(0, 0, 0, 0);
				return;
			}
			PathHudOverlay.clientTick();

			if (queuedInvite != null && client.screen == null) {
				QueuedInvite q = queuedInvite;
				queuedInvite = null;
				client.setScreen(new PathInviteScreen(q.path(), q.route()));
				return;
			}
			while (OPEN_PATHS.consumeClick()) {
				client.setScreen(new PathScreen());
			}
			while (SKILL_SECRET.consumeClick()) {
				ClientPlayNetworking.send(new PathNetworking.CastPathSkill(PathSkillSystem.SLOT_SECRET));
			}
			while (SKILL_DOMAIN.consumeClick()) {
				ClientPlayNetworking.send(new PathNetworking.CastPathSkill(PathSkillSystem.SLOT_DOMAIN));
			}
			while (SKILL_ULTIMATE.consumeClick()) {
				ClientPlayNetworking.send(new PathNetworking.CastPathSkill(PathSkillSystem.SLOT_ULTIMATE));
			}
		});

		// 背包界面左侧「神道」按钮
		ScreenEvents.AFTER_INIT.register((client, screen, scaledWidth, scaledHeight) -> {
			if (!(screen instanceof InventoryScreen)) {
				return;
			}
			int guiLeft = (screen.width - 176) / 2;
			int guiTop = (screen.height - 166) / 2;
			Screens.getButtons(screen).add(Button.builder(Component.translatable("gui.xishen.paths.button"), button ->
					client.setScreen(new PathScreen()))
					.bounds(guiLeft - 26, guiTop + 4, 24, 20).build());
		});
	}
}
