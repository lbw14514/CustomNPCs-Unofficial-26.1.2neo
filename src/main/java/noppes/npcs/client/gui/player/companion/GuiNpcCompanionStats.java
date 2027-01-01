package noppes.npcs.client.gui.player.companion;


import net.minecraft.client.renderer.RenderPipelines;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.client.gui.util.GuiNPCInterface;
import noppes.npcs.constants.EnumCompanionJobs;
import noppes.npcs.constants.EnumCompanionTalent;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketCompanionOpenInv;
import noppes.npcs.packets.server.SPacketNpcRoleGet;
import noppes.npcs.roles.RoleCompanion;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;
import noppes.npcs.shared.client.gui.components.GuiMenuTopButton;
import noppes.npcs.shared.client.gui.listeners.IGuiData;
import noppes.npcs.shared.client.gui.listeners.IGuiInterface;

public class GuiNpcCompanionStats extends GuiNPCInterface implements IGuiData {

   public static void addTopMenu(RoleCompanion role, Screen screen, int active) {
      GuiMenuTopButton button;
      if (screen instanceof IGuiInterface gui) {
         button = gui.addTopButton(1, gui.getX() + 4, gui.getY() - 27,
                         Component.translatable("menu.stats"), new ItemStack(Items.BOOK))
                 .setIsEnabled(active == 1);
         button = gui.addTopButton(2, button.getX() + button.getWidth(), button.getY(),
                         Component.translatable("companion.talent"), new ItemStack(Items.NETHER_STAR))
                 .setIsEnabled(active == 2);
         if (role.hasInv()) {
            button = gui.addTopButton(3, button.getX() + button.getWidth(), button.getY(),
                            Component.translatable("inv.inventory"), new ItemStack(Blocks.CHEST))
                    .setIsEnabled(active == 3);
         }
         if (role.job.getType() != EnumCompanionJobs.NONE) {
            gui.addTopButton(4, button.getX() + button.getWidth(), button.getY(),
                            Component.translatable("job.name"), new ItemStack(Items.CARROT))
                    .setIsEnabled(active == 4);
         }
      }
   }

   public static Component getJobName(EnumCompanionJobs job) {
      if (job == null) { return Component.translatable("gui.none"); }
      return switch (job) {
         case SHOP -> Component.translatable("job.shop");
         case FARMER -> Component.translatable("job.farmer");
         case GUARD -> Component.translatable("job.guard");
         case NONE -> Component.translatable("job.none");
         default -> Component.translatable("gui.none");
      };
   }

   private static final Identifier ARMOR_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/armor_empty");
   private static final Identifier ARMOR_FULL_SPRITE = Identifier.withDefaultNamespace("hud/armor_full");
   private static final Identifier ARMOR_HALF_SPRITE = Identifier.withDefaultNamespace("hud/armor_half");
   private static final Identifier HEART_CONTAINER_SPRITE = Identifier.withDefaultNamespace("hud/heart/container");
   private static final Identifier HEART_FULL_SPRITE = Identifier.withDefaultNamespace("hud/heart/full");
   private static final Identifier HEART_HALF_SPRITE = Identifier.withDefaultNamespace("hud/heart/half");
   private static final Identifier FOOD_EMPTY_SPRITE = Identifier.withDefaultNamespace("hud/food_empty");
   private static final Identifier FOOD_FULL_SPRITE = Identifier.withDefaultNamespace("hud/food_full");
   private static final Identifier FOOD_HALF_SPRITE = Identifier.withDefaultNamespace("hud/food_half");
   protected final RoleCompanion role;
   protected boolean isEating = false;

   public GuiNpcCompanionStats(EntityNPCInterface npc) {
      super(npc);
      setBackground("companion.png");
      imageWidth = 171;
      imageHeight = 166;

      role = (RoleCompanion)npc.role;
      Packets.sendServer(new SPacketNpcRoleGet());
   }

   @Override
   public void init() {
      super.init();
      int x = guiLeft + 4;
      int y = guiTop + 10;
      addLabel(0, x, y, Component.translatable("gui.name").append(": ")
              .append(npc.display.getName()));
      addLabel(1, x, y += 12, Component.translatable("companion.owner").append(": ")
              .append(role.ownerName));
      addLabel(2, x, y += 12, Component.translatable("companion.age").append(": ").append("" + role.ticksActive / 18000L)
              .append(" (").append(role.stage.name).append(")"));
      addLabel(3, x, y += 12, Component.translatable("companion.strength").append(": ")
              .append("" + npc.stats.melee.getStrength()));
      addLabel(4, x, y += 12, Component.translatable("companion.level").append(": ")
              .append("" + role.getTotalLevel()));
      addLabel(5, x, y + 12, Component.translatable("job.name").append(": ")
              .append(getJobName(role.job.getType())));
      addTopMenu(role, this, 1);
   }

   @Override
   public void buttonEvent(GuiButtonNop button) {
      switch (button.id) {
         case 2: {
            NoppesUtilServer.setEditingNpc(player, npc);
            CustomNpcs.proxy.openGui(npc, EnumGuiType.CompanionTalent, null);
            break;
         }
         case 3: Packets.sendServer(new SPacketCompanionOpenInv()); break;
         case 4: {
            NoppesUtilServer.setEditingNpc(player, npc);
            CustomNpcs.proxy.openGui(npc, EnumGuiType.CompanionTrader, null);
            break;
         }
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      if (isEating && !role.isEating()) { Packets.sendServer(new SPacketNpcRoleGet()); }
      isEating = role.isEating();
      super.drawNpc(graphics, 34, 150);
      drawHealth(graphics, guiTop + 88);
   }

   private void drawHealth(GuiGraphicsExtractor graphics, int y) {
      int max = role.getTotalArmorValue();
      int k;
      if (role.talents.containsKey(EnumCompanionTalent.ARMOR) || max > 0) {
         for(k = 0; k < 10; ++k) {
            int x = guiLeft + 66 + k * 10;
            if (k * 2 + 1 < max) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_FULL_SPRITE, x, y, 9, 9); }
            else if (k * 2 + 1 == max) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_HALF_SPRITE, x, y, 9, 9); }
            else { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARMOR_EMPTY_SPRITE, x, y, 9, 9); }
         }
         y += 10;
      }
      max = Mth.ceil(npc.getMaxHealth());
      k = (int) npc.getHealth();
      if (max > 40) {
         float scale = (float)max / 40.0F;
         k = (int)((float)k / scale);
         max = 40;
      }
      int maxHalf = max;
      int healthHalf = k;
      int hearts = (maxHalf + 1) / 2;
      for(int h = 0; h < hearts; ++h) {
         int x = guiLeft + 66 + h % 10 * 10;
         int offset = h / 10 * 10;
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_CONTAINER_SPRITE, x, y + offset, 9, 9);
         int filled = healthHalf - h * 2;
         if (filled >= 2) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_FULL_SPRITE, x, y + offset, 9, 9); }
         else if (filled == 1) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, HEART_HALF_SPRITE, x, y + offset, 9, 9); }
      }
      k = role.foodstats.getFoodLevel();
      y += 10;
      if (max > 20) {
         y += 10;
      }
      for(int f = 0; f < 10; ++f) {
         int x = guiLeft + 66 + f * 10;
         graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_EMPTY_SPRITE, x, y, 9, 9);
         int filled = k - f * 2;
         if (filled >= 2) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_FULL_SPRITE, x, y, 9, 9); }
         else if (filled == 1) { graphics.blitSprite(RenderPipelines.GUI_TEXTURED, FOOD_HALF_SPRITE, x, y, 9, 9); }
      }
   }

   @Override
   public void setGuiData(CompoundTag compound) { role.load(compound); }

}
