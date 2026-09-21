package play.xponer.astronima.item;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import play.xponer.astronima.block.HydroponicCropBlock;
import play.xponer.astronima.registry.ModBlocks;
import play.xponer.astronima.registry.ModDataComponents;
import play.xponer.astronima.sim.MoldGrowth;
import play.xponer.astronima.sim.chem.HydroponicGrowth;
import play.xponer.astronima.sim.gene.GeneticSample;
import play.xponer.astronima.sim.gene.PcrAmplification;

import java.util.List;
import java.util.function.Consumer;

/**
 * A real gene sequencer, and everything it has read off one real sample so far.
 *
 * <h2>The sequencer is the notebook</h2>
 * The same shape {@link PetriDishItem}'s own {@code Culture} already proves: one item id, real
 * state on the stack, not a second item per state (design/gene-sequencer.md §3c). {@code useOn}
 * a mature Mold colony to take a real scraping; {@code use} to open the real PCR/gel bench on it;
 * {@code useOn} a mature, unhardened hydroponic crop with a verified sample to apply it, real
 * {@code Agrobacterium}-style transformation collapsed to one action (§6) — which resets the
 * sequencer to empty, ready to sample again.
 */
public class GeneSequencerItem extends Item {

    /**
     * How a sample is written down.
     *
     * <p>Here, not on {@link GeneticSample}, the same boundary {@code Culture}'s own codec draws
     * on {@link PetriDishItem} — a codec drags Mojang's serialization library in with it, and
     * {@code sim/} knows nothing about Minecraft (rule 1).
     */
    public static final com.mojang.serialization.Codec<GeneticSample> CODEC =
            com.mojang.serialization.codecs.RecordCodecBuilder.create(instance -> instance.group(
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("has_sample", false)
                            .forGetter(GeneticSample::hasSample),
                    named(PcrAmplification.Result.values()).optionalFieldOf("pcr_result")
                            .forGetter(sample -> java.util.Optional.ofNullable(sample.pcrResult())),
                    com.mojang.serialization.Codec.BOOL.optionalFieldOf("verified", false)
                            .forGetter(GeneticSample::verified)
            ).apply(instance, (hasSample, pcrResult, verified) ->
                    new GeneticSample(hasSample, pcrResult.orElse(null), verified)));

    /** By name, so a save stays readable and survives an enum being reordered — the same reason
     *  {@code PetriDishItem}'s own helper exists. */
    private static <E extends Enum<E>> com.mojang.serialization.Codec<E> named(E[] values) {
        return com.mojang.serialization.Codec.STRING.xmap(
                text -> {
                    for (E value : values) {
                        if (value.name().equalsIgnoreCase(text)) {
                            return value;
                        }
                    }
                    return values[0];
                },
                value -> value.name().toLowerCase(java.util.Locale.ROOT));
    }

    public GeneSequencerItem(Properties properties) {
        super(properties);
    }

    public static GeneticSample sampleOf(ItemStack stack) {
        return stack.getOrDefault(ModDataComponents.GENETIC_SAMPLE.get(), GeneticSample.EMPTY);
    }

    public static void setSample(ItemStack stack, GeneticSample sample) {
        stack.set(ModDataComponents.GENETIC_SAMPLE.get(), sample);
    }

    /**
     * Sampling mold, or applying a verified marker to a crop — the two real in-world hops, mirrored
     * on the one item the same way {@link PetriDishItem#useOn} carries both its own real hops.
     */
    @Override
    public InteractionResult useOn(UseOnContext context) {
        Player player = context.getPlayer();
        if (player == null || player.isShiftKeyDown()) {
            return InteractionResult.PASS;
        }
        Level level = context.getLevel();
        if (level.isClientSide()) {
            return InteractionResult.SUCCESS;
        }
        BlockPos pos = context.getClickedPos();
        ItemStack held = context.getItemInHand();
        if (sampleMold(level, pos, held) || applyToCrop(level, pos, held)) {
            return InteractionResult.SUCCESS;
        }
        return InteractionResult.PASS;
    }

    /**
     * Taking a real scraping off a mature colony — real, since it needs enough established
     * biomass to sample, the same threshold real spreading itself gates on ({@link
     * MoldGrowth#canSpread}). Factored out as its own real door, the same test-access shape
     * {@link HydroponicCropBlock#simulateTick} already opens, rather than a vanilla context this
     * project has never had reason to construct by hand before.
     */
    public static boolean sampleMold(Level level, BlockPos pos, ItemStack sequencer) {
        BlockState clicked = level.getBlockState(pos);
        GeneticSample sample = sampleOf(sequencer);
        if (!clicked.is(ModBlocks.MOLD.get()) || sample.hasSample()
                || !MoldGrowth.canSpread(clicked.getValue(BlockStateProperties.AGE_3))) {
            return false;
        }
        setSample(sequencer, GeneticSample.sampled());
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.SLIME_BLOCK_STEP,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.6f, 1.2f);
        return true;
    }

    /** Applying a verified marker to a mature, unhardened crop — real (collapsed)
     *  {@code Agrobacterium}-style transformation (design/gene-sequencer.md §6), consuming the
     *  loaded sample either way. */
    public static boolean applyToCrop(Level level, BlockPos pos, ItemStack sequencer) {
        BlockState clicked = level.getBlockState(pos);
        GeneticSample sample = sampleOf(sequencer);
        if (!clicked.is(ModBlocks.HYDROPONIC_CROP.get()) || !sample.verified()
                || !HydroponicGrowth.isMature(clicked.getValue(BlockStateProperties.AGE_3))
                || clicked.getValue(HydroponicCropBlock.RADIATION_HARDENED)) {
            return false;
        }
        level.setBlockAndUpdate(pos, clicked.setValue(HydroponicCropBlock.RADIATION_HARDENED, true));
        setSample(sequencer, GeneticSample.EMPTY);
        level.playSound(null, pos, net.minecraft.sounds.SoundEvents.AMETHYST_BLOCK_CHIME,
                net.minecraft.sounds.SoundSource.PLAYERS, 0.7f, 1.0f);
        return true;
    }

    /** Opens the real PCR/gel bench — client-side, the same reasoning {@link PetriDishItem#use}
     *  already gives: everything on that screen is something done to an item in hand, and the
     *  screen writes straight back onto the stack, which is where the sample lives. */
    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        ItemStack held = player.getItemInHand(hand);
        if (level.isClientSide()) {
            openBench(held);
        }
        return InteractionResult.SUCCESS;
    }

    private static void openBench(ItemStack held) {
        net.minecraft.client.Minecraft.getInstance().setScreen(
                play.xponer.astronima.client.screen.GeneSequencerUi.screen(sampleOf(held),
                        sample -> setSample(held, sample)));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display,
                                Consumer<Component> lines, TooltipFlag flag) {
        GeneticSample sample = sampleOf(stack);
        if (!sample.hasSample()) {
            lines.accept(Component.literal("no sample loaded").withStyle(net.minecraft.ChatFormatting.GRAY));
            return;
        }
        if (sample.verified()) {
            lines.accept(Component.literal("marker verified").withStyle(net.minecraft.ChatFormatting.GREEN));
        } else if (sample.pcrResult() != null) {
            lines.accept(Component.literal("PCR: " + sample.pcrResult())
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        } else {
            lines.accept(Component.literal("sample loaded, not yet amplified")
                    .withStyle(net.minecraft.ChatFormatting.GRAY));
        }
    }
}
