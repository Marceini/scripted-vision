package net.dem0.scriptedvision;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.RegisterCommandsEvent;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.dem0.scriptedvision.command.SVCommands;
import net.dem0.scriptedvision.network.SVPackets;

/**
 * Scripted Vision — a cinematic visual-effects toolkit for mapmakers.
 *
 * <p>The mod exposes a single {@code /scriptedvision} command (runnable from command blocks and the server console)
 * that triggers screen-wide overlays on the target players: full-screen colour {@code fade}s, atmospheric title
 * {@code prompt}s and momentary {@code flash} effects. Effects are evaluated and dispatched on the server and rendered
 * on the client via custom GUI layers, so no client-side install of the command is required.</p>
 */
@Mod(ScriptedVision.MODID)
public class ScriptedVision {
    public static final String MODID = "scriptedvision";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ScriptedVision(net.neoforged.bus.api.IEventBus modEventBus) {
        // Custom payloads are registered on the mod event bus.
        modEventBus.addListener(ScriptedVision::onRegisterPayloads);
        // Commands are registered on the game (NeoForge) event bus.
        NeoForge.EVENT_BUS.register(this);
    }

    private static void onRegisterPayloads(RegisterPayloadHandlersEvent event) {
        SVPackets.register(event);
    }

    @SubscribeEvent
    public void onRegisterCommands(RegisterCommandsEvent event) {
        SVCommands.register(event.getDispatcher());
    }
}
