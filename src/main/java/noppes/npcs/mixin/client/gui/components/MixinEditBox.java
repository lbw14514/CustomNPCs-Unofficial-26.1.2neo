package noppes.npcs.mixin.client.gui.components;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.util.StringUtil;
import noppes.npcs.shared.client.gui.components.GuiTextFieldNop;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

@Mixin(value = EditBox.class, priority = 498)
public class MixinEditBox {

   // 原版输入过滤会吞掉 NPC 文本字段需要的颜色符等字符 这里只对 NPC 自带文本框放行
   @Redirect(
      method = {"insertText"},
      at = @At(
              value = "INVOKE",
              target = "Lnet/minecraft/util/StringUtil;filterText(Ljava/lang/String;)Ljava/lang/String;"
      )
   )
   public String filterTextProxy(String insertText) {
      return (Object) this instanceof GuiTextFieldNop ? insertText : StringUtil.filterText(insertText);
   }

}
