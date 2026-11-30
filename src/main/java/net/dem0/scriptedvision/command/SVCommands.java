package net.dem0.scriptedvision.command;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;

import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.commands.arguments.selector.EntitySelector;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;

import net.dem0.scriptedvision.network.payload.CameraPayload;
import net.dem0.scriptedvision.network.payload.FadePayload;
import net.dem0.scriptedvision.network.payload.FlashPayload;
import net.dem0.scriptedvision.network.payload.PromptPayload;
import net.dem0.scriptedvision.network.payload.TrackPayload;
import net.dem0.scriptedvision.util.SVColors;

/**
 * The {@code /scriptedvision} command tree.
 *
 * <p>A player selector ({@code @p}, {@code @a}, {@code @r}, {@code @s}, or a player name) is placed immediately
 * after {@code /scriptedvision} and before the sub-command.</p>
 *
 * <pre>
 *   /scriptedvision [&lt;targets&gt;] fade   &lt;in|out&gt; &lt;color&gt; &lt;speed&gt; &lt;duration&gt;
 *   /scriptedvision [&lt;targets&gt;] prompt &lt;speed_in&gt; &lt;duration&gt; &lt;speed_out&gt; &lt;text...&gt;
 *   /scriptedvision [&lt;targets&gt;] flash  &lt;color&gt; &lt;peak_speed&gt; &lt;fade_out_speed&gt;
 *   /scriptedvision [&lt;targets&gt;] camera &lt;x&gt; &lt;y&gt; &lt;z&gt; &lt;yaw&gt; &lt;pitch&gt; &lt;zoom&gt; &lt;zoom_time&gt; &lt;duration&gt; [cinema_bars]
 * </pre>
 *
 * <p>Examples:</p>
 * <ul>
 *   <li>{@code /scriptedvision @p prompt 0.5 1 0.25 Hello world} — prompt for nearest player</li>
 *   <li>{@code /scriptedvision @a fade in #000000 1.5 3} — fade all players</li>
 *   <li>{@code /scriptedvision Steve flash #FF0000 0.1 2} — flash player named Steve</li>
 *   <li>{@code /scriptedvision prompt 0.5 1 0.25 No target specified — uses self/all}</li>
 * </ul>
 */
public final class SVCommands {
    private SVCommands() {}

    public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
        dispatcher.register(buildRoot("scriptedvision"));
        dispatcher.register(buildRoot("sv"));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildRoot(String name) {
        return Commands.literal(name)
                .requires(src -> src.hasPermission(2))
                .then(Commands.argument("targets", EntityArgument.players())
                        .then(buildFade())
                        .then(buildPrompt())
                        .then(buildFlash())
                        .then(buildCamera())
                        .then(buildTrack()));
    }

    // ---- target helpers --------------------------------------------------------

    /**
     * Resolve the target players for a command invocation.
     */
    private static Collection<ServerPlayer> resolveTargets(CommandContext<CommandSourceStack> ctx)
            throws CommandSyntaxException {
        return EntityArgument.getPlayers(ctx, "targets");
    }

    private static final SimpleCommandExceptionType BAD_COLOR =
            new SimpleCommandExceptionType(new LiteralMessage("Expected color #RRGGBB or RRGGBB"));
    private static final SimpleCommandExceptionType BAD_FADE_ARGS =
            new SimpleCommandExceptionType(new LiteralMessage("Usage: fade <color> <in_speed> <duration> <out_speed>"));
    private static final SimpleCommandExceptionType BAD_FLASH_ARGS =
            new SimpleCommandExceptionType(new LiteralMessage("Usage: flash <color> <peak_speed> <fade_out_speed>"));

    private static int parseColor(String input) throws CommandSyntaxException {
        try {
            return SVColors.parseRgb(input);
        } catch (IllegalArgumentException ignored) {
            throw BAD_COLOR.create();
        }
    }

    private static float parseNonNegativeFloat(String input, SimpleCommandExceptionType error)
            throws CommandSyntaxException {
        try {
            float value = Float.parseFloat(input);
            if (value >= 0.0f) {
                return value;
            }
        } catch (NumberFormatException ignored) {
        }
        throw error.create();
    }

    // ---- /scriptedvision [targets] fade ----------------------------------------

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildFade() {
        return Commands.literal("fade")
                .then(Commands.argument("args", StringArgumentType.greedyString())
                        .executes(SVCommands::runFade));
    }

    private static int runFade(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String[] args = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
        if (args.length != 4) {
            throw BAD_FADE_ARGS.create();
        }

        CommandSourceStack src = ctx.getSource();
        int rgb = parseColor(args[0]);
        float inSpeed = parseNonNegativeFloat(args[1], BAD_FADE_ARGS);
        float duration = parseNonNegativeFloat(args[2], BAD_FADE_ARGS);
        float outSpeed = parseNonNegativeFloat(args[3], BAD_FADE_ARGS);
        return dispatchToTargets(src, resolveTargets(ctx),
                new FadePayload(rgb, inSpeed, duration, outSpeed),
                "scriptedvision.command.fade");
    }

    // ---- /scriptedvision [targets] prompt ---------------------------------------

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildPrompt() {
        return Commands.literal("prompt")
                .then(Commands.argument("speed_in", FloatArgumentType.floatArg(0.0f))
                        .then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f))
                                .then(Commands.argument("speed_out", FloatArgumentType.floatArg(0.0f))
                                        .then(Commands.argument("text", com.mojang.brigadier.arguments.StringArgumentType.greedyString())
                                                .executes(SVCommands::runPrompt)))));
    }

    private static int runPrompt(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        float speedIn = FloatArgumentType.getFloat(ctx, "speed_in");
        float duration = FloatArgumentType.getFloat(ctx, "duration");
        float speedOut = FloatArgumentType.getFloat(ctx, "speed_out");
        String text = com.mojang.brigadier.arguments.StringArgumentType.getString(ctx, "text");
        return dispatchToTargets(src, resolveTargets(ctx),
                new PromptPayload(text, speedIn, duration, speedOut),
                "scriptedvision.command.prompt");
    }

    // ---- /scriptedvision [targets] flash ----------------------------------------

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildFlash() {
        return Commands.literal("flash")
                .then(Commands.argument("args", StringArgumentType.greedyString())
                        .executes(SVCommands::runFlash));
    }

    private static int runFlash(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String[] args = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
        if (args.length != 3) {
            throw BAD_FLASH_ARGS.create();
        }

        CommandSourceStack src = ctx.getSource();
        int rgb = parseColor(args[0]);
        float peak = parseNonNegativeFloat(args[1], BAD_FLASH_ARGS);
        float fadeOut = parseNonNegativeFloat(args[2], BAD_FLASH_ARGS);
        return dispatchToTargets(src, resolveTargets(ctx),
                new FlashPayload(rgb, peak, fadeOut),
                "scriptedvision.command.flash");
    }

    // ---- /scriptedvision [targets] camera --------------------------------------

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildCamera() {
        return Commands.literal("camera")
                .then(Commands.argument("x", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                        .then(Commands.argument("y", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                                .then(Commands.argument("z", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                                        .then(Commands.argument("yaw", FloatArgumentType.floatArg())
                                                .then(Commands.argument("pitch", FloatArgumentType.floatArg())
                                                        // zoom: magnification level, 0 = normal, 100 = strongest zoom.
                                                        .then(Commands.argument("zoom", FloatArgumentType.floatArg(0.0f, 100.0f))
                                                                .then(Commands.argument("zoom_time", FloatArgumentType.floatArg(0.0f))
                                                                        .then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f))
                                                                                .executes(ctx -> runCamera(ctx, true))
                                                                                .then(Commands.argument("cinema_bars", BoolArgumentType.bool())
                                                                                        .executes(ctx -> runCamera(ctx, BoolArgumentType.getBool(ctx, "cinema_bars"))))))))))));
    }

    private static int runCamera(CommandContext<CommandSourceStack> ctx, boolean cinemaBars) throws CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        double x = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "x");
        double y = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "y");
        double z = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "z");
        float yaw = FloatArgumentType.getFloat(ctx, "yaw");
        float pitch = FloatArgumentType.getFloat(ctx, "pitch");
        float zoom = FloatArgumentType.getFloat(ctx, "zoom");
        float zoomTime = FloatArgumentType.getFloat(ctx, "zoom_time");
        float duration = FloatArgumentType.getFloat(ctx, "duration");
        return dispatchToTargets(src, resolveTargets(ctx),
                new CameraPayload(x, y, z, yaw, pitch, zoom, zoomTime, duration, cinemaBars),
                "scriptedvision.command.camera");
    }

    // ---- /scriptedvision [targets] track ---------------------------------------

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildTrack() {
        var movement = Commands.argument("cinema_bars", BoolArgumentType.bool())
                .then(Commands.literal("direct")
                        .executes(ctx -> runTrack(ctx, false)))
                .then(Commands.literal("follow")
                        .executes(ctx -> runTrack(ctx, true)));

        return Commands.literal("target_camera")
                .then(Commands.argument("x", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                        .then(Commands.argument("y", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                                .then(Commands.argument("z", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
                                        .then(Commands.argument("target_mob", EntityArgument.entities())
                                                .then(Commands.argument("zoom", FloatArgumentType.floatArg(0.0f, 100.0f))
                                                        .then(Commands.argument("zoom_time", FloatArgumentType.floatArg(0.0f))
                                                                .then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f))
                                                                        .then(movement))))))));
    }

    private static int runTrack(CommandContext<CommandSourceStack> ctx, boolean followMode) throws CommandSyntaxException {
        EntitySelector selector = ctx.getArgument("target_mob", EntitySelector.class);
        if (selector.getMaxResults() != 1) {
            throw EntityArgument.ERROR_NOT_SINGLE_ENTITY.create();
        }

        CommandSourceStack src = ctx.getSource();
        double x = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "x");
        double y = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "y");
        double z = com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "z");
        var cameraTarget = EntityArgument.getEntity(ctx, "target_mob");
        float zoom = FloatArgumentType.getFloat(ctx, "zoom");
        float zoomTime = FloatArgumentType.getFloat(ctx, "zoom_time");
        float duration = FloatArgumentType.getFloat(ctx, "duration");
        boolean cinemaBars = BoolArgumentType.getBool(ctx, "cinema_bars");
        return dispatchToTargets(src, resolveTargets(ctx),
                new TrackPayload(x, y, z, cameraTarget.getUUID(), zoom, zoomTime, duration, cinemaBars, followMode),
                "scriptedvision.command.track");
    }

    // ---- dispatch helper ------------------------------------------------------

    /**
     * Sends the payload to the given collection of players and reports back to the source.
     */
    private static int dispatchToTargets(CommandSourceStack src,
                                         Collection<ServerPlayer> targets,
                                         net.minecraft.network.protocol.common.custom.CustomPacketPayload payload,
                                         String feedbackKey) {
        int count = 0;
        for (ServerPlayer player : targets) {
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload);
            count++;
        }
        int playerCount = count;
        src.sendSuccess(() -> Component.translatable(feedbackKey, playerCount), true);
        return playerCount;
    }
}
