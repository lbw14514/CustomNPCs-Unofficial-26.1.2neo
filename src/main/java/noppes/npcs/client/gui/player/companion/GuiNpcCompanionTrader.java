package noppes.npcs.client.gui.player.companion;

import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.network.chat.Component;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.client.CustomNpcResourceListener;
import noppes.npcs.client.gui.util.GuiNPCInterface;
import noppes.npcs.constants.EnumCompanionJobs;
import noppes.npcs.constants.EnumGuiType;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.server.SPacketCompanionOpenInv;
import noppes.npcs.roles.RoleCompanion;
import noppes.npcs.shared.client.gui.components.GuiButtonNop;

public class GuiNpcCompanionTrader extends GuiNPCInterface {

   protected final RoleCompanion role;
   private Component jobDescription = Component.empty();

   public GuiNpcCompanionTrader(EntityNPCInterface npc) {
      super(npc);
      setBackground("companion.png");
      imageWidth = 171;
      imageHeight = 166;

      role = (RoleCompanion) npc.role;
   }

   @Override
   public void init() {
      super.init();
      int x = guiLeft + 8;
      int y = guiTop + 8;
      // 原版无同伴交易数据 这里只展示同伴与职业信息 不编造交易流程
      addLabel(0, x, y, Component.translatable("companion.trader.title"));
      addLabel(1, x, y += 14, Component.translatable("gui.name").append(": ")
              .append(npc.display.getName()));
      addLabel(2, x, y += 12, Component.translatable("companion.owner").append(": ")
              .append(role.ownerName));
      addLabel(3, x, y += 12, Component.translatable("job.name").append(": ")
              .append(GuiNpcCompanionStats.getJobName(role.job.getType())));
      jobDescription = getJobDescription(role.job.getType());
      if (role.hasInv()) {
         addButton(3, guiLeft + 100, guiTop + 118, Component.translatable("inv.inventory"))
                 .setSize(64, 16);
      }
      addButton(66, guiLeft + 100, guiTop + 140, Component.translatable("gui.close"))
              .setSize(64, 16);
      GuiNpcCompanionStats.addTopMenu(role, this, 4);
   }

   @Override
   public void buttonEvent(GuiButtonNop button) {
      switch (button.id) {
         case 1: {
            NoppesUtilServer.setEditingNpc(player, npc);
            CustomNpcs.proxy.openGui(npc, EnumGuiType.Companion, null);
            break;
         }
         case 2: {
            NoppesUtilServer.setEditingNpc(player, npc);
            CustomNpcs.proxy.openGui(npc, EnumGuiType.CompanionTalent, null);
            break;
         }
         case 3: {
            NoppesUtilServer.setEditingNpc(player, npc);
            Packets.sendServer(new SPacketCompanionOpenInv());
            break;
         }
         case 66: onClose(); break;
      }
   }

   @Override
   public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTicks) {
      super.extractRenderState(graphics, mouseX, mouseY, partialTicks);
      super.drawNpc(graphics, 34, 150);
      graphics.textWithWordWrap(minecraft.font, jobDescription, guiLeft + 8, guiTop + 56,
              imageWidth - 16, CustomNpcResourceListener.DefaultTextColor);
   }

   private Component getJobDescription(EnumCompanionJobs job) {
      if (job == null) { return Component.translatable("companion.trader.none"); }
      return switch (job) {
         case SHOP -> Component.translatable("companion.trader.shop");
         case FARMER -> Component.translatable("companion.trader.farmer");
         case GUARD -> Component.translatable("companion.trader.guard");
         default -> Component.translatable("companion.trader.none");
      };
   }

}
