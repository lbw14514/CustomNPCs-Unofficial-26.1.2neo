package noppes.npcs.client.compat;

import net.minecraft.core.registries.BuiltInRegistries;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import noppes.npcs.CustomNpcs;
import noppes.npcs.client.renderer.effects.CustomMobEffectRenderer;
import noppes.npcs.potions.CustomMobEffect;

@OnlyIn(Dist.CLIENT)
@EventBusSubscriber(modid = CustomNpcs.MODID, value = Dist.CLIENT)
public final class ClientEffectCompat {

    private ClientEffectCompat() {}

    // 26.1 MobEffect.initializeClient 已移除 自定义药水的图标与可见性扩展改由该事件按实例注册
    @SubscribeEvent
    public static void onRegisterClientExtensions(RegisterClientExtensionsEvent event) {
        // 直接扫描实际注册表 保证 custom_items.js 加载出的每个 CustomMobEffect 都拿到渲染扩展
        BuiltInRegistries.MOB_EFFECT.stream()
                .filter(CustomMobEffect.class::isInstance)
                .map(CustomMobEffect.class::cast)
                .forEach(effect -> event.registerMobEffect(new CustomMobEffectRenderer(effect), effect));
    }
}
