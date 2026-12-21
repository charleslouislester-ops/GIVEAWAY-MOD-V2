package com.twitchgiveaway;

import com.twitchgiveaway.core.Config;
import com.twitchgiveaway.core.G;
import com.twitchgiveaway.core.Session;
import com.twitchgiveaway.core.TwitchChat;
import com.twitchgiveaway.games.Games;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** The L-key dashboard: connect Twitch, pick a game, set prize + join time, start. */
public class DashboardScreen extends Screen {
	private static final int PANEL_W = 340, COLS = 3, BTN_W = 110, BTN_H = 20, ROW = 22;

	private EditBox channelBox, prizeBox, minutesBox;
	private Button connectBtn, disconnectBtn, startBtn, nowBtn, cancelBtn, testBtn, smallerBtn, biggerBtn;
	private int left, top;
	private boolean draggingPanel;
	private boolean panelMoveMode;
	private double dragMouseX, dragMouseY;
	private int dragStartLeft, dragStartTop;

	public DashboardScreen() {
		super(Component.literal("Giveaway Dashboard"));
	}

	@Override
	protected void init() {
		left = Math.max(4, (this.width - PANEL_W) / 2 + Config.dashboardX);
		top = Math.max(4, (this.height - 414) / 2 + Config.dashboardY);

		channelBox = new EditBox(this.font, left, top + 24, 150, 18, Component.literal("Twitch channel"));
		channelBox.setMaxLength(40);
		channelBox.setValue(Config.channel);
		this.addRenderableWidget(channelBox);

		connectBtn = Button.builder(Component.literal("Connect"), b -> {
			saveFields();
			TwitchChat.connect(channelBox.getValue());
		}).bounds(left + 154, top + 23, 90, 20).build();
		this.addRenderableWidget(connectBtn);

		disconnectBtn = Button.builder(Component.literal("Disconnect"), b -> TwitchChat.disconnect())
			.bounds(left + 248, top + 23, 92, 20).build();
		this.addRenderableWidget(disconnectBtn);

		prizeBox = new EditBox(this.font, left, top + 70, 220, 18, Component.literal("Prize"));
		prizeBox.setMaxLength(60);
		prizeBox.setValue(Config.prize);
		this.addRenderableWidget(prizeBox);

		minutesBox = new EditBox(this.font, left + 230, top + 70, 60, 18, Component.literal("Minutes"));
		minutesBox.setMaxLength(6);
		minutesBox.setValue(Config.minutes);
		this.addRenderableWidget(minutesBox);

		int gridTop = top + 108;
		for (int i = 0; i < Games.ALL.size(); i++) {
			final int idx = i;
			int gx = left + (i % COLS) * (BTN_W + 5), gy = gridTop + (i / COLS) * ROW;
			this.addRenderableWidget(Button.builder(Component.literal((i + 1) + ". " + Games.nameOf(i)), b -> {
				Config.game = idx;
				Config.save();
			}).bounds(gx, gy, BTN_W, BTN_H).build());
		}

		int by = top + 252;
		startBtn = Button.builder(Component.literal("Start giveaway"), b -> {
			saveFields();
			if (Session.I.start(Config.game, Config.prize, Config.minutesValue())) {
				if (!TwitchChat.isRunning()) Session.I.notice = "Not connected to Twitch - only test viewers can join";
			}
		}).bounds(left, by, BTN_W, BTN_H).build();
		this.addRenderableWidget(startBtn);

		nowBtn = Button.builder(Component.literal("Start game now"), b -> Session.I.startGameNow())
			.bounds(left + BTN_W + 5, by, BTN_W, BTN_H).build();
		this.addRenderableWidget(nowBtn);

		cancelBtn = Button.builder(Component.literal("Cancel"), b -> Session.I.cancel())
			.bounds(left + 2 * (BTN_W + 5), by, BTN_W, BTN_H).build();
		this.addRenderableWidget(cancelBtn);

		testBtn = Button.builder(Component.literal("+5 test viewers"), b -> Session.I.addTestViewers(5))
			.bounds(left, by + 24, BTN_W, BTN_H).build();
		this.addRenderableWidget(testBtn);

		this.addRenderableWidget(Button.builder(Component.literal("Close"), b -> this.onClose())
			.bounds(left + 2 * (BTN_W + 5), by + 24, BTN_W, BTN_H).build());

		smallerBtn = Button.builder(Component.literal("− 5% smaller"), b -> {
			Config.hudScale = Math.max(0.35, Math.round((Config.hudScale - 0.05) * 20.0) / 20.0);
			Config.save();
		}).bounds(left, by + 48, BTN_W, BTN_H).build();
		this.addRenderableWidget(smallerBtn);

		biggerBtn = Button.builder(Component.literal("+ 5% bigger"), b -> {
			Config.hudScale = Math.min(2.0, Math.round((Config.hudScale + 0.05) * 20.0) / 20.0);
			Config.save();
		}).bounds(left + BTN_W + 5, by + 48, BTN_W, BTN_H).build();
		this.addRenderableWidget(biggerBtn);
		this.addRenderableWidget(Button.builder(Component.literal("Panel −"), b -> { Config.dashboardScale = Math.max(0.7, Config.dashboardScale - 0.05); Config.save(); }).bounds(left + 2 * (BTN_W + 5), by + 48, BTN_W, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Panel +"), b -> { Config.dashboardScale = Math.min(1.3, Config.dashboardScale + 0.05); Config.save(); }).bounds(left, by + 72, BTN_W, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Arena −"), b -> { Config.arenaScale = Math.max(0.5, Config.arenaScale - 0.05); Config.save(); }).bounds(left + BTN_W + 5, by + 72, BTN_W, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Arena +"), b -> { Config.arenaScale = Math.min(1.5, Config.arenaScale + 0.05); Config.save(); }).bounds(left + 2 * (BTN_W + 5), by + 72, BTN_W, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Move HUD: " + (Config.hudMoveMode ? "ON" : "OFF")), b -> {
			Config.hudMoveMode = !Config.hudMoveMode; Config.save(); this.init(this.width, this.height);
		}).bounds(left, by + 96, BTN_W + 5, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Reset HUD"), b -> { Config.hudX = -1; Config.hudY = 8; Config.save(); }).bounds(left + BTN_W + 10, by + 96, BTN_W, BTN_H).build());
		this.addRenderableWidget(Button.builder(Component.literal("Drag panel: " + (panelMoveMode ? "ON" : "OFF")), b -> {
			panelMoveMode = !panelMoveMode; this.init(this.width, this.height);
		}).bounds(left, by + 120, BTN_W + 5, BTN_H).build());
	}

	private double unscaleX(double x) { return left + (x - left) / Config.dashboardScale; }
	private double unscaleY(double y) { return top + (y - top) / Config.dashboardScale; }

	@Override
	public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
		double mouseX = event.x(), mouseY = event.y();
		double ux = unscaleX(mouseX), uy = unscaleY(mouseY);
		if (panelMoveMode && event.button() == 0 && ux >= left - 10 && ux <= left + PANEL_W + 10 && uy >= top - 8 && uy <= top + 18) {
			draggingPanel = true;
			dragMouseX = mouseX; dragMouseY = mouseY;
			dragStartLeft = left; dragStartTop = top;
			return true;
		}
		return super.mouseClicked(new MouseButtonEvent(ux, uy, event.buttonInfo()), doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
		double mouseX = event.x(), mouseY = event.y();
		if (draggingPanel && event.button() == 0) {
			int nx = Math.max(4, Math.min(this.width - PANEL_W - 4, dragStartLeft + (int) ((mouseX - dragMouseX) / Config.dashboardScale)));
			int ny = Math.max(4, Math.min(this.height - 414, dragStartTop + (int) ((mouseY - dragMouseY) / Config.dashboardScale)));
			int dx = nx - left, dy = ny - top;
			left = nx; top = ny;
			for (var child : this.children()) {
				if (child instanceof net.minecraft.client.gui.components.AbstractWidget widget) {
					widget.setPosition(widget.getX() + dx, widget.getY() + dy);
				}
			}
			Config.dashboardX = left - (this.width - PANEL_W) / 2;
			Config.dashboardY = top - Math.max(4, (this.height - 414) / 2);
			Config.save();
			return true;
		}
		return super.mouseDragged(new MouseButtonEvent(unscaleX(mouseX), unscaleY(mouseY), event.buttonInfo()), dragX / Config.dashboardScale, dragY / Config.dashboardScale);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent event) {
		if (event.button() == 0 && draggingPanel) { draggingPanel = false; return true; }
		return super.mouseReleased(new MouseButtonEvent(unscaleX(event.x()), unscaleY(event.y()), event.buttonInfo()));
	}

	@Override
	public void mouseMoved(double mouseX, double mouseY) {
		super.mouseMoved(unscaleX(mouseX), unscaleY(mouseY));
	}

	@Override
	public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
		return super.mouseScrolled(unscaleX(mouseX), unscaleY(mouseY), horizontalAmount, verticalAmount);
	}

	private void saveFields() {
		Config.channel = channelBox.getValue().trim();
		Config.prize = prizeBox.getValue().trim();
		Config.minutes = minutesBox.getValue().trim();
		Config.save();
	}

	@Override
	public void onClose() {
		saveFields();
		super.onClose();
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
		Session s = Session.I;
		boolean running = TwitchChat.isRunning();
		boolean idle = s.phase == Session.Phase.IDLE;
		boolean joining = s.phase == Session.Phase.JOINING;
		connectBtn.active = !running;
		disconnectBtn.active = running;
		startBtn.active = idle;
		nowBtn.active = joining;
		cancelBtn.active = !idle;
		testBtn.active = joining;

		var pose = graphics.pose();
		pose.pushMatrix(); pose.translate(left, top); pose.scale((float) Config.dashboardScale, (float) Config.dashboardScale); pose.translate(-left, -top);
		graphics.fill(left - 10, top - 8, left + PANEL_W + 10, top + 406, 0xE9100D1B);
		graphics.fill(left - 10, top - 8, left + PANEL_W + 10, top - 5, 0xFFB46BFF);
		graphics.outline(left - 10, top - 8, PANEL_W + 20, 414, 0xFF7653A5);

		super.extractRenderState(graphics, (int) unscaleX(mouseX), (int) unscaleY(mouseY), delta);

		graphics.text(this.font, "✦ TWITCH GIVEAWAY DASHBOARD", left, top, 0xFFCC9BFF, true);
		graphics.text(this.font, "Your Twitch channel (read-only, no login needed)", left, top + 13, 0xFFAAAAAA, true);
		int statusColor = TwitchChat.status().startsWith("Connected") ? 0xFF55FF55 : 0xFFFFAA55;
		graphics.text(this.font, G.cut(new McCanvas(graphics, this.font), TwitchChat.status(), PANEL_W), left, top + 46, statusColor, true);
		graphics.text(this.font, "Prize", left, top + 59, 0xFFAAAAAA, true);
		graphics.text(this.font, "Join time (minutes)", left + 230, top + 59, 0xFFAAAAAA, true);
		graphics.text(this.font, "Pick a game (viewers type !join in your chat)", left, top + 96, 0xFFAAAAAA, true);
		graphics.text(this.font, "Overlay " + Math.round(Config.hudScale * 100) + "%  |  Game " + Math.round(Config.arenaScale * 100) + "%  |  Panel " + Math.round(Config.dashboardScale * 100) + "%", left + 230, top + 288, 0xFFCC9BFF, true);

		int gridTop = top + 108;
		int gx = left + (Config.game % COLS) * (BTN_W + 5), gy = gridTop + (Config.game / COLS) * ROW;
		graphics.outline(gx - 1, gy - 1, BTN_W + 2, BTN_H + 2, 0xFFCC9BFF);

		String desc = Games.create(Config.game).desc;
		graphics.text(this.font, G.cut(new McCanvas(graphics, this.font), desc, PANEL_W), left, top + 222, 0xFFFFFFFF, true);

		String info = switch (s.phase) {
			case IDLE -> s.notice.isEmpty() ? "Ready." : s.notice;
			case JOINING -> "Waiting list open: " + s.joined() + " joined, starts in " + G.clock(s.msLeft()) + (s.notice.isEmpty() ? "" : "  |  " + s.notice);
			case PLAYING -> "Game running...";
			case WINNER -> "Winner: " + s.winnerName;
		};
		graphics.text(this.font, G.cut(new McCanvas(graphics, this.font), info, PANEL_W), left, top + 236, 0xFF55FFFF, true);
		graphics.text(this.font, panelMoveMode ? "DRAG MODE: drag the title bar" : "Enable Drag panel to reposition", left, top + 308, 0xFFAAA0B8, true);
		pose.popMatrix();
	}
}
