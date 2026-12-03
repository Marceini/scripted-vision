#!/bin/bash
set -euo pipefail
ROOT="$(pwd)"
SRC="$ROOT/src/main/java/net/dem0/scriptedvision"

# ============================================================
# 1. ClientEffectManager.java — activeShake
# ============================================================
cat > "$SRC/client/ClientEffectManager.java" <<'JAVAEOF'
package net.dem0.scriptedvision.client;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.UUID;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.FadeEffect;
import net.dem0.scriptedvision.client.effect.FlashEffect;
import net.dem0.scriptedvision.client.effect.PromptEffect;
import net.dem0.scriptedvision.client.effect.SVEffect;
import net.dem0.scriptedvision.client.effect.ShakeEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

/**
 * Single client-side repository for the currently active Scripted Vision effects.
 */
public final class ClientEffectManager {
    private static final ClientEffectManager INSTANCE = new ClientEffectManager();

    private FadeEffect activeFade;
    private PromptEffect activePrompt;
    private CameraEffect activeCamera;
    private TrackEffect activeTrack;
    private ShakeEffect activeShake;
    private final List<FlashEffect> flashes = new ArrayList<>();

    private ClientEffectManager() { }

    public static ClientEffectManager get() {
        return INSTANCE;
    }

    public void startFade(int rgb, float inSpeed, float duration, float outSpeed) {
        activeFade = new FadeEffect(rgb, inSpeed, duration, outSpeed);
    }

    public void startPrompt(String text, float speedIn, float duration, float speedOut) {
        activePrompt = new PromptEffect(text, speedIn, duration, speedOut);
    }

    public void startFlash(int rgb, float peakSpeed, float fadeOutSpeed) {
        flashes.add(new FlashEffect(rgb, peakSpeed, fadeOutSpeed));
    }

    public void startShake(float amplitude, float rollAmplitude, float duration, float frequency) {
        activeShake = new ShakeEffect(amplitude, rollAmplitude, duration, frequency);
    }

    public void startCamera(double x, double y, double z, float yaw, float pitch, float zoomLevel,
                            float zoomTime, float duration, boolean cinemaBars) {
        float baseFov = Minecraft.getInstance().options.fov().get();
        activeTrack = null;
        activeCamera = new CameraEffect(x, y, z, yaw, pitch, zoomLevel, zoomTime, duration, cinemaBars, baseFov);
    }

    public void startTrack(double x, double y, double z, UUID targetUuid, float zoomLevel, float zoomTime,
                           float duration, boolean cinemaBars, boolean followMode) {
        float baseFov = Minecraft.getInstance().options.fov().get();
        activeCamera = null;
        activeTrack = new TrackEffect(x, y, z, targetUuid, zoomLevel, zoomTime, duration, cinemaBars, followMode, baseFov);
    }

    public void update(float dt) {
        if (activeFade != null) { activeFade.update(dt); if (activeFade.isDone()) activeFade = null; }
        if (activePrompt != null) { activePrompt.update(dt); if (activePrompt.isDone()) activePrompt = null; }
        if (activeCamera != null) { activeCamera.update(dt); if (activeCamera.isDone()) activeCamera = null; }
        if (activeTrack != null) { activeTrack.update(dt); if (activeTrack.isDone()) activeTrack = null; }
        if (activeShake != null) { activeShake.update(dt); if (activeShake.isDone()) activeShake = null; }
        Iterator<FlashEffect> it = flashes.iterator();
        while (it.hasNext()) { FlashEffect flash = it.next(); flash.update(dt); if (flash.isDone()) it.remove(); }
    }

    public void render(GuiGraphics gg, int width, int height) {
        for (FlashEffect flash : flashes) flash.render(gg, width, height);
        if (activeFade != null) activeFade.render(gg, width, height);
        if (activePrompt != null) activePrompt.render(gg, width, height);
        float barAlpha = activeCamera != null ? activeCamera.getBarAlpha()
                : activeTrack != null ? activeTrack.getBarAlpha() : 0.0f;
        if (barAlpha > 0.001f) renderCinemaBars(gg, width, height, barAlpha);
    }

    private static void renderCinemaBars(GuiGraphics gg, int width, int height, float alpha) {
        com.mojang.blaze3d.systems.RenderSystem.enableBlend();
        com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
        int barHeight = Math.max(20, height / 8);
        int color = net.dem0.scriptedvision.util.SVColors.argb(0x000000, alpha);
        gg.fill(0, 0, width, barHeight, color);
        gg.fill(0, height - barHeight, width, height, color);
        com.mojang.blaze3d.systems.RenderSystem.disableBlend();
    }

    public boolean hasAnything() {
        return activeFade != null || activePrompt != null || activeCamera != null
                || activeTrack != null || activeShake != null || !flashes.isEmpty();
    }

    public CameraEffect getActiveCamera() { return activeCamera; }
    public TrackEffect getActiveTrack() { return activeTrack; }
    public ShakeEffect getActiveShake() { return activeShake; }
    public float getShakeYaw() { return activeShake != null ? activeShake.getOffsetYaw() : 0.0f; }
    public float getShakePitch() { return activeShake != null ? activeShake.getOffsetPitch() : 0.0f; }
    public float getShakeRoll() { return activeShake != null ? activeShake.getOffsetRoll() : 0.0f; }
}
JAVAEOF

# ============================================================
# 2. CameraMixin.java
# ============================================================
cat > "$SRC/mixin/CameraMixin.java" <<'JAVAEOF'
package net.dem0.scriptedvision.mixin;

import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import org.joml.Quaternionf;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.client.effect.CameraEffect;
import net.dem0.scriptedvision.client.effect.TrackEffect;

@Mixin(Camera.class)
public abstract class CameraMixin {

    @Shadow protected abstract void setRotation(float yRot, float xRot);
    @Shadow protected abstract void setPosition(double x, double y, double z);
    @Shadow private Quaternionf rotation;

    @Inject(method = "setup", at = @At("RETURN"))
    private void scriptedvision$overrideCamera(BlockGetter level, Entity entity, boolean detached,
                                               boolean thirdPersonReverse, float partialTick, CallbackInfo ci) {
        ClientEffectManager manager = ClientEffectManager.get();
        CameraEffect cam = manager.getActiveCamera();
        TrackEffect track = manager.getActiveTrack();

        float shakeYaw = manager.getShakeYaw();
        float shakePitch = manager.getShakePitch();
        float shakeRoll = manager.getShakeRoll();

        if (cam != null && !cam.isDone()) {
            setPosition(cam.getCamX(), cam.getCamY(), cam.getCamZ());
            setRotation(cam.getCamYaw() + shakeYaw, cam.getCamPitch() + shakePitch);
            applyRoll(shakeRoll);
            return;
        }
        if (track != null && !track.isDone()) {
            float dt = net.minecraft.client.Minecraft.getInstance().getTimer().getRealtimeDeltaTicks() / 20.0f;
            track.updateRotation(partialTick, dt);
            setPosition(track.getCamX(), track.getCamY(), track.getCamZ());
            setRotation(track.getCamYaw() + shakeYaw, track.getCamPitch() + shakePitch);
            applyRoll(shakeRoll);
        }
    }

    private void applyRoll(float rollDegrees) {
        if (rollDegrees == 0.0f) return;
        this.rotation.mul(new Quaternionf().rotateZ((float) Math.toRadians(rollDegrees)));
    }
}
JAVAEOF

# ============================================================
# 3. ClientPayloadHandler.java
# ============================================================
cat > "$SRC/network/ClientPayloadHandler.java" <<'JAVAEOF'
package net.dem0.scriptedvision.network;

import net.neoforged.api.distmarker.Dist;
import net.neoforged.api.distmarker.OnlyIn;
import net.neoforged.neoforge.network.handling.IPayloadContext;

import net.dem0.scriptedvision.client.ClientEffectManager;
import net.dem0.scriptedvision.network.payload.*;

@OnlyIn(Dist.CLIENT)
public final class ClientPayloadHandler {
    private ClientPayloadHandler() {}

    public static void handleFade(FadePayload p, IPayloadContext c) {
        ClientEffectManager.get().startFade(p.rgb(), p.inSpeed(), p.duration(), p.outSpeed());
    }
    public static void handlePrompt(PromptPayload p, IPayloadContext c) {
        ClientEffectManager.get().startPrompt(p.text(), p.speedIn(), p.duration(), p.speedOut());
    }
    public static void handleFlash(FlashPayload p, IPayloadContext c) {
        ClientEffectManager.get().startFlash(p.rgb(), p.peakSpeed(), p.fadeOutSpeed());
    }
    public static void handleCamera(CameraPayload p, IPayloadContext c) {
        ClientEffectManager.get().startCamera(p.x(), p.y(), p.z(), p.yaw(), p.pitch(), p.fov(),
                p.zoomTime(), p.duration(), p.cinemaBars());
    }
    public static void handleTrack(TrackPayload p, IPayloadContext c) {
        ClientEffectManager.get().startTrack(p.x(), p.y(), p.z(), p.targetUuid(),
                p.zoom(), p.zoomTime(), p.duration(), p.cinemaBars(), p.followMode());
    }
    public static void handleShake(ShakePayload p, IPayloadContext c) {
        ClientEffectManager.get().startShake(p.amplitude(), p.rollAmplitude(), p.duration(), p.frequency());
    }
}
JAVAEOF

# ============================================================
# 4. SVPackets.java
# ============================================================
cat > "$SRC/network/SVPackets.java" <<'JAVAEOF'
package net.dem0.scriptedvision.network;

import net.neoforged.fml.loading.FMLEnvironment;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.handling.IPayloadContext;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import net.dem0.scriptedvision.network.payload.*;

public final class SVPackets {
    private SVPackets() {}

    public static void register(RegisterPayloadHandlersEvent event) {
        if (!FMLEnvironment.dist.isDedicatedServer()) return;
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, SVPackets::noop);
        registrar.playToClient(ShakePayload.TYPE, ShakePayload.STREAM_CODEC, SVPackets::noop);
    }

    public static void registerClientHandlers(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = new PayloadRegistrar("1");
        registrar.playToClient(FadePayload.TYPE, FadePayload.STREAM_CODEC, ClientPayloadHandler::handleFade);
        registrar.playToClient(PromptPayload.TYPE, PromptPayload.STREAM_CODEC, ClientPayloadHandler::handlePrompt);
        registrar.playToClient(FlashPayload.TYPE, FlashPayload.STREAM_CODEC, ClientPayloadHandler::handleFlash);
        registrar.playToClient(CameraPayload.TYPE, CameraPayload.STREAM_CODEC, ClientPayloadHandler::handleCamera);
        registrar.playToClient(TrackPayload.TYPE, TrackPayload.STREAM_CODEC, ClientPayloadHandler::handleTrack);
        registrar.playToClient(ShakePayload.TYPE, ShakePayload.STREAM_CODEC, ClientPayloadHandler::handleShake);
    }

    private static <T extends net.minecraft.network.protocol.common.custom.CustomPacketPayload> void noop(T p, IPayloadContext c) {}
}
JAVAEOF

# ============================================================
# 5. SVCommands.java (Добавляем только shake и earthquake, остальное как у DeM0)
# ============================================================
cat > "$SRC/command/SVCommands.java" <<'JAVAEOF'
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
        return Commands.literal("target_camera").then(Commands.argument("x", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("y", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("z", com.mojang.brigadier.arguments.DoubleArgumentType.doubleArg()).then(Commands.argument("target_mob", EntityArgument.entities()).then(Commands.argument("zoom", FloatArgumentType.floatArg(0.0f, 100.0f)).then(Commands.argument("zoom_time", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("duration", FloatArgumentType.floatArg(0.0f)).then(Commands.argument("cinema_bars", BoolArgumentType.bool()).then(Commands.literal("direct").executes(ctx -> runTrack(ctx, false))).then(Commands.literal("follow").executes(ctx -> runTrack(ctx, true))))))))));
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
JAVAEOF

# ============================================================
# 6. lang (добавляем shake/earthquake)
# ============================================================
cat > "$ROOT/src/main/resources/assets/scriptedvision/lang/en_us.json" <<'JSONEOF'
{
  "scriptedvision.command.fade": "Running fade for %s player(s)",
  "scriptedvision.command.prompt": "Showing prompt to %s player(s)",
  "scriptedvision.command.flash": "Flashing screen for %s player(s)",
  "scriptedvision.command.camera": "Starting cinematic camera for %s player(s)",
  "scriptedvision.command.track": "Starting target camera for %s player(s)",
  "scriptedvision.command.shake": "Shaking camera for %s player(s)",
  "scriptedvision.command.earthquake": "Earthquake for %s player(s)"
}
JSONEOF

cat > "$ROOT/src/main/resources/assets/scriptedvision/lang/ru_ru.json" <<'JSONEOF'
{
  "scriptedvision.command.fade": "Затемнение запущено для %s игрок(ов)",
  "scriptedvision.command.prompt": "Подсказка показана для %s игрок(ов)",
  "scriptedvision.command.flash": "Вспышка запущена для %s игрок(ов)",
  "scriptedvision.command.camera": "Кинематографическая камера запущена для %s игрок(ов)",
  "scriptedvision.command.track": "Камера слежения запущена для %s игрок(ов)",
  "scriptedvision.command.shake": "Тряска камеры для %s игрок(ов)",
  "scriptedvision.command.earthquake": "Землетрясение для %s игрок(ов)"
}
JSONEOF

echo "Скрипт завершен."
