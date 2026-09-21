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
import play.xponer.astronima.client.hud.HudPaint;
import play.xponer.astronima.client.hud.HudPanels;
import play.xponer.astronima.client.hud.HudScale;
import play.xponer.astronima.client.hud.Instruments;
import play.xponer.astronima.client.hud.MachineFrame;
import play.xponer.astronima.network.RadiationStatusPayload;
import play.xponer.astronima.registry.ModItems;
import play.xponer.astronima.sim.rad.RadiationDose;

import java.util.Locale;

/**
 * The geiger counter's own live instrument panel — closing the "no live HUD yet" gap {@code
 * design/radiation.md} §4 already named and planned, mirroring {@link CoherenceHud}'s exact real
 * shape (rule 8's own "same interaction language" discipline, extended from a puzzle UI to a HUD).
 *
 * <p>Pure display: both real values arrive in {@link RadiationStatusPayload}; severity is derived
 * client-side from the transmitted body dose via the shared, Minecraft-free {@link
 * RadiationDose.Severity#classify}, never re-derived from scratch (rule 26).
 */
@EventBusSubscriber(modid = Astronima.MODID, value = Dist.CLIENT)
public final class RadiationHud {
    private static final long STALE_AFTER_MS = 1600;

    private static final int ROW_HEIGHT = 11;
    private static final int BAR_WIDTH = 58;
    private static final int BAR_HEIGHT = 5;
    private static final int MARGIN = 5;
    private static final int TEXT_WIDTH = 180;
    private static final String WIDEST_READOUT = "0.0000 Sv/h";

    /** The same real rate thresholds {@code GeigerCounterItem}'s own chat report already colours
     *  by - one set of numbers, read from two places rather than a second guess. */
    private static final double RATE_WARN_SV_PER_H = 0.05;
    private static final double RATE_BAD_SV_PER_H = 0.5;
    /** A rate this high maxes the bar - real dosimeters saturate their display range too. */
    private static final double RATE_BAR_MAX_SV_PER_H = 1.0;
    /** The real CRITICAL threshold {@code RadiationDose.Severity.classify} itself uses (6.0 Sv) -
     *  reaching it fills the dose bar, the same real number, not a second guess at it. */
    private static final double DOSE_BAR_MAX_SV = 6.0;

    private static int panelX;
    private static int panelY;

    private static volatile @Nullable RadiationStatusPayload latest;
    private static volatile long receivedAtMs;

    public static void accept(RadiationStatusPayload payload) {
        latest = payload;
        receivedAtMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Astronima.MODID, "radiation_hud"),
                RadiationHud::render);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        RadiationStatusPayload status = latest;
        if (status == null || minecraft.player == null || minecraft.options.hideGui
                || System.currentTimeMillis() - receivedAtMs > STALE_AFTER_MS
                || !holdingCounter(minecraft)) {
            return;
        }

        Font font = minecraft.font;
        int rows = 2;
        int height = 14 + rows * ROW_HEIGHT;

        String rateLabel = "RATE";
        String doseLabel = "DOSE";
        int labelWidth = Math.max(font.width(rateLabel), font.width(doseLabel));
        int barX = MARGIN + labelWidth + 4;
        int readoutX = barX + BAR_WIDTH + 4;
        int width = readoutX + font.width(WIDEST_READOUT) + MARGIN;

        float scale = (float) (double) HudConfig.PANEL_SCALE.get();
        int screenWidth = (int) (graphics.guiWidth() / scale);
        int screenHeight = (int) (graphics.guiHeight() / scale);
        panelX = HudConfig.PANEL_ANCHOR.get().resolveX(HudConfig.PANEL_OFFSET_X.get(), screenWidth, width);
        panelY = HudConfig.PANEL_ANCHOR.get().resolveY(HudConfig.PANEL_OFFSET_Y.get(), screenHeight, height);

        HudPanels.reserve("radiation", Math.round(panelX * scale), Math.round(panelY * scale),
                Math.round(width * scale), Math.round(height * scale), System.currentTimeMillis() / 1000.0);

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        try {
            beginFrame();
            drawPanel(graphics, font, status, height, barX, readoutX, rateLabel, doseLabel);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static void drawPanel(GuiGraphicsExtractor graphics, Font font, RadiationStatusPayload status,
                                  int height, int barX, int readoutX, String rateLabel, String doseLabel) {
        int width = readoutX + font.width(WIDEST_READOUT) + MARGIN;
        Instruments.panel(graphics, panelX, panelY, width, height, HudScale.COLOR_INFO);
        int y = panelY + 4;
        MachineFrame.overlay(graphics, font, "RADIATION", panelX + MARGIN, y, TEXT_WIDTH, HudScale.COLOR_VALUE);
        y += ROW_HEIGHT + 2;

        double rate = status.rateSvPerH();
        y = row(graphics, font, y, barX, readoutX, rateLabel, "rate",
                (float) Math.clamp(rate / RATE_BAR_MAX_SV_PER_H, 0.0, 1.0), rateColor(rate),
                String.format(Locale.ROOT, "%.4f Sv/h", rate));

        RadiationDose.Severity severity = RadiationDose.Severity.classify(status.bodyDoseSv());
        row(graphics, font, y, barX, readoutX, doseLabel, "dose",
                (float) Math.clamp(status.bodyDoseSv() / DOSE_BAR_MAX_SV, 0.0, 1.0),
                severityColor(severity), String.format(Locale.ROOT, "%.4f Sv", status.bodyDoseSv()));
    }

    private static int row(GuiGraphicsExtractor graphics, Font font, int y, int barX, int readoutX,
                           String label, String smoothKey, float fraction, int color, String readout) {
        Instruments.label(graphics, font, label, panelX + MARGIN, y);
        Instruments.gauge(graphics, panelX + barX, y + 1, BAR_WIDTH, BAR_HEIGHT,
                smoothed(smoothKey, fraction), color, -1);
        Instruments.value(graphics, font, readout, panelX + readoutX, y, HudScale.COLOR_VALUE);
        return y + ROW_HEIGHT;
    }

    private static int rateColor(double svPerH) {
        if (svPerH >= RATE_BAD_SV_PER_H) {
            return HudScale.COLOR_BAD;
        }
        if (svPerH >= RATE_WARN_SV_PER_H) {
            return HudScale.COLOR_WARN;
        }
        return HudScale.COLOR_GOOD;
    }

    private static int severityColor(RadiationDose.Severity severity) {
        return switch (severity) {
            case NONE -> HudScale.COLOR_GOOD;
            case MILD -> HudScale.COLOR_WARN;
            case SEVERE, CRITICAL -> HudScale.COLOR_BAD;
        };
    }

    // ------------------------------------------------------------------ smoothing state

    private static final java.util.Map<String, Float> SMOOTHED = new java.util.HashMap<>();
    private static long lastFrameMs = System.currentTimeMillis();
    private static float frameDelta = 1 / 60f;

    private static void beginFrame() {
        long now = System.currentTimeMillis();
        frameDelta = Math.min(0.2f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;
    }

    private static float smoothed(String key, float target) {
        float next = HudPaint.approach(SMOOTHED.getOrDefault(key, target), target, frameDelta, 0.18f);
        SMOOTHED.put(key, next);
        return next;
    }

    private static boolean holdingCounter(Minecraft minecraft) {
        assert minecraft.player != null;
        return minecraft.player.getMainHandItem().is(ModItems.GEIGER_COUNTER.get())
                || minecraft.player.getOffhandItem().is(ModItems.GEIGER_COUNTER.get());
    }

    private RadiationHud() {}
}
