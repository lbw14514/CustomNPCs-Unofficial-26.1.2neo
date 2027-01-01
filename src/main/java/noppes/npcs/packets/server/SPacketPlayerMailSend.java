package noppes.npcs.packets.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import noppes.npcs.CustomNpcs;
import noppes.npcs.EventHooks;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.api.event.RoleEvent;
import noppes.npcs.containers.ContainerMail;
import noppes.npcs.controllers.PlayerDataController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.controllers.data.PlayerMail;
import noppes.npcs.entity.EntityNPCInterface;
import noppes.npcs.shared.common.PacketServerBasic;

import java.util.List;

public class SPacketPlayerMailSend extends PacketServerBasic {

   protected static int channelId;
   private final CompoundTag compound;
   private final String username;
   private final long cost;

   public SPacketPlayerMailSend(String usernameIn, long costIn, CompoundTag compoundIn) {
      username = usernameIn;
      compound = compoundIn;
      cost = costIn;
   }

   @Override
   public boolean requiresNpc() { return false; }

   @Override
   public List<PermissionNode<Boolean>> getPermission() { return null; }

   @Override
   public boolean toolAllowed(ItemStack item) { return true; }

   public static void encode(SPacketPlayerMailSend msg, FriendlyByteBuf buf) {
      buf.writeUtf(msg.username);
      buf.writeLong(msg.cost);
      buf.writeNbt(msg.compound);
   }

   public static SPacketPlayerMailSend decode(FriendlyByteBuf buf) { return new SPacketPlayerMailSend(buf.readUtf(), buf.readLong(), buf.readNbt()); }

   @Override
   public int getChannelId() { return channelId; }

   @Override
   protected void handle() {
      CustomNpcs.debugData.start("Packets");
      // 7-20 没开邮件界面直接返回 不能强转任意菜单
      if (!(player.containerMenu instanceof ContainerMail container)) {
         CustomNpcs.debugData.end("Packets");
         return;
      }
      if (username.equalsIgnoreCase(player.getName().getString()) && !(CustomNpcs.MailSendToYourself || player.isCreative())) {
         NoppesUtilServer.sendGuiError(player, 2);
      }
      else {
         String name = PlayerDataController.instance.hasPlayer(username);
         if (name.isEmpty()) {
            NoppesUtilServer.sendGuiError(player, 0);
         }
         else {
            PlayerMail mail = new PlayerMail();
            String s = player.getDisplayName().getString();
            if (!s.equals(player.getName().getString())) { s = s + "(" + player.getName() + ")"; }
            mail.load(compound);
            for (int i = 0; i < 4; i++) { mail.items.set(i, container.mail.items.get(i)); }
            // 7-05 邮费按服务端配置复算 不信客户端发来的 cost
            long totalCost = calculateCost(mail);
            if (!player.isCreative() && totalCost > PlayerData.get(player).game.getMoney()) {
               NoppesUtilServer.sendGuiError(player, 3);
            }
            else if (!mail.title.isEmpty()) {
               mail.sender = s;
               CompoundTag comp = new CompoundTag();
               comp.putString("username", name);
               NoppesUtilServer.sendGuiClose(player, comp);
               EntityNPCInterface npc2 = NoppesUtilServer.getEditingNpc(player);
               if (npc2 == null || !EventHooks.onNPCRole(npc2, new RoleEvent.MailmanEvent(player, npc2.wrappedNPC, mail))) {
                  if (!player.isCreative() && totalCost > 0) {
                     PlayerData.get(player).game.addMoney(-totalCost);
                  }
                  PlayerDataController.instance.addPlayerMessage(player.level().getServer(), name, mail);
                  player.sendSystemMessage(Component.translatable("mailbox.success", name));
               }
            }
            else { NoppesUtilServer.sendGuiError(player, 1); }
         }
      }
      CustomNpcs.debugData.end("Packets");
   }

   // 与 GuiMailmanWrite 的显示公式保持一致 基础费 页数 附件 钱款及手续费 赎金及费率
   private long calculateCost(PlayerMail mail) {
      long total = CustomNpcs.MailCostSendingLetter[0];
      ListTag pages = mail.message.getListOrEmpty("pages");
      for (int i = 0; i < pages.size(); ++i) {
         if (pages.getStringOr(i, "").isEmpty()) { continue; }
         total += CustomNpcs.MailCostSendingLetter[1];
      }
      for (int i = 0; i < 4; i++) {
         ItemStack stack = mail.items.get(i);
         if (stack.isEmpty()) { continue; }
         total += (int) ((float) CustomNpcs.MailCostSendingLetter[2] * (float) stack.getCount() / (float) stack.getMaxStackSize());
      }
      if (mail.money > 0) {
         total += (long) ((float) mail.money * (float) CustomNpcs.MailCostSendingLetter[3] / 100.0f);
         total += mail.money;
      }
      if (mail.ransom > 0) {
         total += (long) (int) ((float) mail.ransom * (float) CustomNpcs.MailCostSendingLetter[4] / 100.0f);
      }
      return total;
   }

}
