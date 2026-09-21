package play.xponer.astronima.client.screen;

import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import com.lowdragmc.lowdraglib2.gui.ui.event.UIEvents;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.DelegatingUIElementRenderer;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.GUIContext;
import com.lowdragmc.lowdraglib2.gui.ui.rendering.IGUIContext;
import com.lowdragmc.lowdraglib2.registry.annotation.LDLRegisterClient;
import dev.vfyjxf.taffy.style.TaffyPosition;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import play.xponer.astronima.client.hud.GeneSequencerLayout;
import play.xponer.astronima.client.hud.Layout;
import play.xponer.astronima.client.hud.MachineFrame;
import play.xponer.astronima.sim.gene.GelElectrophoresis;
import play.xponer.astronima.sim.gene.GeneticSample;
import play.xponer.astronima.sim.gene.PcrAmplification;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.Consumer;

/**
 * The gene sequencer's own picture and buttons, the same real interaction shapes {@link DishBody}
 * already proves rather than a third invented language (design/gene-sequencer.md §0): a real
 * timed press-and-hold for PCR, and a real rendered signal read by hovering/clicking for the gel.
 */
public final class GeneSequencerBody extends UIElement {

    static final int WIDTH = GeneSequencerLayout.WIDTH;
    static final int HEIGHT = GeneSequencerLayout.HEIGHT;
    private static final int TEXT_WIDTH = 150;

    private static final int PANEL = 0xFF2A323A;
    private static final int PANEL_DARK = 0xFF1B2128;
    private static final int GLASS = 0xFFBCCED6;
    private static final int TEXT = 0xFFC9D2DA;
    private static final int DIM = 0xFF7E8894;
    private static final int HEAD = 0xFFF2F6FA;
    private static final int ACCENT = 0xFF6FB0EE;
    private static final int WARN = 0xFFD9A24C;
    private static final int BAD = 0xFFD24438;
    private static final int MARKER_BAND = 0xFF9BD16A;
    private static final int DECOY_BAND = 0xFF8C7444;

    private enum View { PCR, GEL }

    private final Consumer<GeneticSample> save;
    private GeneticSample sample;
    private View view = View.PCR;
    private long holdingSince;
    private String gelReading = "";
    private final List<Button> buttons = new ArrayList<>();

    private record Button(String label, Layout.Box box, Runnable action, boolean held,
                          boolean enabled) { }

    public GeneSequencerBody(GeneticSample sample, Consumer<GeneticSample> save) {
        this.sample = sample;
        this.save = save;
        getLayout().positionType(TaffyPosition.ABSOLUTE);
        getLayout().width(WIDTH);
        getLayout().height(HEIGHT);
        addEventListener(UIEvents.MOUSE_DOWN, event -> {
            if (event.button != 0) {
                return;
            }
            for (Button button : buttons) {
                if (!button.enabled() || !hovering(button.box(), event.x, event.y)) {
                    continue;
                }
                if (button.held()) {
                    holdingSince = System.currentTimeMillis();
                } else {
                    button.action().run();
                }
                return;
            }
            if (view == View.GEL && sample.isAmplified()) {
                readGelClick(event.x, event.y);
            }
        });
        addEventListener(UIEvents.MOUSE_UP, event -> {
            if (holdingSince == 0) {
                return;
            }
            double seconds = (System.currentTimeMillis() - holdingSince) / 1000.0;
            holdingSince = 0;
            apply(sample.withPcrResult(PcrAmplification.run(seconds)));
        });
    }

    private static Font font() {
        return Minecraft.getInstance().font;
    }

    private void drawPanel(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        MachineFrame.panel(graphics, left, top, WIDTH, HEIGHT);
        var box = GeneSequencerLayout.view();
        drawView(graphics, left + box.x(), top + box.y(), box.width(), box.height(), mouseX, mouseY);
        drawReadout(graphics, left + GeneSequencerLayout.readout().x(),
                top + GeneSequencerLayout.readout().y(), GeneSequencerLayout.readout().width());
        drawTools(graphics, left, top, mouseX, mouseY);
    }

    // ------------------------------------------------------------------ the view

    private void drawView(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                          int mouseX, int mouseY) {
        graphics.fill(x, y, x + w, y + h, PANEL_DARK);
        graphics.fill(x, y, x + w, y + 1, GLASS);
        if (!sample.hasSample()) {
            graphics.centeredText(font(), Component.literal("no sample"), x + w / 2, y + h / 2 - 4, DIM);
            return;
        }
        if (view == View.PCR) {
            drawPcrChamber(graphics, x, y, w, h);
        } else {
            drawGelLane(graphics, x, y, w, h, mouseX, mouseY);
        }
    }

    private void drawPcrChamber(GuiGraphicsExtractor graphics, int x, int y, int w, int h) {
        int cx = x + w / 2;
        int cy = y + h / 2;
        graphics.fill(cx - 20, cy - 20, cx + 20, cy + 20, PANEL);
        int glow = holdingSince == 0 ? 0xFF4A5158
                : (int) (0xFF000000 | (0xE04A20 & 0xFFFFFF));
        graphics.fill(cx - 14, cy - 14, cx + 14, cy + 14, glow);
        graphics.centeredText(font(), Component.literal(sample.pcrResult() == null
                ? "not amplified" : sample.pcrResult().toString()), cx, y + h - 14,
                sample.isAmplified() ? ACCENT : DIM);
    }

    /** Real gel electrophoresis: a vertical lane, the marker and real decoy bands at their real
     *  relative travel distances - farther down is smaller, the real relationship
     *  {@link GelElectrophoresis#travelMm} itself computes. */
    private void drawGelLane(GuiGraphicsExtractor graphics, int x, int y, int w, int h,
                             int mouseX, int mouseY) {
        int laneX = x + w / 2 - 6;
        int laneTop = y + 6;
        int laneBottom = y + h - 6;
        graphics.fill(laneX, laneTop, laneX + 12, laneBottom, PANEL);
        if (!sample.isAmplified()) {
            graphics.centeredText(font(), Component.literal("no product"), x + w / 2, y + h / 2 - 4, DIM);
            return;
        }
        gelReading = "";
        double pxPerMm = (laneBottom - laneTop) / 60.0;
        drawBand(graphics, laneX, laneTop, pxPerMm, GelElectrophoresis.MARKER_SIZE_BP, MARKER_BAND,
                mouseX, mouseY);
        for (int decoyBp : GelElectrophoresis.DECOY_SIZES_BP) {
            drawBand(graphics, laneX, laneTop, pxPerMm, decoyBp, DECOY_BAND, mouseX, mouseY);
        }
    }

    private void drawBand(GuiGraphicsExtractor graphics, int laneX, int laneTop, double pxPerMm,
                          int sizeBp, int colour, int mouseX, int mouseY) {
        int bandY = laneTop + (int) Math.round(GelElectrophoresis.travelMm(sizeBp) * pxPerMm);
        graphics.fill(laneX, bandY, laneX + 12, bandY + 2, colour);
        boolean over = mouseY >= bandY - 2 && mouseY <= bandY + 4
                && mouseX >= laneX - 20 && mouseX <= laneX + 32;
        if (over) {
            graphics.fill(laneX - 4, bandY, laneX, bandY + 2, HEAD);
            graphics.fill(laneX + 12, bandY, laneX + 16, bandY + 2, HEAD);
            gelReading = String.format(Locale.ROOT, "%d bp", sizeBp);
        }
    }

    /** Commits a real read: the clicked lane position is turned back into a real travelled
     *  distance and checked against the real marker position. A wrong read wastes the sample -
     *  a real, recoverable cost (design/gene-sequencer.md §6), not a punishing one. */
    private void readGelClick(double mouseX, double mouseY) {
        var box = GeneSequencerLayout.view();
        int laneTop = box.y() + 6;
        int laneBottom = box.y() + box.height() - 6;
        double pxPerMm = (laneBottom - laneTop) / 60.0;
        double clickedMm = (mouseY - laneTop) / pxPerMm;
        if (GelElectrophoresis.isMarkerBand(clickedMm)) {
            apply(sample.readAsVerified());
        } else {
            apply(GeneticSample.EMPTY);
        }
    }

    // ------------------------------------------------------------------ the readout

    private void drawReadout(GuiGraphicsExtractor graphics, int x, int y, int room) {
        MachineFrame.value(graphics, font(), Component.translatable("astronima.gene_sequencer.title"),
                x, y, TEXT_WIDTH, HEAD);
        int row = y + 14;
        if (!sample.hasSample()) {
            MachineFrame.value(graphics, font(), Component.literal("sample a mature mold colony"),
                    x, row, TEXT_WIDTH, DIM);
            return;
        }
        MachineFrame.value(graphics, font(), Component.literal("sample loaded"), x, row, TEXT_WIDTH, TEXT);
        row += 11;
        if (sample.pcrResult() != null) {
            MachineFrame.value(graphics, font(),
                    Component.literal("PCR: " + sample.pcrResult().toString().toLowerCase(Locale.ROOT)),
                    x, row, TEXT_WIDTH, sample.isAmplified() ? ACCENT : WARN);
            row += 11;
        }
        if (sample.verified()) {
            MachineFrame.value(graphics, font(), Component.literal("MARKER VERIFIED"), x, row, TEXT_WIDTH, ACCENT);
        } else if (!gelReading.isEmpty()) {
            MachineFrame.value(graphics, font(), Component.literal(gelReading), x, row, TEXT_WIDTH, HEAD);
        }
    }

    // ------------------------------------------------------------------ the tools

    private void drawTools(GuiGraphicsExtractor graphics, int left, int top, int mouseX, int mouseY) {
        buttons.clear();
        Layout.Box strip = GeneSequencerLayout.tools();
        int x = left + strip.x();
        int y = top + strip.y();
        graphics.fill(x, y - 4, x + strip.width(), y - 3, 0xFF2A323A);

        boolean canAmplify = sample.hasSample() && view == View.PCR;
        add(left, top, "amplify", x, y, 60, true, canAmplify, () -> { });
        add(left, top, view == View.PCR ? "gel" : "pcr", x + 64, y, 40, false,
                sample.hasSample(), () -> view = view == View.PCR ? View.GEL : View.PCR);

        for (Button button : buttons) {
            boolean over = button.enabled() && hovering(button.box(), left, top, mouseX, mouseY);
            int face = !button.enabled() ? 0x18FFFFFF : over ? 0x40FFFFFF : 0x28FFFFFF;
            graphics.fill(left + button.box().x(), top + button.box().y(),
                    left + button.box().right(), top + button.box().bottom(), face);
            graphics.centeredText(font(), Component.literal(button.label()),
                    left + button.box().x() + button.box().width() / 2,
                    top + button.box().y() + 5,
                    button.enabled() ? (over ? HEAD : TEXT) : DIM);
        }
        drawHoldBar(graphics, x, y + 20, strip.width());
    }

    private void drawHoldBar(GuiGraphicsExtractor graphics, int x, int y, int room) {
        if (view != View.PCR || !sample.hasSample()) {
            return;
        }
        if (holdingSince == 0) {
            MachineFrame.value(graphics, font(), Component.translatable("astronima.gene_sequencer.hold"),
                    x, y + 2, TEXT_WIDTH, DIM);
            return;
        }
        double seconds = (System.currentTimeMillis() - holdingSince) / 1000.0;
        double full = PcrAmplification.SAFE_HOLD_SECONDS * 1.6;
        int filled = (int) (room * Math.clamp(seconds / full, 0, 1));
        boolean tooLong = seconds > PcrAmplification.SAFE_HOLD_SECONDS;
        boolean tooShort = seconds < PcrAmplification.MINIMUM_HOLD_SECONDS;
        graphics.fill(x, y, x + room, y + 9, 0x40000000);
        int colour = tooLong ? BAD : tooShort ? WARN : ACCENT;
        graphics.fill(x, y, x + filled, y + 9, colour);

        int from = (int) (room * PcrAmplification.MINIMUM_HOLD_SECONDS / full);
        int to = (int) (room * PcrAmplification.SAFE_HOLD_SECONDS / full);
        graphics.fill(x + from, y - 2, x + from + 1, y + 11, HEAD);
        graphics.fill(x + to, y - 2, x + to + 1, y + 11, HEAD);
        MachineFrame.value(graphics, font(), Component.literal(String.format(Locale.ROOT, "%.1f s", seconds)),
                x + room - 26, y + 1, TEXT_WIDTH, HEAD);
    }

    private void add(int left, int top, String label, int x, int y, int wide, boolean held,
                     boolean enabled, Runnable action) {
        buttons.add(new Button(label, new Layout.Box(label, x - left, y - top, wide, 15), action,
                held, enabled));
    }

    private boolean hovering(Layout.Box box, double mouseX, double mouseY) {
        return hovering(box, 0, 0, mouseX, mouseY);
    }

    private boolean hovering(Layout.Box box, int left, int top, double mouseX, double mouseY) {
        return mouseX >= left + box.x() && mouseX < left + box.right()
                && mouseY >= top + box.y() && mouseY < top + box.bottom();
    }

    private void apply(GeneticSample next) {
        sample = next;
        save.accept(next);
    }

    @LDLRegisterClient(name = "gene_sequencer_body", registry = "ldlib2:ui_element_renderer")
    public static final class GeneSequencerBodyRenderer
            extends DelegatingUIElementRenderer<GeneSequencerBody, GeneSequencerBodyRenderer> {
        @Override
        public Class<GeneSequencerBody> type() {
            return GeneSequencerBody.class;
        }

        @Override
        public void drawBackgroundAdditional(GeneSequencerBody element, IGUIContext context) {
            if (!(context instanceof GUIContext guiContext)) {
                drawParentBackgroundAdditional(element, context);
                return;
            }
            element.drawPanel(guiContext.graphics, (int) element.getContentX(),
                    (int) element.getContentY(), guiContext.mouseX, guiContext.mouseY);
        }
    }
}
