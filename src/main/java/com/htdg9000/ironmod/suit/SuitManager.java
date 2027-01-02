package com.htdg9000.ironmod.suit;

import com.htdg9000.ironmod.network.BeamPayload;
import com.htdg9000.ironmod.network.BombPayload;
import com.htdg9000.ironmod.network.ShotPayload;
import net.minecraft.world.entity.ai.attributes.Attributes;
import com.htdg9000.ironmod.network.SuitUpPayload;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.item.ArcBraceletItem;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitPieceItem;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.network.GearSyncPayload;
import com.htdg9000.ironmod.registry.ModContent;
import com.htdg9000.ironmod.registry.ModItems;
import net.minecraft.core.Holder;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.entity.projectile.ProjectileUtil;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.EnchantmentEffectComponents;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.network.PacketDistributor;

/** Toda la logica del traje. Solo se ejecuta en el servidor. */
public final class SuitManager {
    private static final EquipmentSlot[] ARMOR = {
            EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET
    };

    public static PlayerGear gear(net.minecraft.world.entity.player.Player player) {
        return player.getData(ModContent.GEAR.get());
    }

    /** Indice de pieza usado por los colores: casco 0, pecho 1, piernas 2, botas 3. */
    public static int pieceIndex(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> 0;
            case CHEST -> 1;
            case LEGS -> 2;
            default -> 3;
        };
    }

    private static Item pieceItem(EquipmentSlot slot) {
        return switch (slot) {
            case HEAD -> ModItems.SUIT_HELMET.get();
            case CHEST -> ModItems.SUIT_CHESTPLATE.get();
            case LEGS -> ModItems.SUIT_LEGGINGS.get();
            default -> ModItems.SUIT_BOOTS.get();
        };
    }

    public static ItemStack makePiece(EquipmentSlot slot, SuitData data) {
        ItemStack stack = new ItemStack(pieceItem(slot));
        stack.set(ModContent.SUIT_DATA.get(), data);
        return stack;
    }

    private static boolean isPiece(ItemStack stack) {
        return stack.getItem() instanceof SuitPieceItem;
    }

    private static boolean isCase(ItemStack stack) {
        return stack.is(ModItems.SUIT_CASE.get());
    }

    private static boolean isBracelet(ItemStack stack) {
        return stack.is(ModItems.ARC_BRACELET.get());
    }

    // ------------------------------------------------------------------ activar

    /** Tecla de activacion: repliega el traje o saca el guantelete. */
    public static void activate(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        PlayerGear gear = gear(player);
        if (gear.suit() != null) {
            retract(player);
        } else if (isBracelet(gear.artifact()) || isBracelet(player.getMainHandItem())) {
            gear.setGauntlet(!gear.gauntlet());
            sound(player, gear.gauntlet() ? SoundEvents.PISTON_EXTEND : SoundEvents.PISTON_CONTRACT, 0.6F, 1.6F);
        } else if (isCase(player.getMainHandItem()) || isCase(player.getOffhandItem()) || isCase(gear.artifact())) {
            message(player, "place_case");
        } else {
            message(player, "no_artifact");
        }
    }

    public static void storeInArtifactSlot(ServerPlayer player, InteractionHand hand) {
        PlayerGear gear = gear(player);
        ItemStack held = player.getItemInHand(hand);
        ItemStack previous = gear.artifact();
        gear.setArtifact(held);
        player.setItemInHand(hand, previous);
        sound(player, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.7F, 1.4F);
        message(player, "stored");
    }

    /** @param hand mano con el maletin, o {@code null} para usar el de la ranura de artefacto */
    public static boolean deploy(ServerPlayer player, InteractionHand hand) {
        PlayerGear gear = gear(player);
        ItemStack caseStack = hand == null ? gear.artifact() : player.getItemInHand(hand);
        return deploy(player, caseStack, hand, false);
    }

    /** Despliega un maletin colocado en el suelo; quien llama lo retira si devuelve true. */
    public static boolean deployPlaced(ServerPlayer player, ItemStack caseStack) {
        return deploy(player, caseStack, null, true);
    }

    private static boolean deploy(ServerPlayer player, ItemStack caseStack, InteractionHand hand, boolean placed) {
        PlayerGear gear = gear(player);
        if (player.isSpectator() || gear.suit() != null || !isCase(caseStack)) {
            return false;
        }
        SuitData data = SuitCaseItem.data(caseStack);
        if (data.integrity() < SuitData.MIN_DEPLOY_INTEGRITY) {
            message(player, "broken");
            sound(player, SoundEvents.ANVIL_LAND, 0.4F, 1.8F);
            return false;
        }

        int worn = 0;
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.isEmpty() || isPiece(stack)) {
                continue;
            }
            if (!player.isCreative()
                    && EnchantmentHelper.has(stack, EnchantmentEffectComponents.PREVENT_ARMOR_CHANGE)) {
                message(player, "cursed");
                return false;
            }
            worn++;
        }
        int free = 0;
        for (ItemStack stack : player.getInventory().items) {
            if (stack.isEmpty()) {
                free++;
            }
        }
        // El maletin deja libre su propio hueco si se usa desde la mano principal
        if (hand == InteractionHand.MAIN_HAND) {
            free++;
        }
        if (worn > free) {
            message(player, "inventory_full");
            return false;
        }

        gear.setCaseFromSlot(!placed && hand == null);
        if (placed) {
            // El maletin sale del bloque, no del jugador
        } else if (hand == null) {
            gear.setArtifact(ItemStack.EMPTY);
        } else {
            player.setItemInHand(hand, ItemStack.EMPTY);
        }
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (!stack.isEmpty()) {
                player.setItemSlot(slot, ItemStack.EMPTY);
                if (!isPiece(stack)) {
                    giveOrDrop(player, stack);
                }
            }
            player.setItemSlot(slot, makePiece(slot, data));
        }
        gear.setSuit(data);
        gear.setSuitUp(0);
        hold(player, true);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new SuitUpPayload(player.getId()));
        sound(player, SoundEvents.IRON_TRAPDOOR_OPEN, 1.0F, 0.8F);
        return true;
    }

    /** Cambia los datos del traje puesto y repinta sus piezas. */
    public static void updateWornSuit(ServerPlayer player, SuitData data) {
        gear(player).setSuit(data);
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (isPiece(stack)) {
                stack.set(ModContent.SUIT_DATA.get(), data);
            }
        }
    }

    public static void retract(ServerPlayer player) {
        PlayerGear gear = gear(player);
        SuitData data = gear.suit();
        if (data == null) {
            return;
        }
        // El editor del portico no puede quedarse abierto sin traje
        if (player.containerMenu instanceof SuitStationMenu menu && menu.isLocked()) {
            player.closeContainer();
        }
        Drones.recall(player);
        data = data.withDroneAway(false);
        gear.setSuit(null);
        gear.setSuitUp(-1);
        stopBeam(player, gear);
        hold(player, false);
        for (EquipmentSlot slot : ARMOR) {
            if (isPiece(player.getItemBySlot(slot))) {
                player.setItemSlot(slot, ItemStack.EMPTY);
            }
        }
        setFlight(player, false);
        gear.setStealth(false);
        removeSuitEffect(player, MobEffects.INVISIBILITY);
        removeSuitEffect(player, MobEffects.NIGHT_VISION);

        ItemStack caseStack = SuitCaseItem.create(data);
        if (gear.caseFromSlot() && gear.artifact().isEmpty()) {
            gear.setArtifact(caseStack);
        } else if (!player.getInventory().add(caseStack)) {
            if (gear.artifact().isEmpty()) {
                gear.setArtifact(caseStack);
            } else {
                player.drop(caseStack, false);
            }
        }
        sound(player, SoundEvents.PISTON_CONTRACT, 1.0F, 0.8F);
        particles(player, ParticleTypes.CLOUD, 20);
    }

    /** El traje recibe dano; al llegar a cero se repliega. */
    public static void wear(ServerPlayer player, float damage) {
        PlayerGear gear = gear(player);
        SuitData data = gear.suit();
        if (data == null || player.isCreative() || damage <= 0) {
            return;
        }
        SuitData next = data.withIntegrity(data.integrity() - Mth.ceil(damage * 2F));
        gear.setSuit(next);
        if (next.integrity() <= 0 && player.isAlive()) {
            retract(player);
            sound(player, SoundEvents.ANVIL_LAND, 0.6F, 1.4F);
            message(player, "broke");
        }
    }

    // ------------------------------------------------------------------ cada tick

    public static void tick(ServerPlayer player) {
        PlayerGear gear = gear(player);
        tickSequence(player, gear);
        tickBeam(player, gear);
        tickCharge(player, gear);
        Drones.tick(player);
        gear.setFlying(gear.suit() != null && player.getAbilities().flying);
        // Se lee despues del rayo para no pisar la energia que acaba de gastar
        SuitData data = gear.suit();

        if (data != null && !player.isSpectator() && player.isAlive()) {
            enforceSet(player, data);
            tickModules(player, gear, data);
        } else if (data == null) {
            for (EquipmentSlot slot : ARMOR) {
                if (isPiece(player.getItemBySlot(slot))) {
                    player.setItemSlot(slot, ItemStack.EMPTY);
                }
            }
            setFlight(player, false);
        }
        purgeLoosePieces(player);

        if (gear.gauntlet() && !isBracelet(gear.artifact()) && !isBracelet(player.getMainHandItem())) {
            gear.setGauntlet(false);
        }
        if (player.tickCount % 4 == 0 && gear.consumeDirty()) {
            sync(player);
        }
    }

    /** Sonidos y chispas de cada paso mientras el traje sube. */
    private static void tickSequence(ServerPlayer player, PlayerGear gear) {
        int time = gear.suitUp();
        if (time < 0) {
            return;
        }
        time++;
        for (int start : SuitSequence.STARTS) {
            // De los pies (0) a la cabeza (1)
            float height = (start - SuitSequence.RIGHT_BOOT)
                    / (float) (SuitSequence.HELMET - SuitSequence.RIGHT_BOOT);
            if (time == start) {
                sound(player, SoundEvents.PISTON_EXTEND, 0.35F, 1.3F + height * 0.5F);
            } else if (time == start + SuitSequence.RISE - 2) {
                // La placa encaja
                sound(player, SoundEvents.ARMOR_EQUIP_IRON.value(), 0.9F, 0.8F + height * 0.5F);
                ((ServerLevel) player.level()).sendParticles(ParticleTypes.CRIT,
                        player.getX(), player.getY() + 0.2 + height * 1.5, player.getZ(), 8, 0.3, 0.08, 0.3, 0.02);
            }
        }
        if (time == SuitSequence.MASK_END) {
            sound(player, SoundEvents.IRON_DOOR_CLOSE, 0.9F, 1.6F);
        } else if (time == SuitSequence.MASK_END + 6) {
            sound(player, SoundEvents.BEACON_ACTIVATE, 0.8F, 1.8F);
            particles(player, ParticleTypes.ELECTRIC_SPARK, 20);
        }
        if (time >= SuitSequence.END) {
            gear.setSuitUp(-1);
            hold(player, false);
        } else {
            gear.setSuitUp(time);
        }
    }

    /** El jugador se queda quieto sobre el maletin mientras se viste. */
    private static void hold(ServerPlayer player, boolean held) {
        AttributeInstance speed = player.getAttribute(Attributes.MOVEMENT_SPEED);
        if (speed == null) {
            return;
        }
        speed.removeModifier(IronMod.id("suiting_up"));
        if (held) {
            speed.addTransientModifier(new AttributeModifier(
                    IronMod.id("suiting_up"), -1.0, AttributeModifier.Operation.ADD_MULTIPLIED_TOTAL));
        }
    }

    /** El traje es un unico conjunto: si falta una pieza, vuelve a su sitio. */
    private static void enforceSet(ServerPlayer player, SuitData data) {
        for (EquipmentSlot slot : ARMOR) {
            ItemStack stack = player.getItemBySlot(slot);
            if (stack.is(pieceItem(slot))) {
                continue;
            }
            if (!stack.isEmpty() && !isPiece(stack)) {
                giveOrDrop(player, stack.copy());
            }
            player.setItemSlot(slot, makePiece(slot, data));
        }
    }

    private static void purgeLoosePieces(ServerPlayer player) {
        Inventory inventory = player.getInventory();
        for (int i = 0; i < inventory.items.size(); i++) {
            if (isPiece(inventory.items.get(i))) {
                inventory.items.set(i, ItemStack.EMPTY);
            }
        }
        if (isPiece(inventory.offhand.get(0))) {
            inventory.offhand.set(0, ItemStack.EMPTY);
        }
        if (isPiece(player.containerMenu.getCarried())) {
            player.containerMenu.setCarried(ItemStack.EMPTY);
        }
    }

    private static void tickModules(ServerPlayer player, PlayerGear gear, SuitData data) {
        SuitData next = data;
        boolean creative = player.isCreative();

        // El traje vuela de serie; la inercia, el turbo y los efectos los pone cada cliente
        setFlight(player, data.energy() > 0);
        if (player.getAbilities().flying) {
            if (!creative) {
                // Largo alcance: un tercio del gasto. Turbo: doble solo a toda potencia
                int cost = data.has(SuitModule.MEGA_THRUSTER) ? (player.tickCount % 3 == 0 ? 1 : 0)
                        : data.has(SuitModule.THRUSTER) && player.isSprinting() ? 2 : 1;
                next = next.withEnergy(Math.max(0, next.energy() - cost));
                if (next.energy() <= 0) {
                    setFlight(player, false);
                    player.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 120, 0, false, false));
                    message(player, "no_energy");
                }
            }
        }

        if (gear.stealth()) {
            if (!data.has(SuitModule.STEALTH_DRONE) || next.energy() <= 0) {
                gear.setStealth(false);
                removeSuitEffect(player, MobEffects.INVISIBILITY);
            } else {
                if (!creative) {
                    next = next.withEnergy(next.energy() - 2);
                }
                if (player.tickCount % 10 == 0 || !player.hasEffect(MobEffects.INVISIBILITY)) {
                    player.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, 30, 0, true, false, false));
                }
            }
        }

        if (data.has(SuitModule.VISOR) && player.tickCount % 20 == 0) {
            player.addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, 400, 0, true, false, false));
        }
        gear.setSuit(next);
    }

    private static void setFlight(ServerPlayer player, boolean enabled) {
        AttributeInstance attribute = player.getAttribute(NeoForgeMod.CREATIVE_FLIGHT);
        if (attribute == null) {
            return;
        }
        boolean present = attribute.getModifier(IronMod.id("suit_flight")) != null;
        if (enabled && !present) {
            attribute.addOrUpdateTransientModifier(new AttributeModifier(
                    IronMod.id("suit_flight"), 1.0, AttributeModifier.Operation.ADD_VALUE));
        } else if (!enabled && present) {
            attribute.removeModifier(IronMod.id("suit_flight"));
        }
    }

    /** Quita solo los efectos puestos por el traje (ambientales), no los de pociones. */
    private static void removeSuitEffect(ServerPlayer player, Holder<MobEffect> effect) {
        MobEffectInstance instance = player.getEffect(effect);
        if (instance != null && instance.isAmbient() && instance.getDuration() <= 400) {
            player.removeEffect(effect);
        }
    }

    // ------------------------------------------------------------------ armas y sigilo

    public static void toggleStealth(ServerPlayer player) {
        PlayerGear gear = gear(player);
        SuitData data = gear.suit();
        if (data == null || !data.has(SuitModule.STEALTH_DRONE)) {
            message(player, "no_drone");
            return;
        }
        gear.setStealth(!gear.stealth());
        if (!gear.stealth()) {
            removeSuitEffect(player, MobEffects.INVISIBILITY);
        }
        sound(player, gear.stealth() ? SoundEvents.BEACON_ACTIVATE : SoundEvents.BEACON_DEACTIVATE, 0.5F, 1.8F);
    }

    public static void breakStealth(ServerPlayer player) {
        PlayerGear gear = gear(player);
        if (gear.stealth()) {
            gear.setStealth(false);
            removeSuitEffect(player, MobEffects.INVISIBILITY);
        }
    }

    /** Tecla de plegado: guarda o saca a la vez todos los aparatos que esten en ese modo. */
    public static void toggleDevices(ServerPlayer player) {
        SuitData data = gear(player).suit();
        if (player.isSpectator() || !player.isAlive() || data == null) {
            return;
        }
        // Si alguno esta fuera se guardan todos; si no, salen todos
        boolean any = false;
        boolean fold = false;
        for (SuitData.Device device : SuitData.Device.values()) {
            if (data.hasDevice(device) && data.mode(device) == SuitData.CANNON_KEY) {
                any = true;
                fold |= !data.folded(device);
            }
        }
        if (!any) {
            return;
        }
        SuitData next = data;
        for (SuitData.Device device : SuitData.Device.values()) {
            if (data.hasDevice(device) && data.mode(device) == SuitData.CANNON_KEY) {
                next = next.withFolded(device, fold);
            }
        }
        updateWornSuit(player, next);
        sound(player, fold ? SoundEvents.PISTON_CONTRACT : SoundEvents.PISTON_EXTEND, 0.5F, 1.7F);
    }

    /** Tecla de disparo: usa el blaster del traje o, si no hay, la pulsera. */
    public static void fire(ServerPlayer player) {
        if (player.isSpectator() || !player.isAlive()) {
            return;
        }
        PlayerGear gear = gear(player);
        SuitData data = gear.suit();
        if (data != null && data.hasBlaster()) {
            fireSuit(player, gear, data);
            return;
        }
        if (isBracelet(player.getMainHandItem())) {
            fireBracelet(player, player.getMainHandItem());
        } else if (isBracelet(player.getOffhandItem())) {
            fireBracelet(player, player.getOffhandItem());
        } else if (isBracelet(gear.artifact()) && (gear.gauntlet() || data != null)) {
            fireBracelet(player, gear.artifact());
        } else if (data != null) {
            // Sin mejora de blaster quedan los repulsores de las palmas
            fireSuit(player, gear, data);
        }
    }

    private static void fireSuit(ServerPlayer player, PlayerGear gear, SuitData data) {
        long time = player.level().getGameTime();
        if (time < gear.nextShot() || gear.charge() >= 0) {
            return;
        }
        boolean heavy = data.has(SuitModule.HEAVY_BLASTER);
        boolean base = !data.hasBlaster();
        int cost = heavy ? 120 : base ? 15 : 40;
        if (!player.isCreative()) {
            if (data.energy() < cost) {
                sound(player, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5F, 2.0F);
                message(player, "no_energy");
                return;
            }
            gear.setSuit(data.withEnergy(data.energy() - cost));
        }
        gear.setNextShot(time + (heavy ? ArcBomb.CHARGE + 30 : 8));
        breakStealth(player);
        boolean left = gear.nextHandIsLeft();
        if (heavy) {
            // Primero se carga en la palma; tickCharge la suelta
            gear.setCharge(0);
            PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BombPayload(player.getId(),
                    BombPayload.CHARGE, 0, new Vec3(left ? -0.35 : 0.35, 0, 0), Vec3.ZERO));
            sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.4F);
            return;
        }
        player.swing(left ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
        beam(player, left ? -0.35 : 0.35, base ? 24 : 40, base ? 3F : 6F, base ? 0.1 : 0.3,
                base ? ShotPayload.BASE : ShotPayload.BLASTER);
        sound(player, SoundEvents.FIREWORK_ROCKET_BLAST, 1.0F, 1.5F);
    }

    private static void tickCharge(ServerPlayer player, PlayerGear gear) {
        int time = gear.charge();
        if (time < 0) {
            return;
        }
        SuitData data = gear.suit();
        if (data == null || !data.has(SuitModule.HEAVY_BLASTER) || !player.isAlive()) {
            gear.setCharge(-1);
            return;
        }
        if (time + 1 < ArcBomb.CHARGE) {
            gear.setCharge(time + 1);
            return;
        }
        gear.setCharge(-1);
        // La mano que toco al empezar a cargar
        boolean left = gear.leftHand();
        player.swing(left ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND, true);
        ArcBomb.launch(player, left ? -0.35 : 0.35);
        sound(player, SoundEvents.FIREWORK_ROCKET_LARGE_BLAST, 1.2F, 0.6F);
    }

    // ------------------------------------------------------------------ rayo del pecho

    public static void fireChestBeam(ServerPlayer player) {
        PlayerGear gear = gear(player);
        SuitData data = gear.suit();
        if (data == null || !data.has(SuitModule.CHEST_BEAM)) {
            message(player, "no_beam");
            return;
        }
        if (player.isSpectator() || gear.beam() >= 0 || gear.suitUp() >= 0
                || player.level().getGameTime() < gear.nextBeam()) {
            return;
        }
        if (!player.isCreative() && data.energy() < ChestBeam.ENERGY_PER_TICK * 10) {
            message(player, "no_energy");
            return;
        }
        gear.setBeam(0);
        breakStealth(player);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BeamPayload(player.getId(), true));
        sound(player, SoundEvents.BEACON_POWER_SELECT, 1.0F, 1.8F);
    }

    private static void tickBeam(ServerPlayer player, PlayerGear gear) {
        int time = gear.beam();
        if (time < 0) {
            return;
        }
        SuitData data = gear.suit();
        if (data == null || !data.has(SuitModule.CHEST_BEAM) || !player.isAlive() || time >= ChestBeam.END) {
            stopBeam(player, gear);
            return;
        }
        gear.setBeam(time + 1);
        if (time < ChestBeam.CHARGE) {
            return;
        }
        if (!player.isCreative()) {
            if (data.energy() < ChestBeam.ENERGY_PER_TICK) {
                message(player, "no_energy");
                stopBeam(player, gear);
                return;
            }
            gear.setSuit(data.withEnergy(data.energy() - ChestBeam.ENERGY_PER_TICK));
        }
        if (time == ChestBeam.CHARGE) {
            sound(player, SoundEvents.WARDEN_SONIC_BOOM, 0.7F, 1.6F);
        } else if (time % 10 == 0) {
            sound(player, SoundEvents.BEACON_AMBIENT, 1.5F, 2.0F);
        }
        ServerLevel level = (ServerLevel) player.level();
        Vec3 from = ChestBeam.origin(player, 1F);
        Vec3 to = ChestBeam.end(player, 1F);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, to.x, to.y, to.z, 4, 0.15, 0.15, 0.15, 0.1);
        if ((time - ChestBeam.CHARGE) % 5 == 0) {
            AABB area = new AABB(from, to).inflate(1.0);
            for (LivingEntity target : level.getEntitiesOfClass(LivingEntity.class, area,
                    other -> other != player && other.isAlive() && !other.isSpectator())) {
                // Atraviesa: dana a todo lo que toque la linea
                if (target.getBoundingBox().inflate(0.3).clip(from, to).isPresent()) {
                    target.invulnerableTime = 0;
                    target.hurt(level.damageSources().playerAttack(player), 5F);
                }
            }
        }
    }

    private static void stopBeam(ServerPlayer player, PlayerGear gear) {
        if (gear.beam() < 0) {
            return;
        }
        gear.setBeam(-1);
        gear.setNextBeam(player.level().getGameTime() + ChestBeam.COOLDOWN);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, new BeamPayload(player.getId(), false));
    }

    public static void fireBracelet(ServerPlayer player, ItemStack bracelet) {
        PlayerGear gear = gear(player);
        long time = player.level().getGameTime();
        if (time < gear.nextShot() || player.isSpectator() || !isBracelet(bracelet)) {
            return;
        }
        if (!player.isCreative()) {
            int charge = ArcBraceletItem.charge(bracelet);
            if (charge < ArcBraceletItem.SHOT_COST) {
                sound(player, SoundEvents.IRON_TRAPDOOR_CLOSE, 0.5F, 2.0F);
                message(player, "no_energy");
                return;
            }
            ArcBraceletItem.setCharge(bracelet, charge - ArcBraceletItem.SHOT_COST);
            gear.markDirty();
        }
        gear.setNextShot(time + 12);
        breakStealth(player);
        beam(player, 0.35, 24, 5F, 0.2, ShotPayload.BRACELET);
        sound(player, SoundEvents.LIGHTNING_BOLT_IMPACT, 0.4F, 1.8F);
    }

    private static void beam(ServerPlayer player, double side, double range, float damage, double knockback,
                             int kind) {
        ServerLevel level = (ServerLevel) player.level();
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        Vec3 end = eye.add(look.scale(range));
        BlockHitResult blockHit = level.clip(new ClipContext(eye, end,
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        if (blockHit.getType() != HitResult.Type.MISS) {
            end = blockHit.getLocation();
        }
        EntityHitResult entityHit = ProjectileUtil.getEntityHitResult(level, player, eye, end,
                new AABB(eye, end).inflate(1.0),
                entity -> entity instanceof LivingEntity && entity.isAlive() && !entity.isSpectator());
        if (entityHit != null) {
            Entity target = entityHit.getEntity();
            end = target.getBoundingBox().getCenter();
            if (target.hurt(level.damageSources().playerAttack(player), damage)
                    && target instanceof LivingEntity living) {
                living.knockback(knockback, -look.x, -look.z);
            }
        }

        // El laser lo dibuja cada cliente; aqui solo saltan las chispas del impacto
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, end.x, end.y, end.z, 5, 0.1, 0.1, 0.1, 0.15);
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player,
                new ShotPayload(player.getId(), (float) side, end.x, end.y, end.z, kind));
    }

    // ------------------------------------------------------------------ utilidades

    public static GearSyncPayload snapshot(ServerPlayer player) {
        PlayerGear gear = gear(player);
        return new GearSyncPayload(player.getId(), gear.artifact().copy(), gear.gauntlet(), gear.stealth(),
                java.util.Optional.ofNullable(gear.suit()), gear.flying());
    }

    public static void sync(ServerPlayer player) {
        PacketDistributor.sendToPlayersTrackingEntityAndSelf(player, snapshot(player));
    }

    private static void giveOrDrop(ServerPlayer player, ItemStack stack) {
        if (!player.getInventory().add(stack)) {
            player.drop(stack, false);
        }
    }

    private static void message(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.ironmod." + key), true);
    }

    private static void sound(ServerPlayer player, SoundEvent event, float volume, float pitch) {
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(), event,
                SoundSource.PLAYERS, volume, pitch);
    }

    private static void particles(ServerPlayer player, ParticleOptions particle, int count) {
        ((ServerLevel) player.level()).sendParticles(particle,
                player.getX(), player.getY() + 1.0, player.getZ(), count, 0.3, 0.6, 0.3, 0.02);
    }

    private SuitManager() {
    }
}
