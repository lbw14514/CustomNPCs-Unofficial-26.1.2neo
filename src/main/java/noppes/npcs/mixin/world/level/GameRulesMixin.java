package noppes.npcs.mixin.world.level;

import com.mojang.brigadier.arguments.ArgumentType;
import com.mojang.serialization.Codec;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.flag.FeatureFlagSet;
import net.minecraft.world.level.gamerules.GameRule;
import net.minecraft.world.level.gamerules.GameRuleCategory;
import net.minecraft.world.level.gamerules.GameRuleType;
import net.minecraft.world.level.gamerules.GameRules;
import noppes.npcs.CustomNpcs;
import noppes.npcs.NoppesUtilServer;
import noppes.npcs.blocks.custom.CustomBlockLiquid;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.ModData;
import noppes.npcs.util.NBTJsonUtil;
import noppes.npcs.util.Util;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

import java.io.File;
import java.util.function.ToIntFunction;

@Mixin(value = GameRules.class, priority = 498)
public class GameRulesMixin {

    // 26.1 的 register 是公开静态方法 直接注入尾部 选在 water_source_conversion 注册时触发 与原版时序一致
    @Inject(method = "register", at = @At("TAIL"))
    private static <T> void registerAddFluids(String id, GameRuleCategory category, GameRuleType typeHint,
                                              ArgumentType<T> argumentType, Codec<T> codec, T defaultValue,
                                              FeatureFlagSet requiredFeatures, GameRules.VisitorCaller<T> visitorCaller,
                                              ToIntFunction<T> commandResultFunction,
                                              CallbackInfoReturnable<GameRule<T>> cir) {
        if (!"water_source_conversion".equals(id) || category != GameRuleCategory.UPDATES) { return; }
        File blocksFile = new File(CustomNpcs.Dir, "custom_blocks.js");
        CompoundTag nbtBlocks = new CompoundTag();
        try { if (blocksFile.exists()) { nbtBlocks = NBTJsonUtil.LoadFile(blocksFile); } }
        catch (Exception e) { LogWriter.error("Try Load custom_blocks.js: ", e); }
        ListTag blocks = nbtBlocks.getListOrEmpty("Blocks");
        boolean hasExample = false;
        for (int i = 0; i < blocks.size(); i++) {
            if (blocks.getCompoundOrEmpty(i).getStringOr("RegistryName", "").equals("liquidexample")) {
                hasExample = true;
                break;
            }
        }
        if (!blocksFile.exists() || !nbtBlocks.contains("Blocks") || !hasExample) {
            if (!nbtBlocks.contains("Blocks")) { nbtBlocks.put("Blocks", new ListTag()); }
            if (!hasExample) {
                CompoundTag examples = ModData.getExampleBlocks();
                ListTag exampleBlocks = examples.getListOrEmpty("Blocks");
                for (int i = 0; i < exampleBlocks.size(); i++) {
                    CompoundTag example = exampleBlocks.getCompoundOrEmpty(i);
                    if (example.getStringOr("RegistryName", "").equals("liquidexample")) {
                        nbtBlocks.getListOrEmpty("Blocks").add(example);
                    }
                }
            }
            Util.instance.saveFile(blocksFile, nbtBlocks);
        }
        blocks = nbtBlocks.getListOrEmpty("Blocks");
        for (int i = 0; i < blocks.size(); i++) {
            CompoundTag nbtBlock = blocks.getCompoundOrEmpty(i);
            if (nbtBlock.getByteOr("BlockType", (byte) 0) != (byte) 1
                    || !nbtBlock.contains("HasInGameRules") || !nbtBlock.getBooleanOr("HasInGameRules", false)) { continue; }
            String registryName = nbtBlock.getStringOr("RegistryName", "");
            if (registryName.isEmpty() || CustomBlockLiquid.gameRules.containsKey(registryName)) { continue; }
            // 26.1 规则 id 是 Identifier 不接受大写 用 validPath 转小写 保留原名结构
            String ruleId = NoppesUtilServer.validPath("custom_fluid_" + registryName + "SourceConversion");
            if (BuiltInRegistries.GAME_RULE.containsKey(Identifier.withDefaultNamespace(ruleId))) { continue; }
            CustomBlockLiquid.gameRules.put(registryName,
                    GameRules.registerBoolean(ruleId, GameRuleCategory.UPDATES, true));
            LogWriter.info("Add Fluid GameRules \"" + ruleId + "\"");
        }
    }
}
