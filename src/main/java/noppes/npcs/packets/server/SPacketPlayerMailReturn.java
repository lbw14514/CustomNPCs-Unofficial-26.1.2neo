package noppes.npcs.packets.server;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import noppes.npcs.CustomNpcs;
import noppes.npcs.controllers.PlayerDataController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.controllers.data.PlayerMail;
import noppes.npcs.packets.Packets;
import noppes.npcs.packets.client.PacketGuiData;
import noppes.npcs.packets.client.PacketSyncUpdate;
import noppes.npcs.shared.common.PacketServerBasic;
import noppes.npcs.util.Util;

import java.util.List;

public class SPacketPlayerMailReturn extends PacketServerBasic {

    protected static int channelId;
    private final long id;

    public SPacketPlayerMailReturn(long idIn) { id = idIn; }

    @Override
    public boolean requiresNpc() { return false; }

    @Override
    public List<PermissionNode<Boolean>> getPermission() { return null; }

    @Override
    public boolean toolAllowed(ItemStack item) { return true; }

    public static void encode(SPacketPlayerMailReturn msg, FriendlyByteBuf buf) { buf.writeLong(msg.id); }

    public static SPacketPlayerMailReturn decode(FriendlyByteBuf buf) { return new SPacketPlayerMailReturn(buf.readLong()); }

    @Override
    public int getChannelId() { return channelId; }

    @Override
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        PlayerData data = PlayerData.get(player);
        PlayerMail mail = data.mailData.get(id);
        if (mail != null) {
            // 7-06 先按原寄件人移出收件人邮箱 再改副本退回寄件人
            String originalSender = mail.sender;
            data.mailData.playerMails.removeIf(m -> m.timeWhenReceived == id && m.sender.equals(originalSender));
            PlayerData plData = PlayerDataController.instance.getDataFromUsername(player.level().getServer(), originalSender);
            if (plData == null) {
                if (!originalSender.isEmpty()) { player.sendSystemMessage(Component.translatable("mailbox.error.return.player", originalSender)); }
            }
            else {
                PlayerMail returned = mail.copy();
                returned.sender = originalSender + Util.instance.getOldFormattedText(Component.translatable("mailbox.returned"));
                returned.returned = true;
                returned.ransom = 0;
                returned.beenRead = false;
                plData.mailData.addMail(returned);
                plData.save(false);
            }
            CompoundTag compound = data.mailData.save(new CompoundTag());
            Packets.send(player, new PacketSyncUpdate(0, 12, compound));
            Packets.send(player, new PacketGuiData(compound));
        }
        CustomNpcs.debugData.end("Packets");
    }

}