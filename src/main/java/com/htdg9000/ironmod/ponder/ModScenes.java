package com.htdg9000.ironmod.ponder;

import com.htdg9000.ironmod.block.RepairTableBlockEntity;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import com.simibubi.create.foundation.ponder.CreateSceneBuilder;
import net.createmod.catnip.math.Pointing;
import net.createmod.ponder.api.element.ElementLink;
import net.createmod.ponder.api.element.EntityElement;
import net.createmod.ponder.api.scene.SceneBuilder;
import net.createmod.ponder.api.scene.SceneBuildingUtil;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;

/** Los textos en ingles de aqui se traducen en los archivos de idioma (text_1, text_2...). */
public final class ModScenes {
    public static void suitCase(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suit_case", "Wearing the suit case");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);

        ElementLink<EntityElement> stand = scene.world().createEntity(level -> {
            ArmorStand armorStand = new ArmorStand(level, 2.5, 1, 2.5);
            armorStand.setYRot(180);
            return armorStand;
        });
        BlockPos floor = util.grid().at(2, 1, 2);
        scene.idle(20);

        scene.overlay().showText(70)
                .text("The suit travels folded inside its case")
                .pointAt(util.vector().centerOf(floor));
        scene.idle(80);

        scene.overlay().showControls(util.vector().topOf(floor), Pointing.DOWN, 40)
                .rightClick()
                .withItem(new ItemStack(ModItems.SUIT_CASE.get()));
        scene.idle(30);
        SuitData data = SuitData.createDefault();
        scene.world().modifyEntity(stand, entity -> {
            if (entity instanceof ArmorStand armorStand) {
                for (EquipmentSlot slot : new EquipmentSlot[] {
                        EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET}) {
                    armorStand.setItemSlot(slot, SuitManager.makePiece(slot, data));
                }
            }
        });
        scene.effects().indicateSuccess(floor);
        scene.idle(20);

        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Right-click it, or press G, to deploy all four pieces as one set")
                .pointAt(util.vector().centerOf(floor));
        scene.idle(90);
        scene.overlay().showText(80)
                .text("Your armor moves to your inventory. Without enough room, the suit stays closed")
                .pointAt(util.vector().centerOf(floor));
        scene.idle(90);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Press J to keep the case in the artifact slot and deploy it from there")
                .pointAt(util.vector().centerOf(floor));
        scene.idle(90);
        scene.markAsFinished();
    }

    public static void suitStation(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("suit_station", "Customizing your suit");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos station = util.grid().at(2, 1, 2);
        scene.world().showSection(util.select().position(station), Direction.DOWN);
        scene.idle(20);

        scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 40)
                .rightClick();
        scene.idle(20);
        scene.overlay().showText(70)
                .text("Open the Suit Station and place your case inside")
                .pointAt(util.vector().centerOf(station))
                .placeNearTarget();
        scene.idle(80);
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Paint each piece separately: primary, secondary and lights")
                .pointAt(util.vector().centerOf(station))
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showControls(util.vector().topOf(station), Pointing.DOWN, 50)
                .withItem(new ItemStack(ModItems.MODULES.get(SuitModule.THRUSTER).get()));
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("Five module slots: head, chest, back, arms and feet")
                .pointAt(util.vector().centerOf(station))
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("Take the case out to keep every change")
                .pointAt(util.vector().centerOf(station))
                .placeNearTarget();
        scene.idle(80);
        scene.markAsFinished();
    }

    public static void repairTable(SceneBuilder builder, SceneBuildingUtil util) {
        CreateSceneBuilder scene = new CreateSceneBuilder(builder);
        scene.title("repair_table", "Repairing and recharging");
        scene.configureBasePlate(0, 0, 5);
        scene.showBasePlate();
        scene.idle(10);
        BlockPos table = util.grid().at(2, 1, 2);
        scene.world().showSection(util.select().position(table), Direction.DOWN);
        scene.idle(20);

        ItemStack damaged = SuitCaseItem.create(SuitData.createDefault().withIntegrity(20).withEnergy(0));
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 40)
                .rightClick()
                .withItem(damaged);
        scene.idle(20);
        scene.world().modifyBlockEntity(table, RepairTableBlockEntity.class,
                be -> be.setStoredForPonder(damaged.copy()));
        scene.overlay().showText(70)
                .text("A broken suit folds away. Place its case on the Repair Table")
                .pointAt(util.vector().topOf(table))
                .placeNearTarget();
        scene.idle(80);

        scene.world().showSection(util.select().fromTo(3, 1, 2, 4, 1, 2), Direction.WEST);
        scene.idle(10);
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 4, 1, 2), 32);
        scene.effects().rotationDirectionIndicator(util.grid().at(3, 1, 2));
        scene.overlay().showText(80)
                .attachKeyFrame()
                .text("With rotation, the arm slowly repairs and recharges it")
                .pointAt(util.vector().topOf(table))
                .placeNearTarget();
        scene.idle(90);
        scene.overlay().showText(70)
                .text("More speed means less waiting")
                .pointAt(util.vector().centerOf(util.grid().at(3, 1, 2)))
                .placeNearTarget();
        scene.world().setKineticSpeed(util.select().fromTo(2, 1, 2, 4, 1, 2), 128);
        scene.idle(80);
        scene.overlay().showControls(util.vector().topOf(table), Pointing.DOWN, 40)
                .rightClick();
        scene.overlay().showText(70)
                .text("Take it back with an empty hand")
                .pointAt(util.vector().topOf(table))
                .placeNearTarget();
        scene.idle(80);
        scene.markAsFinished();
    }

    private ModScenes() {
    }
}
