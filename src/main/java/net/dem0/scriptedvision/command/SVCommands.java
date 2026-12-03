package net.dem0.scriptedvision.command;

import java.util.Collection;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.LiteralMessage;
import com.mojang.brigadier.arguments.BoolArgumentType;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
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
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

import net.dem0.scriptedvision.network.payload.*;
import net.dem0.scriptedvision.util.SVColors;

public final class SVCommands {
    private SVCommands() {}

    private static final float EARTHQUAKE_YAW_PER_INTENSITY   = 0.5f;
    private static final float EARTHQUAKE_ROLL_PER_INTENSITY  = 0.3f;
    private static final float EARTHQUAKE_BASE_FREQUENCY      = 10.0f;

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
                        .then(buildTrack())
                        .then(buildShake())
                        .then(buildEarthquake()));
    }

    private static Collection<ServerPlayer> resolveTargets(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        return EntityArgument.getPlayers(ctx, "targets");
    }

    private static final SimpleCommandExceptionType BAD_COLOR = new SimpleCommandExceptionType(new LiteralMessage("Expected color #RRGGBB or RRGGBB"));
    private static final SimpleCommandExceptionType BAD_FADE_ARGS = new SimpleCommandExceptionType(new LiteralMessage("Usage: fade <color> <in_speed> <duration> <out_speed>"));
    private static final SimpleCommandExceptionType BAD_FLASH_ARGS = new SimpleCommandExceptionType(new LiteralMessage("Usage: flash <color> <peak_speed> <fade_out_speed>"));

    private static int parseColor(String input) throws CommandSyntaxException {
        try { return SVColors.parseRgb(input); }
        catch (IllegalArgumentException ignored) { throw BAD_COLOR.create(); }
    }

    private static float parseNonNegativeFloat(String input, SimpleCommandExceptionType error) throws CommandSyntaxException {
        try { float value = Float.parseFloat(input); if (value >= 0.0f) return value; } catch (NumberFormatException ignored) {}
        throw error.create();
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildFade() {
        return Commands.literal("fade").then(Commands.argument("args", StringArgumentType.greedyString()).executes(SVCommands::runFade));
    }

    private static int runFade(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String[] args = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
        if (args.length != 4) throw BAD_FADE_ARGS.create();
        return dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new FadePayload(parseColor(args[0]), parseNonNegativeFloat(args[1], BAD_FADE_ARGS), parseNonNegativeFloat(args[2], BAD_FADE_ARGS), parseNonNegativeFloat(args[3], BAD_FADE_ARGS)), "scriptedvision.command.fade");
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildPrompt() {
        return Commands.literal("prompt").then(Commands.argument("speed_in", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("speed_out", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("text", StringArgumentType.greedyString()).executes(ctx -> dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new PromptPayload(StringArgumentType.getString(ctx, "text"), FloatArgumentType.getFloat(ctx, "speed_in"), FloatArgumentType.getFloat(ctx, "duration"), FloatArgumentType.getFloat(ctx, "speed_out")), "scriptedvision.command.prompt"))))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildFlash() {
        return Commands.literal("flash").then(Commands.argument("args", StringArgumentType.greedyString()).executes(SVCommands::runFlash));
    }

    private static int runFlash(CommandContext<CommandSourceStack> ctx) throws CommandSyntaxException {
        String[] args = StringArgumentType.getString(ctx, "args").trim().split("\\s+");
        if (args.length != 3) throw BAD_FLASH_ARGS.create();
        return dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new FlashPayload(parseColor(args[0]), parseNonNegativeFloat(args[1], BAD_FLASH_ARGS), parseNonNegativeFloat(args[2], BAD_FLASH_ARGS)), "scriptedvision.command.flash");
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildCamera() {
        return Commands.literal("camera").then(Commands.argument("x", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("y", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("z", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("yaw", FloatArgumentType.floatArg()).then(Commands.argument("pitch", FloatArgumentType.floatArg()).then(Commands.argument("zoom", FloatArgumentType.floatArg(0.0f, 100.0f)).then(Commands.argument("zoom_time", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f)).executes(ctx -> runCamera(ctx, true)).then(Commands.argument("cinema_bars", BoolArgumentType.bool()).executes(ctx -> runCamera(ctx, BoolArgumentType.getBool(ctx, "cinema_bars"))))))))))));
    }

    private static int runCamera(CommandContext<CommandSourceStack> ctx, boolean cinemaBars) throws CommandSyntaxException {
        return dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new CameraPayload(com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "x"), com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "y"), com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "z"), FloatArgumentType.getFloat(ctx, "yaw"), FloatArgumentType.getFloat(ctx, "pitch"), FloatArgumentType.getFloat(ctx, "zoom"), FloatArgumentType.getFloat(ctx, "zoom_time"), FloatArgumentType.getFloat(ctx, "duration"), cinemaBars), "scriptedvision.command.camera");
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildTrack() {
        return Commands.literal("target_camera")
            .then(Commands.argument("x", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
            .then(Commands.argument("y", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
            .then(Commands.argument("z", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg())
            .then(Commands.argument("target_mob", EntityArgument.entities())
            .then(Commands.argument("zoom", FloatArgumentType.floatArg(0.0f, 100.0f))
            .then(Commands.argument("zoom_time", FloatArgumentType.floatArg(0.0f))
            .then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f))
            .then(Commands.argument("cinema_bars", BoolArgumentType.bool())
                .then(Commands.literal("direct").executes(ctx -> runTrack(ctx, false)))
                .then(Commands.literal("follow").executes(ctx -> runTrack(ctx, true)))
            ))))))));
    }

    private static int runTrack(CommandContext<CommandSourceStack> ctx, boolean followMode) throws CommandSyntaxException {
        EntitySelector selector = ctx.getArgument("target_mob", EntitySelector.class);
        if (selector.getMaxResults() != 1) throw EntityArgument.ERROR_NOT_SINGLE_ENTITY.create();
        return dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new TrackPayload(com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "x"), com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "y"), com.mojang.brigadier.arguments.DoubleArgumentType.getDouble(ctx, "z"), EntityArgument.getEntity(ctx, "target_mob").getUUID(), FloatArgumentType.getFloat(ctx, "zoom"), FloatArgumentType.getFloat(ctx, "zoom_time"), FloatArgumentType.getFloat(ctx, "duration"), BoolArgumentType.getBool(ctx, "cinema_bars"), followMode), "scriptedvision.command.track");
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildShake() {
        return Commands.literal("shake").then(Commands.argument("amplitude", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("roll_amplitude", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("frequency", FloatArgumentType.floatArg(0.0f)).executes(ctx -> dispatchToTargets(ctx.getSource(), resolveTargets(ctx), new ShakePayload(FloatArgumentType.getFloat(ctx, "amplitude"), FloatArgumentType.getFloat(ctx, "roll_amplitude"), FloatArgumentType.getFloat(ctx, "duration"), FloatArgumentType.getFloat(ctx, "frequency")), "scriptedvision.command.shake"))))));
    }

    private static com.mojang.brigadier.builder.LiteralArgumentBuilder<CommandSourceStack> buildEarthquake() {
        return Commands.literal("earthquake").then(Commands.argument("intensity", IntegerArgumentType.integer(1, 10)).then(Commands.argument("duration", FloatArgumentType.floatArg(0.1f)).executes(ctx -> runEarthquake(ctx, false)).then(Commands.argument("play_sound", BoolArgumentType.bool()).executes(ctx -> runEarthquake(ctx, BoolArgumentType.getBool(ctx, "play_sound"))))));
    }

    private static int runEarthquake(CommandContext<CommandSourceStack> ctx, boolean playSound) throws CommandSyntaxException {
        int intensity = IntegerArgumentType.getInteger(ctx, "intensity");
        float duration = FloatArgumentType.getFloat(ctx, "duration");
        float amplitude = intensity * EARTHQUAKE_YAW_PER_INTENSITY;
        float rollAmplitude = intensity * EARTHQUAKE_ROLL_PER_INTENSITY;
        float frequency = EARTHQUAKE_BASE_FREQUENCY + intensity;
        Collection<ServerPlayer> targets = resolveTargets(ctx);
        ShakePayload payload = new ShakePayload(amplitude, rollAmplitude, duration, frequency);
        if (playSound) for (ServerPlayer p : targets) p.level().playSound(null, p.blockPosition(), SoundEvents.RAVAGER_ROAR, SoundSource.AMBIENT, 1.0f, 0.6f);
        return dispatchToTargets(ctx.getSource(), targets, payload, "scriptedvision.command.earthquake");
    }

    private static int dispatchToTargets(CommandSourceStack src, Collection<ServerPlayer> targets, net.minecraft.network.protocol.common.custom.CustomPacketPayload payload, String feedbackKey) {
        int count = 0;
        for (ServerPlayer player : targets) { net.neoforged.neoforge.network.PacketDistributor.sendToPlayer(player, payload); count++; }
        int finalCount = count;
        src.sendSuccess(() -> Component.translatable(feedbackKey, finalCount), true);
        return finalCount;
    }
}
