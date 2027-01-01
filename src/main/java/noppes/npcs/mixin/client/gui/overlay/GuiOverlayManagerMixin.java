package noppes.npcs.mixin.client.gui.overlay;

import com.google.common.collect.ImmutableList;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.GuiLayerManager;
import net.neoforged.neoforge.common.NeoForge;
import noppes.npcs.api.event.gui.OverlaysGets;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Overwrite;
import org.spongepowered.asm.mixin.Shadow;

import java.util.List;

@Mixin(value = GuiLayerManager.class, priority = 498, remap = false)
public class GuiOverlayManagerMixin {

    @Final @Shadow private List<GuiLayerManager.NamedLayer> layers;

    /**
     * @author BetaZavr
     * @reason allows you to define layers for rendering
     */
    @Overwrite
    private void renderInner(GuiGraphicsExtractor guiGraphics, DeltaTracker partialTick) {
        OverlaysGets event = new OverlaysGets(ImmutableList.copyOf(this.layers));
        if (NeoForge.EVENT_BUS.post(event).isCanceled()) {
            return;
        }
        for (GuiLayerManager.NamedLayer layer : event.getOverlays()) {
            if (!NeoForge.EVENT_BUS.post(new RenderGuiLayerEvent.Pre(guiGraphics, partialTick, layer.name(), layer.layer())).isCanceled()) {
                layer.layer().render(guiGraphics, partialTick);
                NeoForge.EVENT_BUS.post(new RenderGuiLayerEvent.Post(guiGraphics, partialTick, layer.name(), layer.layer()));
            }
        }
    }
}
