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
import play.xponer.astronima.network.AstraFieldReadingPayload;
import play.xponer.astronima.registry.ModItems;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * The astra field meter's own live instrument panel — closing the "no live HUD yet" gap
 * {@code design/astra-extraction-loop.md} §2.1 already named and planned, mirroring {@link
 * CoherenceHud}'s exact real shape.
 *
 * <p>Pure display: both real values already arrive in {@link AstraFieldReadingPayload} for the
 * ambient glow ({@code client.render.AstraGlowFx}); this reads the same payload rather than a
 * second one, the same "one real value, one publisher" discipline rule 26 already asks for.
 */
@EventBusSubscriber(modid = Astronima.MODID, value = Dist.CLIENT)
public final class AstraFieldHud {
    private static final long STALE_AFTER_MS = 1600;

    private static final int ROW_HEIGHT = 11;
    private static final int BAR_WIDTH = 58;
    private static final int BAR_HEIGHT = 5;
    private static final int MARGIN = 5;
    private static final int TEXT_WIDTH = 180;
    private static final String WIDEST_READOUT = "0.000";
    private static final String LABEL = "FIELD";

    /** A reading this high maxes the bar - a real, round order of magnitude above a typical real
     *  undepleted baseline this design has never needed a sharper number for. */
    private static final double BAR_MAX_DENSITY = 2.0;
    /** Below this fraction of the real baseline, the reading reads as depleted - the same real
     *  99% comparison {@code AstraFieldMeterItem#report}'s own chat colouring already uses. */
    private static final double DEPLETED_FRACTION = 0.99;

    private static int panelX;
    private static int panelY;

    private static volatile @Nullable AstraFieldReadingPayload latest;
    private static volatile long receivedAtMs;

    public static void accept(AstraFieldReadingPayload payload) {
        latest = payload;
        receivedAtMs = System.currentTimeMillis();
    }

    @SubscribeEvent
    private static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(Identifier.fromNamespaceAndPath(Astronima.MODID, "astra_field_hud"),
                AstraFieldHud::render);
    }

    private static void render(GuiGraphicsExtractor graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        AstraFieldReadingPayload status = latest;
        if (status == null || minecraft.player == null || minecraft.options.hideGui
                || System.currentTimeMillis() - receivedAtMs > STALE_AFTER_MS
                || !holdingMeter(minecraft)) {
            return;
        }

        Font font = minecraft.font;
        int height = 14 + ROW_HEIGHT;
        int barX = MARGIN + font.width(LABEL) + 4;
        int readoutX = barX + BAR_WIDTH + 4;
        int width = readoutX + font.width(WIDEST_READOUT) + MARGIN;

        float scale = (float) (double) HudConfig.PANEL_SCALE.get();
        int screenWidth = (int) (graphics.guiWidth() / scale);
        int screenHeight = (int) (graphics.guiHeight() / scale);
        panelX = HudConfig.PANEL_ANCHOR.get().resolveX(HudConfig.PANEL_OFFSET_X.get(), screenWidth, width);
        panelY = HudConfig.PANEL_ANCHOR.get().resolveY(HudConfig.PANEL_OFFSET_Y.get(), screenHeight, height);

        HudPanels.reserve("astra_field", Math.round(panelX * scale), Math.round(panelY * scale),
                Math.round(width * scale), Math.round(height * scale), System.currentTimeMillis() / 1000.0);

        graphics.pose().pushMatrix();
        graphics.pose().scale(scale, scale);
        try {
            beginFrame();
            drawPanel(graphics, font, status, height, width, barX, readoutX);
        } finally {
            graphics.pose().popMatrix();
        }
    }

    private static void drawPanel(GuiGraphicsExtractor graphics, Font font, AstraFieldReadingPayload status,
                                  int height, int width, int barX, int readoutX) {
        Instruments.panel(graphics, panelX, panelY, width, height, HudScale.COLOR_INFO);
        int y = panelY + 4;
        MachineFrame.overlay(graphics, font, "ASTRA FIELD", panelX + MARGIN, y, TEXT_WIDTH, HudScale.COLOR_VALUE);
        y += ROW_HEIGHT + 2;

        boolean depleted = status.density() < status.baseline() * DEPLETED_FRACTION;
        Instruments.label(graphics, font, LABEL, panelX + MARGIN, y);
        Instruments.gauge(graphics, panelX + barX, y + 1, BAR_WIDTH, BAR_HEIGHT,
                smoothed((float) Math.clamp(status.density() / BAR_MAX_DENSITY, 0.0, 1.0)),
                depleted ? HudScale.COLOR_WARN : HudScale.COLOR_GOOD, -1);
        Instruments.value(graphics, font, String.format(Locale.ROOT, "%.3f", status.density()),
                panelX + readoutX, y, HudScale.COLOR_VALUE);
    }

    // ------------------------------------------------------------------ smoothing state

    private static final Map<String, Float> SMOOTHED = new HashMap<>();
    private static long lastFrameMs = System.currentTimeMillis();
    private static float frameDelta = 1 / 60f;

    private static void beginFrame() {
        long now = System.currentTimeMillis();
        frameDelta = Math.min(0.2f, (now - lastFrameMs) / 1000f);
        lastFrameMs = now;
    }

    private static float smoothed(float target) {
        float next = HudPaint.approach(SMOOTHED.getOrDefault(LABEL, target), target, frameDelta, 0.18f);
        SMOOTHED.put(LABEL, next);
        return next;
    }

    private static boolean holdingMeter(Minecraft minecraft) {
        assert minecraft.player != null;
        return minecraft.player.getMainHandItem().is(ModItems.ASTRA_FIELD_METER.get())
                || minecraft.player.getOffhandItem().is(ModItems.ASTRA_FIELD_METER.get());
    }

    private AstraFieldHud() {}
}
