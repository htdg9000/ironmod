package com.htdg9000.ironmod.test;

import com.htdg9000.ironmod.block.SuitCaseBlockEntity;
import com.simibubi.create.AllBlocks;
import com.htdg9000.ironmod.block.SuitGantryBlockEntity;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.block.RepairTableBlockEntity;
import com.htdg9000.ironmod.item.ArcBraceletItem;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.menu.GantrySession;
import com.htdg9000.ironmod.menu.SuitStationContainer;
import com.htdg9000.ironmod.menu.SuitStationMenu;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.ModuleSlot;
import com.htdg9000.ironmod.suit.PlayerGear;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.authlib.GameProfile;
import io.netty.buffer.Unpooled;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.animal.Pig;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.NeoForgeMod;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

import java.util.List;
import java.util.UUID;

/** Pruebas de la logica del servidor. Se ejecutan con ./gradlew runGameTestServer */
@GameTestHolder(IronMod.MODID)
@PrefixGameTestTemplate(false)
public class IronModTests {
    private static FakePlayer player(GameTestHelper helper) {
        FakePlayer player = new FakePlayer(helper.getLevel(), new GameProfile(UUID.randomUUID(), "tester"));
        player.setGameMode(GameType.SURVIVAL);
        Vec3 pos = helper.absoluteVec(new Vec3(1.5, 2, 1.5));
        player.moveTo(pos.x, pos.y, pos.z, 0, 0);
        return player;
    }

    private static ItemStack caseWith(SuitModule... modules) {
        String[] ids = new String[com.htdg9000.ironmod.suit.ModuleSlot.values().length];
        java.util.Arrays.fill(ids, "");
        for (SuitModule module : modules) {
            ids[module.slot().ordinal()] = module.key();
        }
        return SuitCaseItem.create(SuitData.createDefault().withModules(List.of(ids)));
    }

    private static boolean hasItem(FakePlayer player, ItemStack wanted) {
        return player.getInventory().items.stream().anyMatch(stack -> stack.is(wanted.getItem()));
    }

    @GameTest(template = "empty")
    public static void deployAndRetract(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemSlot(EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith());

        helper.assertTrue(SuitManager.deploy(player, InteractionHand.MAIN_HAND), "no se desplego");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(ModItems.SUIT_HELMET.get()), "sin casco");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SUIT_CHESTPLATE.get()), "sin pechera");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SUIT_BOOTS.get()), "sin botas");
        helper.assertTrue(hasItem(player, new ItemStack(Items.DIAMOND_CHESTPLATE)), "la armadura no esta guardada");

        SuitManager.retract(player);
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.CHEST).isEmpty(), "la pechera sigue puesta");
        helper.assertTrue(hasItem(player, caseWith()), "no volvio el maletin");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void placedCaseCanBeWorn(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith(SuitModule.VISOR));
        BlockPos floor = helper.absolutePos(new BlockPos(3, 1, 3)); // el suelo de la estructura
        player.getMainHandItem().useOn(new UseOnContext(player, InteractionHand.MAIN_HAND,
                new BlockHitResult(Vec3.atCenterOf(floor).add(0, 0.5, 0), Direction.UP, floor, false)));
        BlockPos placed = floor.above();
        BlockState state = helper.getLevel().getBlockState(placed);
        helper.assertTrue(state.is(ModBlocks.SUIT_CASE.get()), "no se coloco");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "sigue en la mano");

        // Tocarlo solo lo recoge
        state.useWithoutItem(helper.getLevel(), player,
                new BlockHitResult(Vec3.atCenterOf(placed), Direction.UP, placed, false));
        helper.assertTrue(helper.getLevel().getBlockState(placed).isAir(), "el bloque sigue ahi");
        helper.assertTrue(SuitManager.gear(player).suit() == null, "se puso sin pisarlo");
        helper.assertTrue(player.getInventory().items.stream()
                .anyMatch(stack -> stack.is(ModItems.SUIT_CASE.get())), "no se recogio");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void steppingOnOpenCaseSuitsUp(GameTestHelper helper) {
        FakePlayer player = player(helper);
        BlockPos pos = helper.absolutePos(new BlockPos(3, 2, 3));
        helper.getLevel().setBlockAndUpdate(pos, ModBlocks.SUIT_CASE.get().defaultBlockState());
        ((SuitCaseBlockEntity) helper.getLevel().getBlockEntity(pos)).setStored(caseWith(SuitModule.VISOR));
        player.setPos(Vec3.atBottomCenterOf(pos));
        helper.getLevel().getBlockState(pos).entityInside(helper.getLevel(), pos, player);
        helper.assertTrue(helper.getLevel().getBlockState(pos).isAir(), "el maletin sigue en el suelo");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.FEET).is(ModItems.SUIT_BOOTS.get()), "sin botas");
        helper.assertTrue(SuitManager.gear(player).suitUp() == 0, "no empezo la secuencia");
        SuitManager.retract(player);
        helper.assertTrue(SuitManager.gear(player).suitUp() < 0, "la secuencia no se cancelo");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gantryEditsWornSuit(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith(SuitModule.VISOR));
        helper.assertTrue(SuitManager.deploy(player, InteractionHand.MAIN_HAND), "no se desplego");
        SuitStationContainer container = GantrySession.container(player, other -> true);
        SuitStationMenu menu = SuitStationMenu.gantry(1, player.getInventory(), container);

        menu.paint(-1, 0, 0x123456);
        helper.assertTrue(SuitManager.gear(player).suit().color(0, 0) == 0x123456, "no pinto");
        helper.assertTrue(SuitCaseItem.data(player.getItemBySlot(EquipmentSlot.CHEST)).color(1, 0) == 0x123456,
                "la pechera no cambio");

        menu.quickMoveStack(player, 0);
        helper.assertTrue(!container.getItem(0).isEmpty(), "se pudo sacar el maletin virtual");
        menu.quickMoveStack(player, 1 + ModuleSlot.HEAD.ordinal());
        helper.assertTrue(!SuitManager.gear(player).suit().has(SuitModule.VISOR), "el visor sigue en el traje");
        helper.assertTrue(hasItem(player, new ItemStack(ModItems.MODULES.get(SuitModule.VISOR).get())), "sin visor");

        SuitManager.retract(player);
        helper.assertTrue(!menu.stillValid(player), "el editor sigue valido sin traje");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 100)
    public static void gantryNeedsTwoPoweredArms(GameTestHelper helper) {
        BlockPos gantry = new BlockPos(2, 2, 2);
        BlockPos cog = gantry.offset(0, 0, -1);
        helper.setBlock(gantry, ModBlocks.SUIT_GANTRY.get());
        helper.setBlock(cog.west(), ModBlocks.GANTRY_ARM.get());
        helper.setBlock(cog.east(), ModBlocks.GANTRY_ARM.get());
        helper.setBlock(cog, AllBlocks.COGWHEEL.getDefaultState()
                .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
        helper.runAfterDelay(20, () -> {
            SuitGantryBlockEntity entity = helper.getBlockEntity(gantry);
            helper.assertTrue(!entity.isPowered(), "se mueve sin motor");
            helper.setBlock(cog.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                    .setValue(BlockStateProperties.FACING, Direction.UP));
        });
        helper.runAfterDelay(50, () -> {
            SuitGantryBlockEntity entity = helper.getBlockEntity(gantry);
            helper.assertTrue(entity.isPowered(), "la rueda no mueve los brazos");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void spyDroneBreaksAndCoolsDown(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith(SuitModule.SPY_DRONE));
        SuitManager.deploy(player, InteractionHand.MAIN_HAND);

        com.htdg9000.ironmod.suit.Drones.toggle(player);
        var drone = SuitManager.gear(player).drone();
        helper.assertTrue(drone != null && SuitManager.gear(player).suit().droneAway(), "el dron no salio");
        drone.hurt(helper.getLevel().damageSources().playerAttack(player), 10F);
        helper.assertTrue(drone.isRemoved() && SuitManager.gear(player).drone() == null, "el dron aguanta demasiado");
        com.htdg9000.ironmod.suit.Drones.toggle(player);
        helper.assertTrue(SuitManager.gear(player).drone() == null, "salio otro sin esperar");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void devicesHaveTheirOwnColors(GameTestHelper helper) {
        SuitData data = SuitData.createDefault().withColor(1, 0, 0x112233);
        helper.assertTrue(data.color(SuitData.CANNON_PIECE, 0) == 0x112233, "el canon no sigue al pecho");
        data = data.withColor(SuitData.CANNON_PIECE, 0, 0x445566);
        helper.assertTrue(data.color(SuitData.CANNON_PIECE, 0) == 0x445566 && data.color(1, 0) == 0x112233,
                "el color del canon no va aparte");
        data = data.withColor(-1, 0, 0x778899);
        helper.assertTrue(data.color(SuitData.CANNON_PIECE, 0) == 0x778899, "pintar todo no alcanza al canon");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void fullInventoryBlocksDeploy(GameTestHelper helper) {
        FakePlayer player = player(helper);
        for (int i = 0; i < player.getInventory().items.size(); i++) {
            player.getInventory().items.set(i, new ItemStack(Items.DIRT, 64));
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith());
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
        player.setItemSlot(EquipmentSlot.FEET, new ItemStack(Items.IRON_BOOTS));

        helper.assertTrue(!SuitManager.deploy(player, InteractionHand.MAIN_HAND), "se desplego sin hueco");
        helper.assertTrue(player.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET), "se perdio el casco");
        helper.assertTrue(player.getMainHandItem().is(ModItems.SUIT_CASE.get()), "se perdio el maletin");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitIsOneSet(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith());
        SuitManager.deploy(player, InteractionHand.MAIN_HAND);

        player.getInventory().items.set(5, player.getItemBySlot(EquipmentSlot.LEGS).copy());
        player.setItemSlot(EquipmentSlot.LEGS, new ItemStack(Items.GOLDEN_LEGGINGS));
        SuitManager.tick(player);

        helper.assertTrue(player.getItemBySlot(EquipmentSlot.LEGS).is(ModItems.SUIT_LEGGINGS.get()), "falta pieza");
        helper.assertTrue(!hasItem(player, new ItemStack(ModItems.SUIT_LEGGINGS.get())), "pieza duplicada");
        helper.assertTrue(hasItem(player, new ItemStack(Items.GOLDEN_LEGGINGS)), "se perdio la armadura");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void brokenSuitFolds(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith());
        SuitManager.deploy(player, InteractionHand.MAIN_HAND);
        SuitManager.wear(player, 1000);

        helper.assertTrue(SuitManager.gear(player).suit() == null, "el traje no se replego");
        ItemStack broken = player.getInventory().items.stream()
                .filter(stack -> stack.is(ModItems.SUIT_CASE.get())).findFirst().orElse(ItemStack.EMPTY);
        helper.assertTrue(!broken.isEmpty() && SuitCaseItem.data(broken).integrity() == 0, "maletin incorrecto");
        SuitManager.gear(player).setArtifact(broken);
        helper.assertTrue(!SuitManager.deploy(player, null), "un traje roto se desplego");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void suitFlies(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith());
        SuitManager.deploy(player, InteractionHand.MAIN_HAND);
        SuitManager.tick(player);
        helper.assertTrue(player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) > 0, "sin vuelo");
        SuitManager.retract(player);
        helper.assertTrue(player.getAttributeValue(NeoForgeMod.CREATIVE_FLIGHT) == 0, "sigue volando");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void braceletHurts(GameTestHelper helper) {
        FakePlayer player = player(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 4));
        // Apunta al centro del cerdo
        Vec3 delta = pig.getBoundingBox().getCenter().subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
        player.moveTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        player.setYHeadRot(yaw);

        ItemStack bracelet = new ItemStack(ModItems.ARC_BRACELET.get());
        player.setItemInHand(InteractionHand.MAIN_HAND, bracelet);
        float before = pig.getHealth();
        SuitManager.fire(player);
        helper.assertTrue(pig.getHealth() < before, "el rayo no hizo dano");
        helper.assertTrue(ArcBraceletItem.charge(bracelet) == ArcBraceletItem.MAX_CHARGE - ArcBraceletItem.SHOT_COST,
                "no gasto carga");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void heavyBombExplodes(GameTestHelper helper) {
        FakePlayer player = player(helper);
        Pig pig = helper.spawnWithNoFreeWill(EntityType.PIG, new BlockPos(1, 2, 4));
        Vec3 delta = pig.getBoundingBox().getCenter().subtract(player.getEyePosition());
        float yaw = (float) Math.toDegrees(Math.atan2(-delta.x, delta.z));
        float pitch = (float) -Math.toDegrees(Math.atan2(delta.y, Math.hypot(delta.x, delta.z)));
        player.moveTo(player.getX(), player.getY(), player.getZ(), yaw, pitch);
        player.setYHeadRot(yaw);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith(SuitModule.HEAVY_BLASTER));
        SuitManager.deploy(player, InteractionHand.MAIN_HAND);
        float before = pig.getHealth();
        SuitManager.fire(player);
        helper.assertTrue(pig.getHealth() == before, "la bomba no deberia hacer dano al cargar");
        for (int i = 0; i < 30; i++) {
            SuitManager.tick(player);
        }
        helper.succeedWhen(() -> helper.assertTrue(pig.getHealth() < before, "la bomba no exploto"));
    }

    @GameTest(template = "empty")
    public static void augmentsUseEnergy(GameTestHelper helper) {
        FakePlayer player = player(helper);
        player.setItemInHand(InteractionHand.MAIN_HAND, caseWith(SuitModule.BLASTER, SuitModule.CHEST_BEAM));
        helper.assertTrue(SuitManager.deploy(player, InteractionHand.MAIN_HAND), "no se desplego");
        int full = SuitManager.gear(player).suit().energy();
        SuitManager.fire(player);
        int afterShot = SuitManager.gear(player).suit().energy();
        helper.assertTrue(afterShot < full, "el blaster no gasta energia");

        SuitManager.gear(player).setSuitUp(-1);
        SuitManager.fireChestBeam(player);
        for (int i = 0; i < 20; i++) {
            SuitManager.tick(player);
        }
        helper.assertTrue(SuitManager.gear(player).suit().energy() < afterShot, "el rayo no gasta energia");
        SuitManager.retract(player);
        helper.assertTrue(SuitManager.gear(player).beam() < 0, "el rayo sigue");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void gearIsSaved(GameTestHelper helper) {
        FakePlayer player = player(helper);
        PlayerGear gear = SuitManager.gear(player);
        gear.setArtifact(caseWith(SuitModule.BATTERY));
        gear.setSuit(SuitData.createDefault().withColor(-1, 2, 0xABCDEF));

        PlayerGear copy = new PlayerGear();
        copy.deserializeNBT(helper.getLevel().registryAccess(),
                gear.serializeNBT(helper.getLevel().registryAccess()));
        helper.assertTrue(gear.suit().equals(copy.suit()), "traje distinto");
        helper.assertTrue(ItemStack.isSameItemSameComponents(gear.artifact(), copy.artifact()), "artefacto distinto");

        FriendlyByteBuf buffer = new FriendlyByteBuf(Unpooled.buffer());
        SuitData.STREAM_CODEC.encode(buffer, gear.suit());
        helper.assertTrue(SuitData.STREAM_CODEC.decode(buffer).equals(gear.suit()), "codec de red");
        helper.succeed();
    }

    @GameTest(template = "empty")
    public static void recipesLoad(GameTestHelper helper) {
        List<String> recipes = List.of("suit_case", "arc_bracelet", "repair_table",
                "visor_module", "plating_module", "battery_module", "stealth_drone_module",
                "blaster_module", "heavy_blaster_module", "chest_beam_module", "thruster_module", "mega_thruster_module");
        for (String name : recipes) {
            helper.assertTrue(helper.getLevel().getRecipeManager().byKey(IronMod.id(name)).isPresent(),
                    "falta la receta " + name);
        }
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 300)
    public static void repairTableUsesRotation(GameTestHelper helper) {
        BlockPos table = new BlockPos(2, 2, 2);
        helper.setBlock(table, ModBlocks.REPAIR_TABLE.get().defaultBlockState()
                .setValue(BlockStateProperties.HORIZONTAL_FACING, Direction.NORTH));
        BlockState motor = BuiltInRegistries.BLOCK
                .get(ResourceLocation.fromNamespaceAndPath("create", "creative_motor"))
                .defaultBlockState()
                .setValue(BlockStateProperties.FACING, Direction.EAST);
        helper.setBlock(table.west(), motor);

        RepairTableBlockEntity entity = helper.getBlockEntity(table);
        entity.setStored(SuitCaseItem.create(SuitData.createDefault().withIntegrity(10).withEnergy(0)));
        helper.succeedWhen(() -> {
            SuitData data = SuitCaseItem.data(entity.stored());
            helper.assertTrue(data.integrity() > 10 && data.energy() > 0, "la mesa no repara");
        });
    }
}
