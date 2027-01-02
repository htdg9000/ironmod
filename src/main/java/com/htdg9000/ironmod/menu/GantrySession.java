package com.htdg9000.ironmod.menu;

import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.item.SuitModuleItem;
import com.htdg9000.ironmod.suit.PlayerGear;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

/**
 * Edicion del traje puesto. El contenedor trabaja sobre un maletin virtual, y cada cambio
 * se copia al momento al traje; asi los modulos nunca estan en dos sitios.
 */
public final class GantrySession {
    public static SuitStationContainer container(ServerPlayer player, Predicate<Player> nearby) {
        SuitStationContainer[] holder = new SuitStationContainer[1];
        holder[0] = new SuitStationContainer(true, () -> apply(player, holder[0]),
                other -> other == player && SuitManager.gear(player).suit() != null && nearby.test(other));
        holder[0].setItem(0, SuitCaseItem.create(SuitManager.gear(player).suit()));
        return holder[0];
    }

    private static void apply(ServerPlayer player, SuitStationContainer container) {
        PlayerGear gear = SuitManager.gear(player);
        SuitData worn = gear.suit();
        if (worn == null || container.getItem(0).isEmpty()) {
            return;
        }
        SuitData edited = SuitCaseItem.data(container.getItem(0));
        List<String> modules = new ArrayList<>();
        for (int i = 1; i < SuitStationContainer.SIZE; i++) {
            modules.add(container.getItem(i).getItem() instanceof SuitModuleItem item ? item.module().key() : "");
        }
        SuitData next = worn.withModules(modules);
        for (int piece = 0; piece < SuitData.PIECES; piece++) {
            for (int zone = 0; zone < SuitData.ZONES; zone++) {
                next = next.withColor(piece, zone, edited.color(piece, zone));
            }
        }
        SuitManager.updateWornSuit(player, next.withCannon(edited.cannon()));
    }

    private GantrySession() {
    }
}
