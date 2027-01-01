package com.htdg9000.ironmod.suit;

import com.htdg9000.ironmod.network.BombPayload;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/**
 * La bomba del blaster pesado: una bola de energia que vuela en arco y revienta al tocar el suelo
 * o un ser vivo. Dana a los seres vivos cercanos, pero no rompe bloques.
 */
public final class ArcBomb {
    public static final int CHARGE = 20;
    public static final double SPEED = 1.4;
    public static final double GRAVITY = 0.02;
    public static final double RADIUS = 4;
    private static final float DAMAGE = 18F;
    private static final int LIFETIME = 100;

    private static final class Bomb {
        final int id;
        final ServerPlayer owner;
        final ServerLevel level;
        Vec3 position;
        Vec3 velocity;
        int age;

        Bomb(int id, ServerPlayer owner, Vec3 position, Vec3 velocity) {
            this.id = id;
            this.owner = owner;
            this.level = (ServerLevel) owner.level();
            this.position = position;
            this.velocity = velocity;
        }
    }

    private static final List<Bomb> BOMBS = new ArrayList<>();
    private static int nextId;

    public static void launch(ServerPlayer owner, double side) {
        Vec3 look = owner.getLookAngle();
        Vec3 right = look.cross(new Vec3(0, 1, 0)).normalize();
        Vec3 eye = owner.getEyePosition();
        Vec3 start = eye.add(look.scale(0.8)).add(right.scale(side)).add(0, -0.3, 0);
        // Sale de la palma pero va a donde se mira
        Vec3 velocity = eye.add(look.scale(16)).subtract(start).normalize().scale(SPEED);
        Bomb bomb = new Bomb(++nextId, owner, start, velocity);
        BOMBS.add(bomb);
        send(bomb, BombPayload.LAUNCH);
    }

    private static void send(Bomb bomb, int phase) {
        BombPayload payload = new BombPayload(bomb.owner.getId(), phase, bomb.id, bomb.position, bomb.velocity);
        PacketDistributor.sendToPlayersNear(bomb.level, null, bomb.position.x, bomb.position.y, bomb.position.z,
                96, payload);
    }

    public static void tick(LevelTickEvent.Post event) {
        for (Iterator<Bomb> bombs = BOMBS.iterator(); bombs.hasNext(); ) {
            Bomb bomb = bombs.next();
            if (bomb.level != event.getLevel()) {
                continue;
            }
            if (step(bomb)) {
                bombs.remove();
            }
        }
    }

    /** Avanza un tick; true si ha reventado. */
    private static boolean step(Bomb bomb) {
        Vec3 next = bomb.position.add(bomb.velocity);
        BlockHitResult block = bomb.level.clip(new ClipContext(bomb.position, next,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.ANY, bomb.owner));
        if (block.getType() != HitResult.Type.MISS) {
            next = block.getLocation();
        }
        EntityHitResult entity = ProjectileUtil.getEntityHitResult(bomb.level, bomb.owner, bomb.position, next,
                new AABB(bomb.position, next).inflate(1.0),
                target -> target instanceof LivingEntity && target.isAlive() && !target.isSpectator());
        if (entity != null) {
            next = entity.getEntity().getBoundingBox().getCenter();
        }
        bomb.position = next;
        bomb.velocity = bomb.velocity.add(0, -GRAVITY, 0);
        if (entity != null || block.getType() != HitResult.Type.MISS || ++bomb.age > LIFETIME) {
            explode(bomb);
            return true;
        }
        return false;
    }

    private static void explode(Bomb bomb) {
        Vec3 at = bomb.position;
        ServerLevel level = bomb.level;
        for (Entity target : level.getEntities(bomb.owner, new AABB(at, at).inflate(RADIUS),
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator())) {
            Vec3 away = target.getBoundingBox().getCenter().subtract(at);
            double distance = away.length();
            if (distance > RADIUS) {
                continue;
            }
            float strength = (float) (1 - 0.65 * distance / RADIUS);
            if (target.hurt(level.damageSources().playerAttack(bomb.owner), DAMAGE * strength)) {
                ((LivingEntity) target).knockback(1.6 * strength, -away.x, -away.z);
                target.push(0, 0.35 * strength, 0);
            }
        }
        level.sendParticles(ParticleTypes.EXPLOSION, at.x, at.y, at.z, 3, 0.8, 0.5, 0.8, 0);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.GENERIC_EXPLODE.value(), SoundSource.PLAYERS,
                1.5F, 1.3F);
        level.playSound(null, at.x, at.y, at.z, SoundEvents.WARDEN_SONIC_BOOM, SoundSource.PLAYERS, 0.8F, 1.4F);
        send(bomb, BombPayload.EXPLODE);
    }

    private ArcBomb() {
    }
}
