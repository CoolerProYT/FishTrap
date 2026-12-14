package com.coolerpromc.fishtrap;

import com.coolerpromc.fishtrap.network.HandledCustomPacketPayload;
import com.coolerpromc.fishtrap.platform.ServicesClient;
import com.coolerpromc.fishtrap.platform.util.NeoForgePayloadContext;
import com.coolerpromc.fishtrap.platform.services.client.IRegistryHelper;
import net.minecraft.client.core.registries.ClientRegistries;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.MenuAccess;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.MenuType;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.NonNull;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.client.network.event.RegisterClientPayloadHandlersEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

@Mod(dist = Dist.CLIENT, value = Constants.MODID)
@EventBusSubscriber(modid = Constants.MODID, value = Dist.CLIENT)
public class NeoForgeFishTrapClient {
    public NeoForgeFishTrapClient(IEventBus eventBus){
        FishTrapClient.init();
    }

    @SubscribeEvent
    public static void onRegister(RegisterEvent event) {
        if (event.getRegistryKey().equals(ClientRegistries.ENTITY_RENDERER)) {
            initRenderers();
            ServicesClient.REGISTRY.applyEntityRendererRegistrations(new IRegistryHelper.EntityRendererRegistrar() {
                @Override
                public <T extends Entity> void register(EntityType<T> type, EntityRendererProvider<T> provider) {
                    event.register(ClientRegistries.ENTITY_RENDERER, BuiltInRegistries.ENTITY_TYPE.getKey(type), () -> provider);
                }
            });
        } else if (event.getRegistryKey().equals(ClientRegistries.BLOCK_ENTITY_RENDERER)) {
            initRenderers();
            ServicesClient.REGISTRY.applyBlockEntityRendererRegistrations(new IRegistryHelper.BlockEntityRendererRegistrar() {
                @Override
                public <T extends BlockEntity, S extends BlockEntityRenderState> void register(BlockEntityType<? extends T> type, BlockEntityRendererProvider<T, S> provider) {
                    event.register(ClientRegistries.BLOCK_ENTITY_RENDERER, BuiltInRegistries.BLOCK_ENTITY_TYPE.getKey(type), () -> provider);
                }
            });
        } else if (event.getRegistryKey().equals(ClientRegistries.MENU_SCREEN)) {
            FishTrapClient.initMenuScreen();
            ServicesClient.REGISTRY.applyMenuScreenRegistrations(new IRegistryHelper.MenuScreenRegistrar() {
                @Override
                public <M extends AbstractContainerMenu, U extends Screen & MenuAccess<M>> void register(MenuType<? extends M> type, MenuScreens.ScreenConstructor<M, @NonNull U> constructor) {
                    event.register(ClientRegistries.MENU_SCREEN, BuiltInRegistries.MENU.getKey(type), () -> constructor);
                }
            });
        } else if (event.getRegistryKey().equals(ClientRegistries.ITEM_TINT_SOURCE_TYPE)) {
            FishTrapClient.initItemTintSource();
            ServicesClient.REGISTRY.applyItemTintSourceRegistrations((id, codec) -> event.register(ClientRegistries.ITEM_TINT_SOURCE_TYPE, id, () -> codec));
        } else if (event.getRegistryKey().equals(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE)) {
            FishTrapClient.initItemCondition();
            ServicesClient.REGISTRY.applyItemConditionRegistrations((id, codec) -> event.register(ClientRegistries.CONDITIONAL_ITEM_MODEL_PROPERTY_TYPE, id, () -> codec));
        } else if (event.getRegistryKey().equals(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE)) {
            FishTrapClient.initItemSelect();
            ServicesClient.REGISTRY.applyItemSelectRegistrations((id, type) -> event.register(ClientRegistries.SELECT_ITEM_MODEL_PROPERTY_TYPE, id, () -> type));
        } else if (event.getRegistryKey().equals(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE)) {
            FishTrapClient.initSpecialModelRenderer();
            ServicesClient.REGISTRY.applySpecialModelRendererRegistrations((id, codec) -> event.register(ClientRegistries.SPECIAL_MODEL_RENDERER_TYPE, id, () -> codec));
        }
    }

    // initRenderer() collects both entity and block entity renderers, which now register in two separate RegisterEvents.
    private static boolean renderersInitialized;

    private static void initRenderers() {
        if (!renderersInitialized) {
            renderersInitialized = true;
            FishTrapClient.initRenderer();
        }
    }

    @SubscribeEvent
    public static void registerLayerDefinitions(EntityRenderersEvent.RegisterLayerDefinitions event) {
        FishTrapClient.initModelLayer();
        ServicesClient.REGISTRY.applyEntityModelLayerRegistrations(event::registerLayerDefinition);
    }

    @SubscribeEvent
    public static void onRegisterGuiLayer(RegisterGuiLayersEvent event) {
        FishTrapClient.initGuiLayer();
        ServicesClient.REGISTRY.applyGuiLayerRegistrations((id, layer) -> event.registerAboveAll(id, layer::render));
    }

    @SubscribeEvent
    public static void onAddClientReloadListeners(AddClientReloadListenersEvent event) {
        FishTrapClient.initClientReloadListener();
        ServicesClient.REGISTRY.applyClientReloadListenerRegistrations(event::addListener);
    }

    @SubscribeEvent
    public static void onRegisterClientPayloadHandlers(RegisterClientPayloadHandlersEvent event) {
        FishTrapClient.initClientPayloadHandler();
        ServicesClient.REGISTRY.applyClientPayloadReceiverRegistrations(new NeoForgePayloadRegistrar(event)::register);
    }

    @SubscribeEvent
    public static void onItemTooltip(ItemTooltipEvent event) {
        FishTrapClient.appendTooltip(event.getItemStack(), event.getToolTip());
    }

    private record NeoForgePayloadRegistrar(RegisterClientPayloadHandlersEvent event) {
        private <T extends HandledCustomPacketPayload> void register(CustomPacketPayload.Type<T> type) {
            event.register(type, (payload, context) -> payload.handle(new NeoForgePayloadContext(context)));
        }
    }
}
