package play.xponer.astronima.client;

import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import org.jspecify.annotations.Nullable;
import play.xponer.astronima.Astronima;
import play.xponer.astronima.client.hud.HudConfig;
import play.xponer.astronima.client.hud.HudPanels;
import play.xponer.astronima.client.hud.HudScale;
import play.xponer.astronima.client.hud.Instruments;
import play.xponer.astronima.client.hud.MachineFrame;
import play.xponer.astronima.item.SolarStormForecasterItem;
import play.xponer.astronima.network.SolarStormStatusPayload;
import play.xponer.astronima.registry.ModItems;
import play.xponer.astronima.sim.sky.FlareSchedule;

/**
 * The solar storm forecaster's own live instrument panel, mirroring {@link RadiationHud}'s exact
 * real shape (design/hostile-rock-2.md §1) — a bar showing how close the real schedule is to its
 * next flare, and a bright "FLARE IN PROGRESS" line whenever one is actually under way, since the
 * two are genuinely different states a player reacts to differently.
 */
@EventBusSubscriber(modid = Astronima.MODID, value = Dist.CLIENT)
public final class SolarStormHud {
    private static final long STALE_AFTER_MS = 1600;

    private static final int ROW_HEIGHT = 11;
    private static final int BAR_WIDTH = 58;
    private static final int BAR_HEIGHT = 5;
    private static final int MARGIN = 5;
    private static final int TEXT_WIDTH = 180;
    private static final String WIDEST_READOUT = "99:59";

    private static int panelX;
    private static int panelY;

    private static volatile @Nullable SolarStormStatusPayload latest;
    private static volatile long receivedAtMs;

    public static void accept(SolarStormStatusPayload payload) {
        latest = payload;
        receivedAtMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Astronima.MODID, "solar_storm_hud"),
                SolarStormHud::render);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        SolarStormStatusPayload status = latest;
        if (status == null || minecraft.player == null || minecraft.options.hideGui
                || System.currentTimeMillis() - receivedAtMs > STALE_AFTER_MS
                || !holdingForecaster(minecraft)) {
            return;
        }

        Font font = minecraft.font;
        boolean flareActive = status.currentIntensity() > 0;
        int rows = flareActive ? 2 : 1;
        int height = 14 + rows * ROW_HEIGHT;

        String label = "NEXT";
        int labelWidth = font.width(label);
        int barX = MARGIN + labelWidth + 4;
        int readoutX = barX + BAR_WIDTH + 4;
        int width = readoutX + font.width(WIDEST_READOUT) + MARGIN;

        float scale = (float) (double) HudConfig.PANEL_SCALE.get();
        int screenWidth = (int) (graphics.guiWidth() / scale);
        int screenHeight = (int) (graphics.guiHeight() / scale);
        panelX = HudConfig.PANEL_ANCHOR.get().resolveX(HudConfig.PANEL_OFFSET_X.get(), screenWidth, width);
        panelY = HudConfig.PANEL_ANCHOR.get().resolveY(HudConfig.PANEL_OFFSET_Y.get(), screenHeight, height);

        HudPanels.reserve("solar_storm", Math.round(panelX * scale), Math.round(panelY * scale),
                Math.round(width * scale), Math.round(height * scale), System.currentTimeMillis() / 1000.0);

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        try {
            drawPanel(graphics, font, status, flareActive, height, barX, readoutX, label);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static void drawPanel(GuiGraphicsExtractor graphics, Font font, SolarStormStatusPayload status,
                                  boolean flareActive, int height, int barX, int readoutX, String label) {
        int width = readoutX + font.width(WIDEST_READOUT) + MARGIN;
        int frameColor = flareActive ? HudScale.COLOR_BAD : HudScale.COLOR_INFO;
        Instruments.panel(graphics, panelX, panelY, width, height, frameColor);
        int y = panelY + 4;
        MachineFrame.overlay(graphics, font, "SOLAR STORM", panelX + MARGIN, y, TEXT_WIDTH, HudScale.COLOR_VALUE);
        y += ROW_HEIGHT + 2;

        if (flareActive) {
            Instruments.value(graphics, font, "FLARE IN PROGRESS", panelX + MARGIN, y, HudScale.COLOR_BAD);
            y += ROW_HEIGHT;
        }

        long ticksUntilNext = status.ticksUntilNextFlare();
        float fraction = 1.0f - (float) Math.clamp(
                ticksUntilNext / (double) FlareSchedule.PERIOD_TICKS, 0.0, 1.0);
        int color = ticksUntilNext < FlareSchedule.PERIOD_TICKS / 4 ? HudScale.COLOR_WARN : HudScale.COLOR_GOOD;
        Instruments.label(graphics, font, label, panelX + MARGIN, y);
        Instruments.gauge(graphics, panelX + barX, y + 1, BAR_WIDTH, BAR_HEIGHT, fraction, color, -1);
        Instruments.value(graphics, font, SolarStormForecasterItem.ticksToClock(ticksUntilNext),
                panelX + readoutX, y, HudScale.COLOR_VALUE);
    }

    private static boolean holdingForecaster(Minecraft minecraft) {
        assert minecraft.player != null;
        return minecraft.player.getMainHandItem().is(ModItems.SOLAR_STORM_FORECASTER.get())
                || minecraft.player.getOffhandItem().is(ModItems.SOLAR_STORM_FORECASTER.get());
    }

    private SolarStormHud() {}
}
