package noppes.npcs.mixin.client.gui.screens;

import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

@Mixin(value = ConfirmScreen.class, priority = 498)
public class ConfirmScreenMixin {

    @Final @Shadow private Component message;

    @ModifyArg(method = "init",
            at = @At(value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/StringWidget;<init>(Lnet/minecraft/network/chat/Component;Lnet/minecraft/client/gui/Font;)V"),
            index = 0)
    private Component npcs$title(Component title) {
        if (npcs$isScriptsAgree()) {
            return Component.translatable("system.check.scripts.title");
        }
        return title;
    }

    @Unique
    private boolean npcs$isScriptsAgree() {
        return message != null && message.getContents() instanceof TranslatableContents tr
                && tr.getKey().equals("system.check.scripts.agree");
    }
}
