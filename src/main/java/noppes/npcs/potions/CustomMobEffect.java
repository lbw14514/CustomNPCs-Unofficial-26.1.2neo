package noppes.npcs.potions;

import net.minecraft.core.Holder;

import noppes.npcs.util.StackNbt;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectCategory;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.*;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.IClientMobEffectExtensions;
import net.neoforged.neoforge.event.entity.living.MobEffectEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.EventHooks;
import noppes.npcs.api.ICustomElement;
import noppes.npcs.api.INbt;
import noppes.npcs.api.event.CustomPotionEvent;
import noppes.npcs.api.wrapper.NBTWrapper;
import noppes.npcs.client.renderer.effects.CustomMobEffectRenderer;
import noppes.npcs.constants.EnumScriptType;
import noppes.npcs.shared.common.util.LogWriter;
import noppes.npcs.util.ValueUtil;

import javax.annotation.Nonnull;
import javax.annotation.Nullable;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

// MobEffects; OLD: PotionType
@EventBusSubscriber(modid = CustomNpcs.MODID)
public class CustomMobEffect extends MobEffect implements ICustomElement {

    private static final ThreadLocal<Map<LivingEntity, Set<MobEffect>>> END_DISPATCHING =
            ThreadLocal.withInitial(() -> new IdentityHashMap<>());

    protected final @Nonnull CompoundTag nbtData;
    protected final @Nonnull ItemStack cureItem;

    @SuppressWarnings("unused")
    public CustomMobEffect(@Nonnull MobEffectCategory category, @Nonnull Identifier location, @Nonnull CompoundTag nbtPotion) {
        super(category, nbtPotion.getIntOr("LiquidColor", 0));
        nbtData = nbtPotion;

        if (nbtPotion.contains("CureItem")) { cureItem = StackNbt.load(nbtPotion.getCompoundOrEmpty("CureItem")); }
        else { cureItem = ItemStack.EMPTY; }

        if (nbtPotion.contains("Modifiers")) {
            for (int i = 0; i < nbtPotion.getListOrEmpty("Modifiers").size(); i++) {
                CompoundTag potionModifier = nbtPotion.getListOrEmpty("Modifiers").getCompoundOrEmpty(i);
                try {
                    double d = potionModifier.getDoubleOr("AttributeDefValue", 0.0d);
                    double m = potionModifier.getDoubleOr("AttributeMinValue", 0.0d);
                    double n = potionModifier.getDoubleOr("AttributeMaxValue", 0.0d);
                    UUID uuid;
                    try { uuid = UUID.fromString(potionModifier.getStringOr("UUID", "")); }
                    catch (Exception e) { uuid = UUID.randomUUID(); }
                    RangedAttribute rangedAttribute = new RangedAttribute(potionModifier.getStringOr("AttributeName", ""),
                            ValueUtil.correctDouble(d, m, n), ValueUtil.min(m, n), ValueUtil.max(m, n));
                    addAttributeModifier(Holder.direct(rangedAttribute),
                            noppes.npcs.api.wrapper.data.AttributeHelper.toModifierId(uuid.toString()), potionModifier.getDoubleOr("Amount", 0.0d),
                            switch (potionModifier.getIntOr("Operation", 0)) {
                                case 1 -> AttributeModifier.Operation.ADD_MULTIPLIED_BASE;
                                case 2 -> AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL;
                                default -> AttributeModifier.Operation.ADD_VALUE;
                            });
                }
                catch (Exception e) { LogWriter.error("Error create or added attribute modifier #" + i + " to custom potion: \"" + getCustomName() + "\"", e); }
            }
        }
    }

    @Override
    public void applyInstantenousEffect(net.minecraft.server.level.ServerLevel serverLevel, @Nullable Entity source, @Nullable Entity indirectSource,
                                        @Nonnull LivingEntity entityLiving, int amplifier, double health) {
        EventHooks.onCustomPotionEvent(new CustomPotionEvent.AffectEntity(this, source, indirectSource,
                entityLiving, amplifier, health), EnumScriptType.POTION_AFFECT);
    }

    @Override
    public boolean shouldApplyEffectTickThisTick(int duration, int amplifier) {
        int step = nbtData.contains("Duration") ? nbtData.getIntOr("Duration", 0) : 10;
        boolean isReady = duration % step == 0;
        if (isReady || duration % 10 == 0) {
            CustomPotionEvent.IsReadyEvent event = new CustomPotionEvent.IsReadyEvent(this, isReady, duration, amplifier);
            EventHooks.onCustomPotionEvent(event, EnumScriptType.POTION_IS_READY);
            isReady = event.isReady;
        }
        return isReady;
    }

    @Override
    public boolean applyEffectTick(@Nonnull net.minecraft.server.level.ServerLevel serverLevel, LivingEntity entityLiving, int amplifier) {
        EventHooks.onCustomPotionEvent(new CustomPotionEvent.PerformEffect(this, entityLiving, amplifier), EnumScriptType.POTION_PERFORM);
        return true;
    }

    @Override
    public void removeAttributeModifiers(@Nonnull AttributeMap attributeMapIn) {
        // 26.1 该钩子不再带实体与等级 EndEffect 改由事件与 onMobRemoved 派发
        super.removeAttributeModifiers(attributeMapIn);
    }

    @Override
    public void onMobRemoved(@Nonnull net.minecraft.server.level.ServerLevel level, @Nonnull LivingEntity mob, int amplifier, @Nonnull Entity.RemovalReason reason) {
        super.onMobRemoved(level, mob, amplifier, reason);
        dispatchEndEffect(mob, this, amplifier);
    }

    @SubscribeEvent
    public static void onEffectExpired(MobEffectEvent.Expired event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null && instance.getEffect().value() instanceof CustomMobEffect effect) {
            dispatchEndEffect(event.getEntity(), effect, instance.getAmplifier());
        }
    }

    @SubscribeEvent
    public static void onEffectRemoved(MobEffectEvent.Remove event) {
        MobEffectInstance instance = event.getEffectInstance();
        if (instance != null && event.getEffect().value() instanceof CustomMobEffect effect) {
            dispatchEndEffect(event.getEntity(), effect, instance.getAmplifier());
        }
    }

    private static void dispatchEndEffect(LivingEntity entity, CustomMobEffect effect, int amplifier) {
        if (entity == null) { return; }
        Map<LivingEntity, Set<MobEffect>> pending = END_DISPATCHING.get();
        Set<MobEffect> effects = pending.computeIfAbsent(entity, e -> Collections.newSetFromMap(new IdentityHashMap<MobEffect, Boolean>()));
        // 脚本在 endEffect 里再次移除同一效果时不重复派发
        if (!effects.add(effect)) { return; }
        try {
            EventHooks.onCustomPotionEvent(new CustomPotionEvent.EndEffect(effect, entity, amplifier), EnumScriptType.POTION_END);
        }
        finally {
            effects.remove(effect);
            if (effects.isEmpty()) { pending.remove(entity); }
            if (pending.isEmpty()) { END_DISPATCHING.remove(); }
        }
    }

    @Override
    public String getCustomName() { return nbtData.getStringOr("RegistryName", ""); }

    @Override
    public INbt getCustomNbt() { return new NBTWrapper(nbtData); }

    @Override
    public int getElementType() {
        if (nbtData.contains("ItemType")) { return nbtData.getByteOr("ItemType", (byte) 0); }
        return 7;
    }

    @Override
    public boolean showInCreative() { return !nbtData.contains("ShowInCreative") || nbtData.getBooleanOr("ShowInCreative", false); }

}
