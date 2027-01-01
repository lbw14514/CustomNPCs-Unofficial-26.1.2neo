package noppes.npcs.mixin.client.renderer;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.special.ShieldSpecialRenderer;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import noppes.npcs.client.compat.LegacyClientCompat;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

// 26.1 移除了 BlockEntityWithoutLevelRenderer 盾牌改为 SpecialModelRenderer 这里沿用旧 mixin 名接管盾牌渲染
@Mixin(value = ShieldSpecialRenderer.class, priority = 498)
public class BlockEntityWithoutLevelRendererMixin {

    @Final @Shadow private SpriteGetter sprites;
    @Final @Shadow private ShieldModel model;

    @Inject(method = "submit", at = @At("HEAD"), cancellable = true)
    private void npcs$submitFlag(DataComponentMap components, PoseStack poseStack, SubmitNodeCollector submitNodeCollector,
                                 int lightCoords, int overlayCoords, boolean hasFoil, int outlineColor, CallbackInfo ci) {
        Identifier resource = LegacyClientCompat.resolveShieldFlag(components);
        if (resource == null) {
            return;
        }
        ci.cancel();
        submitNodeCollector.submitModel(this.model, Unit.INSTANCE, poseStack, lightCoords, overlayCoords, -1,
                Sheets.SHIELD_BASE_NO_PATTERN, this.sprites, outlineColor, null);
        if (hasFoil) {
            submitNodeCollector.submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityGlint(), lightCoords,
                    overlayCoords, -1, this.sprites.get(Sheets.SHIELD_BASE_NO_PATTERN), 0, null);
        }
        submitNodeCollector.submitModelPart(LegacyClientCompat.SHIELD_FACTION_FLAG, poseStack,
                RenderTypes.entityCutout(resource), lightCoords, overlayCoords, null);
    }
}
