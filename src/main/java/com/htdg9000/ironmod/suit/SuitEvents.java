package com.htdg9000.ironmod.suit;

import com.htdg9000.ironmod.item.SuitPieceItem;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameRules;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.item.ItemTossEvent;
import net.neoforged.neoforge.event.entity.living.LivingChangeTargetEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingFallEvent;
import net.neoforged.neoforge.event.entity.player.AttackEntityEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SuitEvents {
    public static void register(IEventBus bus) {
        bus.addListener(net.neoforged.neoforge.event.tick.LevelTickEvent.Post.class, ArcBomb::tick);

        bus.addListener(PlayerTickEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                SuitManager.tick(player);
            }
        });

        bus.addListener(LivingDamageEvent.Post.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && !event.getSource().is(DamageTypeTags.BYPASSES_ARMOR)) {
                SuitManager.wear(player, event.getOriginalDamage());
            }
        });

        bus.addListener(LivingFallEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                SuitData data = SuitManager.gear(player).suit();
                if (data != null && data.energy() > 0) {
                    event.setCanceled(true);
                }
            }
        });

        // Al morir el traje se repliega antes de que caiga el inventario
        bus.addListener(EventPriority.LOWEST, false, LivingDeathEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                SuitManager.retract(player);
                SuitManager.gear(player).setGauntlet(false);
            }
        });

        bus.addListener(LivingDropsEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player
                    && !player.level().getGameRules().getBoolean(GameRules.RULE_KEEPINVENTORY)) {
                PlayerGear gear = SuitManager.gear(player);
                ItemStack artifact = gear.artifact();
                if (!artifact.isEmpty()) {
                    event.getDrops().add(new ItemEntity(player.level(),
                            player.getX(), player.getY(), player.getZ(), artifact));
                    gear.setArtifact(ItemStack.EMPTY);
                }
            }
        });

        // Las piezas sueltas nunca existen como objeto en el mundo
        bus.addListener(ItemTossEvent.class, event -> {
            if (event.getEntity().getItem().getItem() instanceof SuitPieceItem) {
                event.setCanceled(true);
            }
        });
        bus.addListener(EntityJoinLevelEvent.class, event -> {
            if (event.getEntity() instanceof ItemEntity item && item.getItem().getItem() instanceof SuitPieceItem) {
                event.setCanceled(true);
            }
        });

        bus.addListener(LivingChangeTargetEvent.class, event -> {
            if (event.getNewAboutToBeSetTarget() instanceof ServerPlayer player
                    && SuitManager.gear(player).stealth()) {
                event.setCanceled(true);
            }
        });
        bus.addListener(AttackEntityEvent.class, event -> {
            if (event.getEntity() instanceof ServerPlayer player) {
                SuitManager.breakStealth(player);
            }
        });

        bus.addListener(PlayerEvent.PlayerLoggedInEvent.class, event -> resync(event.getEntity()));
        bus.addListener(PlayerEvent.PlayerRespawnEvent.class, event -> resync(event.getEntity()));
        bus.addListener(PlayerEvent.PlayerChangedDimensionEvent.class, event -> resync(event.getEntity()));
        bus.addListener(PlayerEvent.StartTracking.class, event -> {
            if (event.getTarget() instanceof ServerPlayer target && event.getEntity() instanceof ServerPlayer watcher) {
                PacketDistributor.sendToPlayer(watcher, SuitManager.snapshot(target));
            }
        });
    }

    private static void resync(Object entity) {
        if (entity instanceof ServerPlayer player) {
            SuitManager.gear(player).markDirty();
        }
    }

    private SuitEvents() {
    }
}
