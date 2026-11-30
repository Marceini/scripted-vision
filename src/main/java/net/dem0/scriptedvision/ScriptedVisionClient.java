package net.dem0.scriptedvision;

import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

import net.dem0.scriptedvision.network.SVPackets;
import net.dem0.scriptedvision.client.SVOverlay;

/**
 * Client-only entry point. Wires up the {@link net.dem0.scriptedvision.client.ClientEffectManager} with a custom GUI
 * layer (rendered above all vanilla HUD layers) and registers the client-side payload handlers.
 *
 * <p>This class is only loaded on the physical client ({@link Dist#CLIENT}), so referencing client-only classes
 * from here is safe.</p>
 */
@Mod(value = ScriptedVision.MODID, dist = Dist.CLIENT)
@EventBusSubscriber(value = Dist.CLIENT, modid = ScriptedVision.MODID, bus = EventBusSubscriber.Bus.MOD)
public class ScriptedVisionClient {
    /**
     * Registers the screen-wide overlay layer on top of the vanilla HUD. Fired on the mod event bus.
     */
    @SubscribeEvent
    public static void onRegisterGuiLayers(RegisterGuiLayersEvent event) {
        // registerAboveAll places our layer after every vanilla HUD layer, so fades/flashes cover the whole HUD.
        event.registerAboveAll(
                ResourceLocation.fromNamespaceAndPath(ScriptedVision.MODID, "effects"),
                SVOverlay.INSTANCE);
    }

    /**
     * Registers the client-side handlers for the effect payloads. Fired on the mod event bus.
     */
    @SubscribeEvent
    public static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        SVPackets.registerClientHandlers(event);
    }
}
