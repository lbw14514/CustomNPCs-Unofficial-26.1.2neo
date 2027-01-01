package noppes.npcs.client.gui;

import java.awt.Color;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.toasts.Toast;
import net.minecraft.client.gui.components.toasts.ToastManager;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;

@OnlyIn(Dist.CLIENT)
public class GuiAchievement implements Toast {

   private static final Identifier TEXTURE = Identifier.withDefaultNamespace("textures/gui/toasts.png");
   private static final long DISPLAY_TIME_MS = 5000L;

   protected String title;
   protected String subtitle;
   protected final int type;
   private long lastChanged;
   private boolean changed = true;
   private Visibility wantedVisibility = Visibility.HIDE;

   public GuiAchievement(Component titleIn, Component subtitleComponent, int typeIn) {
      title = titleIn.getString();
      subtitle = subtitleComponent == null ? null : subtitleComponent.getString();
      type = typeIn;
   }

   public static Object tokenFor(String title, int type) {
      return ChatFormatting.stripFormatting(title) + "|" + type;
   }

   public void updateMessage(Component titleIn, Component subtitleComponent) {
      title = titleIn.getString();
      subtitle = subtitleComponent == null ? null : subtitleComponent.getString();
      changed = true;
   }

   @Override
   public Visibility getWantedVisibility() {
      return wantedVisibility;
   }

   @Override
   public void update(ToastManager manager, long fullyVisibleForMs) {
      if (changed) {
         lastChanged = fullyVisibleForMs;
         changed = false;
      }
      wantedVisibility = fullyVisibleForMs - lastChanged < DISPLAY_TIME_MS ? Visibility.SHOW : Visibility.HIDE;
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, Font font, long fullyVisibleForMs) {
      graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, 0, 0, (float) 0, (float) (32 * type), 160, 32, 256, 256);
      int color1 = new Color(0xFFFFFF00).getRGB();
      int color2 = new Color(0xFFFFFFFF).getRGB();
      if (type == 1 || type == 3) {
         color1 = new Color(0xFF500050).getRGB();
         color2 = new Color(0xFF000000).getRGB();
      }
      graphics.text(font, title, 18, 7, color1);
      if (subtitle != null) { graphics.text(font, subtitle, 18, 18, color2); }
   }

   @Override
   public Object getToken() {
      return tokenFor(title, type);
   }
}
