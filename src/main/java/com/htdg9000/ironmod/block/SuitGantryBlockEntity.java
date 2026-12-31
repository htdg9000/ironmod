package com.htdg9000.ironmod.block;

import com.htdg9000.ironmod.menu.GantrySession;
import com.htdg9000.ironmod.menu.SuitStationContainer;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.registry.ModBlockEntities;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.PlayerGear;
import com.htdg9000.ironmod.suit.SuitManager;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.SimpleMenuProvider;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;

import java.util.List;
import java.util.UUID;

public class SuitGantryBlockEntity extends BlockEntity {
    /** Ticks que hay que estar en medio antes de que se abra el editor. */
    private static final int DELAY = 25;

    private UUID occupant;
    private int time;
    private float extension;
    private float previousExtension;

    public SuitGantryBlockEntity(BlockPos pos, BlockState state) {
        super(ModBlockEntities.SUIT_GANTRY.get(), pos, state);
    }

    public boolean isStandingOn(Player player) {
        return !player.isSpectator() && player.isAlive()
                && new AABB(worldPosition).deflate(0.1, 0, 0.1).contains(player.position());
    }

    /** 0 = brazos recogidos, 1 = trabajando. Solo en el cliente. */
    public float extension(float partialTick) {
        return Mth.lerp(partialTick, previousExtension, extension);
    }

    /** La plataforma a la que sirve un brazo (en diagonal), o null. */
    public static SuitGantryBlockEntity servedBy(BlockEntity arm) {
        if (arm.getLevel() == null) {
            return null;
        }
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                if (arm.getLevel().getBlockEntity(arm.getBlockPos().offset(x, 0, z))
                        instanceof SuitGantryBlockEntity found) {
                    return found;
                }
            }
        }
        return null;
    }

    /** Hacen falta al menos dos brazos en las esquinas recibiendo rotacion. */
    public boolean isPowered() {
        int turning = 0;
        for (int x = -1; x <= 1; x += 2) {
            for (int z = -1; z <= 1; z += 2) {
                if (level.getBlockEntity(worldPosition.offset(x, 0, z)) instanceof GantryArmBlockEntity arm
                        && arm.getSpeed() != 0) {
                    turning++;
                }
            }
        }
        return turning >= 2;
    }

    private boolean served;

    public void tick() {
        List<Player> players = level.getEntitiesOfClass(Player.class, new AABB(worldPosition), this::isStandingOn);
        if (level.isClientSide) {
            previousExtension = extension;
            extension = Mth.approach(extension, players.isEmpty() || !isPowered() ? 0F : 1F, 1F / DELAY);
            return;
        }
        if (players.isEmpty()) {
            occupant = null;
            time = 0;
            served = false;
            return;
        }
        Player player = players.get(0);
        if (!player.getUUID().equals(occupant)) {
            occupant = player.getUUID();
            time = 0;
            served = false;
            level.playSound(null, worldPosition, SoundEvents.PISTON_EXTEND, SoundSource.BLOCKS, 0.7F, 1.2F);
        }
        // Solo una vez por visita; para repetir, clic derecho o bajar y subir
        if (++time >= DELAY && !served && player instanceof ServerPlayer serverPlayer
                && SuitManager.gear(serverPlayer).suitUp() < 0) {
            served = true;
            serve(serverPlayer);
        }
    }

    /** Pone el traje si hace falta y abre el editor. */
    public void serve(ServerPlayer player) {
        if (!isPowered()) {
            player.displayClientMessage(Component.translatable("message.ironmod.gantry_no_power"), true);
            return;
        }
        if (!suitUp(player)) {
            player.displayClientMessage(Component.translatable("message.ironmod.gantry_no_suit"), true);
            return;
        }
        if (SuitManager.gear(player).suitUp() >= 0) {
            served = false; // el editor se abre cuando termine de vestirse
            return;
        }
        SuitStationContainer container = GantrySession.container(player,
                other -> !isRemoved() && other.distanceToSqr(worldPosition.getCenter()) < 9);
        player.openMenu(new SimpleMenuProvider(
                (id, inventory, p) -> SuitStationMenu.gantry(id, inventory, container),
                Component.translatable("block.ironmod.suit_gantry")));
    }

    private static boolean suitUp(ServerPlayer player) {
        PlayerGear gear = SuitManager.gear(player);
        if (gear.suit() != null) {
            return true;
        }
        for (InteractionHand hand : InteractionHand.values()) {
            if (player.getItemInHand(hand).is(ModItems.SUIT_CASE.get())) {
                return SuitManager.deploy(player, hand);
            }
        }
        return gear.artifact().is(ModItems.SUIT_CASE.get()) && SuitManager.deploy(player, null);
    }
}
