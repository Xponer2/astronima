package play.xponer.astronima.client.screen;

import com.lowdragmc.lowdraglib2.gui.holder.ModularUIScreen;
import com.lowdragmc.lowdraglib2.gui.ui.ModularUI;
import com.lowdragmc.lowdraglib2.gui.ui.UI;
import com.lowdragmc.lowdraglib2.gui.ui.UIElement;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import play.xponer.astronima.sim.gene.GeneticSample;

import java.util.function.Consumer;

/**
 * The gene sequencer's own bench, the same "screen with no menu" shape {@code DishUi} already is.
 */
public final class GeneSequencerUi {

    private GeneSequencerUi() {}

    public static ModularUIScreen screen(GeneticSample sample, Consumer<GeneticSample> save) {
        UIElement root = new UIElement();
        root.layout(l -> l.width(GeneSequencerBody.WIDTH).height(GeneSequencerBody.HEIGHT));
        root.addChild(new GeneSequencerBody(sample, save));

        UI ui = UI.of(root);
        ModularUI modularUI = ModularUI.of(ui, Minecraft.getInstance().player);
        return new ModularUIScreen(modularUI, Component.translatable("astronima.gene_sequencer.title"));
    }
}
