package com.htdg9000.ironmod.client;

import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.resources.sounds.AbstractTickableSoundInstance;
import net.minecraft.client.resources.sounds.SoundInstance;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import net.neoforged.neoforge.client.event.RenderNameTagEvent;
import net.neoforged.neoforge.client.event.RenderPlayerEvent;
import net.neoforged.neoforge.client.event.ViewportEvent;
import net.neoforged.neoforge.common.util.TriState;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import org.joml.Matrix4f;
import org.joml.Quaternionf;
import org.joml.Vector3f;

import javax.annotation.Nullable;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/**
 * El vuelo del traje: inercia y turbo para quien vuela, y postura, chorros, sonido y camara
 * para todos los que lo ven.
 */
final class SuitFlight {
    /** Bloques por tick sin propulsores. */
    private static final double CRUISE = 0.55;
    private static final double CLIMB = 0.45;
    private static final double BOOST = 1.25;
    private static final float VANILLA_FLYING_SPEED = 0.05F;

    /** Lo que se ve de cada jugador en vuelo. */
    private static final class State {
        boolean flying;
        /** Inclinacion del cuerpo: direccion horizontal por angulo en radianes. */
        float tiltX, tiltZ, tiltXO, tiltZO;
        /** Fuerza de los chorros, de 0 a 1. */
        float power, powerO;
        /** Velocidad de caida reciente, para el golpe al aterrizar. */
        double falling;
    }

    private static final Map<Integer, State> STATES = new HashMap<>();
    private static final Set<Integer> TILTED = new HashSet<>();

    // Solo del jugador local
    private static boolean controlling;
    private static boolean boosting;
    private static int kickCooldown;
    private static float roll, rollO, shake, shakeO, zoom;
    private static float lastYaw;

    static void clear() {
        STATES.clear();
        TILTED.clear();
        controlling = false;
        boosting = false;
        roll = rollO = shake = shakeO = zoom = 0;
    }

    @Nullable
    private static SuitData suit(Player player) {
        GearSyncPayload state = ClientGearState.get(player.getId());
        return state == null ? null : state.suit().orElse(null);
    }

    private static Vec3 moved(Player player) {
        return new Vec3(player.getX() - player.xo, player.getY() - player.yo, player.getZ() - player.zo);
    }

    // ------------------------------------------------------------------ mando

    /**
     * Sustituye el vuelo creativo por uno con inercia. Con la velocidad de vuelo de vainilla a cero,
     * el jugador se mueve exactamente lo que se le deje como impulso para el tick siguiente.
     */
    static void control(PlayerTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(event.getEntity() instanceof LocalPlayer player) || player != mc.player) {
            return;
        }
        // Con la camara en el dron, el traje se queda clavado donde esta
        if (DroneClient.piloting() && player.getAbilities().flying) {
            player.setDeltaMovement(Vec3.ZERO);
            return;
        }
        SuitData data = suit(player);
        boolean active = data != null && player.getAbilities().flying && !player.isSpectator()
                && !player.isPassenger() && !player.isInWater() && !player.isInLava();
        if (!active) {
            if (controlling) {
                player.getAbilities().setFlyingSpeed(VANILLA_FLYING_SPEED);
                controlling = false;
                boosting = false;
            }
            return;
        }

        // El turbo corre mas a toda potencia; el de largas distancias va algo mas lento y gasta menos
        boolean far = data.has(SuitModule.MEGA_THRUSTER);
        boolean turbo = data.has(SuitModule.THRUSTER);
        double factor = far ? 0.75 : turbo ? 1.15 : 1;
        double sprint = far ? 0.75 : turbo ? 1.6 : 1;
        // Lo que se ha movido de verdad: asi las paredes frenan y los golpes empujan
        Vec3 velocity = moved(player);
        if (velocity.length() > BOOST * sprint + 0.6) {
            velocity = velocity.normalize().scale(BOOST * sprint + 0.6);
        }
        double vertical = (player.input.jumping ? 1 : 0) - (player.input.shiftKeyDown ? 1 : 0);
        boolean boost = player.isSprinting();
        Vec3 target;
        double grip;
        if (boost) {
            target = player.getLookAngle().scale(BOOST * sprint).add(0, vertical * CLIMB * 0.5, 0);
            grip = 0.07; // la potencia se va acumulando
        } else {
            float yaw = player.getYRot() * Mth.DEG_TO_RAD;
            Vec3 forward = new Vec3(-Mth.sin(yaw), 0, Mth.cos(yaw));
            Vec3 left = new Vec3(Mth.cos(yaw), 0, Mth.sin(yaw));
            Vec3 flat = forward.scale(player.input.forwardImpulse).add(left.scale(player.input.leftImpulse));
            if (flat.lengthSqr() > 1) {
                flat = flat.normalize();
            }
            target = flat.scale(CRUISE * factor).add(0, vertical * CLIMB * factor, 0);
            grip = target.lengthSqr() > 0.001 ? 0.12 : 0.09;
        }
        velocity = velocity.lerp(target, grip);

        if (!controlling) {
            velocity = velocity.add(0, 0.3, 0); // empujon del despegue
        }
        if (boost && !boosting && kickCooldown == 0) {
            velocity = velocity.add(player.getLookAngle().scale(0.45));
            kickCooldown = 40;
            shake = 1;
            shockwave(player, player.getLookAngle());
        }
        controlling = true;
        boosting = boost;
        player.getAbilities().setFlyingSpeed(0);
        player.setDeltaMovement(velocity);
    }

    // ------------------------------------------------------------------ efectos

    static void tick() {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || mc.player == null) {
            clear();
            return;
        }
        if (mc.isPaused()) {
            return;
        }
        STATES.keySet().removeIf(id -> mc.level.getEntity(id) == null);
        for (Player player : mc.level.players()) {
            tickPlayer(mc, player);
        }
        tickCamera(mc.player);
    }

    private static void tickPlayer(Minecraft mc, Player player) {
        GearSyncPayload gear = ClientGearState.get(player.getId());
        boolean suited = gear != null && gear.suit().isPresent();
        State state = STATES.get(player.getId());
        if (!suited && state == null) {
            return;
        }
        if (state == null) {
            state = new State();
            STATES.put(player.getId(), state);
        }
        // De los demas no se conocen las habilidades: lo cuenta el servidor
        boolean flying = suited && !player.isSpectator() && !player.isPassenger()
                && (player == mc.player ? player.getAbilities().flying : gear.flying() && !player.onGround());
        Vec3 motion = moved(player);
        double speed = motion.length();
        double flat = motion.horizontalDistance();

        float angle = 0;
        if (flying && flat > 0.02) {
            // A poca velocidad se ladea un poco; con el turbo va de cabeza hacia donde vuela
            float fast = (float) Mth.clamp((speed - 0.65) / 0.45, 0, 1);
            float cruise = (float) Math.min(1, flat / CRUISE) * 25 * Mth.DEG_TO_RAD;
            float full = (float) Math.min(150 * Mth.DEG_TO_RAD, Math.atan2(flat, motion.y));
            angle = Mth.lerp(fast, cruise, full);
        }
        state.tiltXO = state.tiltX;
        state.tiltZO = state.tiltZ;
        float wantedX = angle == 0 ? 0 : (float) (motion.x / flat) * angle;
        float wantedZ = angle == 0 ? 0 : (float) (motion.z / flat) * angle;
        state.tiltX += (wantedX - state.tiltX) * 0.22F;
        state.tiltZ += (wantedZ - state.tiltZ) * 0.22F;
        state.powerO = state.power;
        state.power += ((flying ? (float) Mth.clamp(speed / BOOST, 0, 1) : 0) - state.power) * 0.2F;

        boolean silent = gear != null && gear.stealth();
        if (flying && !state.flying) {
            burst(player, 14, 0.12);
            play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 0.6F);
            mc.getSoundManager().play(new Loop(player, SoundEvents.BEACON_AMBIENT, false));
            mc.getSoundManager().play(new Loop(player, SoundEvents.ELYTRA_FLYING, true));
        } else if (!flying && state.flying && player.onGround() && state.falling > 0.3) {
            burst(player, (int) (state.falling * 40), 0.3);
            play(player, SoundEvents.ANVIL_LAND, 0.5F, 0.5F);
            if (player == mc.player) {
                shake = (float) Math.min(1.5, state.falling * 1.5);
            }
        }
        state.falling = Math.max(-motion.y, state.falling * 0.7);
        state.flying = flying;

        if (flying) {
            // Sin esto las piernas "caminan" en el aire
            player.walkAnimation.setSpeed(0);
            if (!silent) {
                exhaust(mc, player, state, motion);
            }
        }
    }

    private static Quaternionf tilt(float x, float z) {
        float angle = Mth.sqrt(x * x + z * z);
        return angle < 0.001F ? new Quaternionf() : new Quaternionf().rotationAxis(angle, z / angle, 0, -x / angle);
    }

    /** Punto del cuerpo, ya inclinado, relativo a los pies del jugador sin inclinar. */
    private static Vec3 body(Player player, Quaternionf tilt, float side, float height) {
        float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
        Vector3f offset = new Vector3f(Mth.cos(yaw) * side, height - 0.9F, Mth.sin(yaw) * side);
        tilt.transform(offset);
        return new Vec3(offset.x, offset.y + 0.9, offset.z);
    }

    private static void exhaust(Minecraft mc, Player player, State state, Vec3 motion) {
        var random = player.getRandom();
        Quaternionf tilt = tilt(state.tiltX, state.tiltZ);
        Vector3f down = tilt.transform(new Vector3f(0, -1, 0));
        // La llama se dibuja aparte; las particulas son solo el humo que deja atras
        if (state.power > 0.35F || random.nextInt(5) == 0) {
            for (int side = -1; side <= 1; side += 2) {
                Vec3 tail = player.position().add(body(player, tilt, side * 0.13F, 0.05F))
                        .add(down.x * 0.9, down.y * 0.9, down.z * 0.9);
                player.level().addParticle(ParticleTypes.SMOKE, tail.x, tail.y, tail.z,
                        down.x * 0.06 + motion.x * 0.2, down.y * 0.06 + motion.y * 0.2,
                        down.z * 0.06 + motion.z * 0.2);
            }
        }
        // En primera persona, destellos por delante que pasan de largo: sensacion de velocidad
        if (player == mc.player && state.power > 0.6F && mc.options.getCameraType() == CameraType.FIRST_PERSON) {
            Vec3 ahead = player.getEyePosition().add(motion.normalize().scale(14));
            for (int i = 0; i < 2; i++) {
                player.level().addParticle(ParticleTypes.END_ROD,
                        ahead.x + random.nextGaussian() * 3, ahead.y + random.nextGaussian() * 3,
                        ahead.z + random.nextGaussian() * 3, 0, 0, 0);
            }
        }
    }

    /** Polvareda en anillo a los pies. */
    private static void burst(Player player, int count, double speed) {
        for (int i = 0; i < count; i++) {
            double angle = Math.PI * 2 * i / count;
            player.level().addParticle(ParticleTypes.CLOUD, player.getX(), player.getY() + 0.1, player.getZ(),
                    Math.cos(angle) * speed, 0.01, Math.sin(angle) * speed);
        }
    }

    /** El anillo de aire al encender el turbo. */
    private static void shockwave(Player player, Vec3 forward) {
        Vec3 side = forward.cross(new Vec3(0, 1, 0));
        side = side.lengthSqr() < 0.001 ? new Vec3(1, 0, 0) : side.normalize();
        Vec3 up = side.cross(forward).normalize();
        Vec3 center = player.position().add(0, 0.9, 0);
        for (int i = 0; i < 28; i++) {
            double angle = Math.PI * 2 * i / 28;
            Vec3 out = side.scale(Math.cos(angle)).add(up.scale(Math.sin(angle)));
            player.level().addParticle(ParticleTypes.CLOUD, center.x + out.x, center.y + out.y, center.z + out.z,
                    out.x * 0.25, out.y * 0.25, out.z * 0.25);
        }
        play(player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.5F);
        play(player, SoundEvents.FIREWORK_ROCKET_LAUNCH, 1.0F, 0.5F);
    }

    private static void play(Player player, SoundEvent sound, float volume, float pitch) {
        player.level().playLocalSound(player.getX(), player.getY(), player.getZ(), sound, SoundSource.PLAYERS,
                volume, pitch, false);
    }

    // ------------------------------------------------------------------ camara

    private static void tickCamera(LocalPlayer player) {
        float turn = Mth.wrapDegrees(player.getYRot() - lastYaw);
        lastYaw = player.getYRot();
        float wanted = controlling ? Mth.clamp(-player.input.leftImpulse * 3.5F + turn * 0.35F, -9, 9) : 0;
        rollO = roll;
        roll += (wanted - roll) * 0.18F;
        shakeO = shake;
        shake = shake < 0.02F ? 0 : shake * 0.85F;
        float speed = (float) moved(player).length();
        zoom += ((controlling ? Mth.clamp((speed - 0.4F) / 0.9F, 0, 1) : 0) - zoom) * 0.25F;
        if (kickCooldown > 0) {
            kickCooldown--;
        }
    }

    static boolean flying(int entityId) {
        State state = STATES.get(entityId);
        return state != null && state.flying;
    }

    /** Inclinacion del cuerpo de un jugador en vuelo; identidad si va derecho. */
    static Quaternionf tiltOf(int entityId, float partial) {
        State state = STATES.get(entityId);
        return state == null ? new Quaternionf()
                : tilt(Mth.lerp(partial, state.tiltXO, state.tiltX), Mth.lerp(partial, state.tiltZO, state.tiltZ));
    }

    /** Cuanto va echado el cuerpo hacia la direccion horizontal dada, en radianes. */
    static float forwardLean(int entityId, float partial, float x, float z) {
        State state = STATES.get(entityId);
        return state == null ? 0 : Mth.lerp(partial, state.tiltXO, state.tiltX) * x
                + Mth.lerp(partial, state.tiltZO, state.tiltZ) * z;
    }

    /** Sacude la camara, por ejemplo con una explosion cercana. */
    static void quake(float strength) {
        shake = Math.max(shake, strength);
    }

    /** Cuanto abrir el campo de vision; respeta el ajuste de efectos de vision. */
    static float fov() {
        return 1 + 0.25F * zoom * Minecraft.getInstance().options.fovEffectScale().get().floatValue();
    }

    static void camera(ViewportEvent.ComputeCameraAngles event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) {
            return;
        }
        float partial = (float) event.getPartialTick();
        float strength = mc.options.screenEffectScale().get().floatValue();
        float time = mc.player.tickCount + partial;
        float quake = Mth.lerp(partial, shakeO, shake) * strength;
        event.setRoll(event.getRoll() + Mth.lerp(partial, rollO, roll) * strength + Mth.sin(time * 2.9F) * quake);
        event.setPitch(event.getPitch() + Mth.sin(time * 3.7F) * quake * 0.8F);
    }

    // ------------------------------------------------------------------ postura y chorros

    static void tiltPlayer(RenderPlayerEvent.Pre event) {
        Player player = event.getEntity();
        State state = STATES.get(player.getId());
        // El muneco del inventario se queda derecho
        if (state == null || Minecraft.getInstance().screen instanceof AbstractContainerScreen<?>) {
            return;
        }
        float partial = event.getPartialTick();
        float x = Mth.lerp(partial, state.tiltXO, state.tiltX);
        float z = Mth.lerp(partial, state.tiltZO, state.tiltZ);
        if (x * x + z * z < 0.0001F) {
            return;
        }
        PoseStack pose = event.getPoseStack();
        pose.pushPose();
        pose.translate(0, 0.9, 0);
        pose.mulPose(tilt(x, z));
        pose.translate(0, -0.9, 0);
        TILTED.add(player.getId());
    }

    static void untiltPlayer(RenderPlayerEvent.Post event) {
        if (TILTED.remove(event.getEntity().getId())) {
            event.getPoseStack().popPose();
        }
    }

    /** Tumbado, el nombre saldria torcido. */
    static void nameTag(RenderNameTagEvent event) {
        State state = STATES.get(event.getEntity().getId());
        if (state != null && state.tiltX * state.tiltX + state.tiltZ * state.tiltZ > 0.3F) {
            event.setCanRender(TriState.FALSE);
        }
    }

    /** Llamas de propulsor: grandes en las botas y, flotando, pequenas en las palmas. */
    static void render(RenderLevelStageEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES || mc.level == null
                || STATES.isEmpty()) {
            return;
        }
        float partial = event.getPartialTick().getGameTimeDeltaPartialTick(false);
        float clock = mc.level.getGameTime() + partial;
        Vec3 camera = event.getCamera().getPosition();
        Matrix4f pose = event.getPoseStack().last().pose();
        MultiBufferSource.BufferSource buffers = mc.renderBuffers().bufferSource();
        VertexConsumer buffer = buffers.getBuffer(RenderType.debugQuads());
        STATES.forEach((id, state) -> {
            GearSyncPayload gear = ClientGearState.get(id);
            if (!state.flying || gear == null || gear.stealth() || gear.suit().isEmpty()
                    || !(mc.level.getEntity(id) instanceof Player player)) {
                return;
            }
            Quaternionf tilt = tilt(Mth.lerp(partial, state.tiltXO, state.tiltX),
                    Mth.lerp(partial, state.tiltZO, state.tiltZ));
            float power = Mth.lerp(partial, state.powerO, state.power);
            boolean blue = gear.suit().get().has(SuitModule.MEGA_THRUSTER);
            Vec3 down = new Vec3(tilt.transform(new Vector3f(0, -1, 0)));
            Vec3 feet = player.getPosition(partial).subtract(camera);
            // Toberas de las pantorrillas: el turbo solo a toda potencia, el otro siempre, corto
            boolean turbo = gear.suit().get().has(SuitModule.THRUSTER);
            float extra = turbo ? Mth.clamp((power - 0.45F) * 2, 0, 1) : blue ? 0.6F : 0;
            if (extra > 0.05F) {
                float yaw = player.yBodyRot * Mth.DEG_TO_RAD;
                for (int side = -1; side <= 1; side += 2) {
                    Vector3f at = new Vector3f(Mth.cos(yaw) * side * 0.12F + Mth.sin(yaw) * 0.21F, 0.07F - 0.9F,
                            Mth.sin(yaw) * side * 0.12F - Mth.cos(yaw) * 0.21F);
                    tilt.transform(at);
                    Thruster.flame(buffer, pose, feet.add(at.x, at.y + 0.9, at.z), down,
                            (turbo ? 1.2F : 0.5F) * extra, 0.08F * extra, turbo ? power : 0, blue,
                            clock + side * 3);
                }
            }
            for (int side = -1; side <= 1; side += 2) {
                Thruster.flame(buffer, pose, feet.add(body(player, tilt, side * 0.13F, 0.03F)), down,
                        0.5F + power * 1.1F, 0.12F + power * 0.04F, power, blue, clock + side * 7);
                float hover = 1 - Math.min(1, power * 2.5F);
                if (hover > 0.05F) {
                    Thruster.flame(buffer, pose, feet.add(body(player, tilt, side * 0.38F, 0.72F)), down,
                            0.28F * hover, 0.06F * hover, 0, blue, clock + side * 13);
                }
            }
        });
        buffers.endBatch(RenderType.debugQuads());
    }

    /** Zumbido de los propulsores y viento; siguen al jugador y se apagan solos. */
    private static final class Loop extends AbstractTickableSoundInstance {
        private final Player player;
        private final boolean wind;

        Loop(Player player, SoundEvent sound, boolean wind) {
            super(sound, SoundSource.PLAYERS, SoundInstance.createUnseededRandom());
            this.player = player;
            this.wind = wind;
            looping = true;
            delay = 0;
            volume = 0.01F;
            follow();
        }

        private void follow() {
            x = player.getX();
            y = player.getY();
            z = player.getZ();
        }

        @Override
        public boolean canStartSilent() {
            return true;
        }

        @Override
        public void tick() {
            State state = STATES.get(player.getId());
            if (player.isRemoved() || state == null) {
                stop();
                return;
            }
            follow();
            float wanted = !state.flying ? 0 : wind ? state.power * state.power : 0.25F + state.power * 0.75F;
            volume += (wanted - volume) * 0.15F;
            pitch = (wind ? 0.8F : 0.9F) + state.power * (wind ? 0.5F : 0.9F);
            if (!state.flying && volume < 0.02F) {
                stop();
            }
        }
    }

    private SuitFlight() {
    }
}
