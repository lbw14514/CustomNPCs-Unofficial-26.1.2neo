package noppes.npcs.packets.server;

import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.server.permission.nodes.PermissionNode;
import noppes.npcs.CustomNpcs;
import noppes.npcs.CustomNpcsPermissions;
import noppes.npcs.containers.ContainerNPCBank;
import noppes.npcs.controllers.PlayerDataController;
import noppes.npcs.controllers.data.PlayerData;
import noppes.npcs.shared.common.PacketServerBasic;

import java.util.List;

public class SPacketBankOpenPlayer extends PacketServerBasic {

    protected static int channelId;
    private final int bankId;
    private final String playerName;

    public SPacketBankOpenPlayer(int bankIdIn, String playerNameIn) {
        bankId = bankIdIn;
        playerName = playerNameIn;
    }

    @Override
    public boolean requiresNpc() { return false; }

    @Override
    public List<PermissionNode<Boolean>> getPermission() {
        return List.of(CustomNpcsPermissions.GLOBAL_PLAYERDATA, CustomNpcsPermissions.GLOBAL_BANK);
    }

    @Override
    public boolean toolAllowed(ItemStack item) { return true; }

    public static void encode(SPacketBankOpenPlayer msg, FriendlyByteBuf buf) {
        buf.writeInt(msg.bankId);
        buf.writeUtf(msg.playerName);
    }

    public static SPacketBankOpenPlayer decode(FriendlyByteBuf buf) { return new SPacketBankOpenPlayer(buf.readInt(), buf.readUtf()); }

    @Override
    public int getChannelId() { return channelId; }

    @Override
    protected void handle() {
        CustomNpcs.debugData.start("Packets");
        // 先确认目标玩家与银行存在 再写入切换目标 避免无效参数留下静态状态污染后续银行界面
        if (playerName != null && !playerName.isEmpty()) {
            PlayerData data = PlayerDataController.instance.getDataFromUsername(CustomNpcs.Server, playerName);
            if (data != null && data.bankData.hasBank(bankId)) {
                ContainerNPCBank.editPlayerBankData = playerName;
                data.bankData.get(bankId).openToPlayer(player, 0, 0, 0, 1);
            }
        }
        CustomNpcs.debugData.end("Packets");
    }

}