package com.htdg9000.ironmod.test;

import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import com.simibubi.create.AllBlocks;
import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.block.RepairTableBlockEntity;
import com.htdg9000.ironmod.block.SuitCaseBlockEntity;
import com.htdg9000.ironmod.client.GearScreen;
import com.htdg9000.ironmod.client.SuitStationScreen;
import com.htdg9000.ironmod.item.SuitCaseItem;
import com.htdg9000.ironmod.network.ActionPayload;
import com.htdg9000.ironmod.network.ClientGearState;
import com.htdg9000.ironmod.registry.ModBlocks;
import com.htdg9000.ironmod.registry.ModItems;
import com.htdg9000.ironmod.suit.SuitData;
import com.htdg9000.ironmod.suit.SuitManager;
import com.htdg9000.ironmod.suit.SuitModule;
import com.mojang.logging.LogUtils;
import net.createmod.ponder.foundation.PonderScene;
import net.createmod.ponder.foundation.ui.PonderUI;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Difficulty;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import org.slf4j.Logger;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

/**
 * Recorre el juego solo (./gradlew runClientSmoke): crea un mundo, se pone el traje, abre las
 * pantallas y reproduce los ponders. Escribe "SMOKE OK" si nada falla.
 */
@EventBusSubscriber(modid = IronMod.MODID, value = Dist.CLIENT)
public final class ClientSmokeTest {
    private static final Logger LOGGER = LogUtils.getLogger();
    private static final boolean ENABLED = Boolean.getBoolean("ironmod.smoke");

    /** Un paso: hace algo y espera a que se cumpla la condicion. */
    private record Step(String name, Runnable action, BooleanSupplier done, int minTicks, int maxTicks) {
    }

    private static final Queue<Step> STEPS = new ArrayDeque<>();
    private static Step current;
    private static int ticks;
    private static boolean finished;
    private static BlockPos station;

    @SubscribeEvent
    public static void onTick(ClientTickEvent.Post event) {
        if (!ENABLED || finished) {
            return;
        }
        try {
            if (STEPS.isEmpty() && current == null) {
                plan(Minecraft.getInstance());
            }
            if (current == null) {
                current = STEPS.poll();
                ticks = 0;
                LOGGER.info("SMOKE paso: {}", current.name());
                current.action().run();
            }
            ticks++;
            if (ticks >= current.minTicks() && current.done().getAsBoolean()) {
                current = null;
            } else if (ticks > current.maxTicks()) {
                throw new IllegalStateException("tiempo agotado en '" + current.name() + "', pantalla: "
                        + Minecraft.getInstance().screen);
            }
        } catch (Throwable error) {
            LOGGER.error("SMOKE FALLO", error);
            Runtime.getRuntime().halt(1);
        }
    }

    private static void step(String name, Runnable action, BooleanSupplier done, int minTicks, int maxTicks) {
        STEPS.add(new Step(name, action, done, minTicks, maxTicks));
    }

    private static void pause(String name, int time, Runnable action) {
        step(name, action, () -> true, time, time + 1);
    }

    private static void look(Minecraft mc, CameraType camera, float yaw, float pitch) {
        mc.options.setCameraType(camera);
        mc.player.setYRot(yaw);
        mc.player.setXRot(pitch);
        mc.player.setYHeadRot(yaw);
        mc.player.setYBodyRot(yaw);
    }

    /** Prepara la vista, espera y guarda una captura en run/smoke/screenshots. */
    private static void photo(Minecraft mc, String name, int wait, Runnable setup) {
        pause("preparar " + name, wait, () -> {
            // El editor necesita la interfaz; las fotos del mundo se hacen sin ella
            mc.options.hideGui = !name.startsWith("editor") && !name.startsWith("blaster") && !name.equals("maletin_suelo");
            setup.run();
        });
        pause("captura " + name, 10, () -> Screenshot.grab(mc.gameDirectory, name + ".png",
                mc.getMainRenderTarget(), message -> { }));
    }

    private static void check(boolean condition, String message) {
        if (!condition) {
            throw new IllegalStateException(message);
        }
    }

    private static void onServer(Consumer<ServerPlayer> action) {
        MinecraftServer server = Minecraft.getInstance().getSingleplayerServer();
        server.execute(() -> {
            try {
                action.accept(server.getPlayerList().getPlayers().get(0));
            } catch (Throwable error) {
                LOGGER.error("SMOKE FALLO en el servidor", error);
                Runtime.getRuntime().halt(1);
            }
        });
    }

    private static void plan(Minecraft mc) {
        step("menu principal", () -> { },
                () -> mc.screen instanceof TitleScreen && mc.getOverlay() == null, 40, 4000);
        step("crear mundo", () -> mc.createWorldOpenFlows().createFreshLevel("smoke",
                        new LevelSettings("smoke", GameType.SURVIVAL, false, Difficulty.PEACEFUL, true,
                                new GameRules(), WorldDataConfiguration.DEFAULT),
                        new WorldOptions(0L, false, false),
                        access -> access.registryOrThrow(Registries.WORLD_PRESET)
                                .getHolderOrThrow(WorldPresets.FLAT).value().createWorldDimensions(),
                        mc.screen),
                () -> mc.player != null && mc.screen == null && mc.getOverlay() == null, 100, 4000);

        pause("ponerse el traje", 60, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(List.of("", "", "", "", ""));
            for (SuitModule module : List.of(SuitModule.VISOR, SuitModule.PLATING, SuitModule.STEALTH_DRONE,
                    SuitModule.HEAVY_BLASTER, SuitModule.MEGA_THRUSTER)) {
                modules.set(module.slot().ordinal(), module.key());
            }
            ServerLevel level = player.serverLevel();
            station = player.blockPosition().relative(Direction.SOUTH, 3);
            BlockPos table = station.east(2);
            level.setBlockAndUpdate(table, ModBlocks.REPAIR_TABLE.get().defaultBlockState());
            ((RepairTableBlockEntity) level.getBlockEntity(table))
                    .setStored(SuitCaseItem.create(SuitData.createDefault()));
            BlockPos placed = station.west(2);
            level.setBlockAndUpdate(placed, ModBlocks.SUIT_CASE.get().defaultBlockState());
            ((SuitCaseBlockEntity) level.getBlockEntity(placed))
                    .setStored(SuitCaseItem.create(SuitData.createDefault()));
            player.setItemInHand(InteractionHand.MAIN_HAND,
                    SuitCaseItem.create(SuitData.createDefault().withModules(modules)));
            check(SuitManager.deploy(player, InteractionHand.MAIN_HAND), "no se desplego");
        }));
        pause("comprobar traje en el cliente", 20, () -> {
            check(mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SUIT_CHESTPLATE.get()), "sin pechera");
            check(ClientGearState.get(mc.player.getId()) != null, "no llego el estado del traje");
        });
        pause("vista por detras", 60, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
        pause("vista de frente", 60, () -> mc.options.setCameraType(CameraType.THIRD_PERSON_FRONT));
        photo(mc, "blaster_traje", 30, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 45, 10));
        photo(mc, "blaster_primera_persona", 30, () -> look(mc, CameraType.FIRST_PERSON, 0, 5));
        pause("blaster en la mano", 20, () -> onServer(player -> player.setItemInHand(InteractionHand.MAIN_HAND,
                new net.minecraft.world.item.ItemStack(ModItems.MODULES.get(SuitModule.HEAVY_BLASTER).get()))));
        photo(mc, "blaster_objeto", 30, () -> { });
        photo(mc, "blaster_objeto_fuera", 30, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 45, 10));
        pause("mano vacia", 10, () -> onServer(player -> player.setItemInHand(InteractionHand.MAIN_HAND,
                net.minecraft.world.item.ItemStack.EMPTY)));
        pause("blaster normal", 20, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
            modules.set(SuitModule.BLASTER.slot().ordinal(), SuitModule.BLASTER.key());
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
        }));
        pause("apuntar", 20, () -> look(mc, CameraType.FIRST_PERSON, 0, 3));
        photo(mc, "blaster_tiro_normal", 3, () -> onServer(SuitManager::fire));
        pause("tras el disparo", 30, () -> { });
        // El repulsor de serie, sin mejora en los brazos
        String[] arms = new String[1];
        pause("quitar blaster", 20, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
            arms[0] = modules.set(SuitModule.BLASTER.slot().ordinal(), "");
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
        }));
        photo(mc, "blaster_tiro_base", 2, () -> onServer(SuitManager::fire));
        pause("devolver blaster", 20, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
            modules.set(SuitModule.BLASTER.slot().ordinal(), arms[0]);
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
        }));
        photo(mc, "blaster_tercera_frente", 3, () -> {
            look(mc, CameraType.THIRD_PERSON_FRONT, 35, 5);
            onServer(SuitManager::fire);
        });
        pause("tras el tiro", 30, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 15));
        photo(mc, "blaster_tercera_espalda", 3, () -> onServer(SuitManager::fire));
        pause("primera persona otra vez", 30, () -> look(mc, CameraType.FIRST_PERSON, 0, 3));
        String[] fold = {"blaster_plegado", "blaster_desplegado"};
        pause("canones retraidos", 30, () -> {
            look(mc, CameraType.THIRD_PERSON_FRONT, 30, 5);
            onServer(player -> SuitManager.updateWornSuit(player,
                    SuitManager.gear(player).suit().withMode(SuitData.Device.CANNONS, SuitData.CANNON_AUTO)));
        });
        photo(mc, fold[0], 30, () -> { });
        photo(mc, fold[1], 6, () -> onServer(SuitManager::fire));
        pause("canones con tecla", 40, () -> {
            onServer(player -> SuitManager.updateWornSuit(player,
                    SuitManager.gear(player).suit().withMode(SuitData.Device.CANNONS, SuitData.CANNON_KEY)));
        });
        pause("pulsar la tecla de plegar", 20, () -> onServer(SuitManager::toggleDevices));
        pause("comprobar plegado", 10, () -> {
            check(com.htdg9000.ironmod.item.SuitCaseItem.data(mc.player.getItemBySlot(EquipmentSlot.CHEST))
                    .folded(SuitData.Device.CANNONS), "la tecla no plego los canones");
            onServer(player -> SuitManager.updateWornSuit(player,
                    SuitManager.gear(player).suit().withMode(SuitData.Device.CANNONS, SuitData.CANNON_OUT)));
        });
        pause("primera persona tras plegar", 20, () -> look(mc, CameraType.FIRST_PERSON, 0, 3));
        pause("blaster pesado", 30, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
            modules.set(SuitModule.HEAVY_BLASTER.slot().ordinal(), SuitModule.HEAVY_BLASTER.key());
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
        }));
        photo(mc, "blaster_tiro_pesado", 14, () -> onServer(SuitManager::fire));
        pause("antes de cargar en tercera", 60, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 15));
        photo(mc, "blaster_tercera_carga", 14, () -> onServer(SuitManager::fire));
        pause("tras la carga", 60, () -> look(mc, CameraType.FIRST_PERSON, 0, -6));
        photo(mc, "bomba_vuelo", 26, () -> onServer(SuitManager::fire));
        pause("tras el vuelo", 60, () -> look(mc, CameraType.FIRST_PERSON, 0, 9));
        photo(mc, "bomba_explosion", 30, () -> onServer(SuitManager::fire));
        pause("tras la explosion", 40, () -> look(mc, CameraType.FIRST_PERSON, 0, 3));
        pause("rayo del pecho", 100, () -> onServer(player -> {
            List<String> beam = new ArrayList<>(player.getData(com.htdg9000.ironmod.registry.ModContent.GEAR.get())
                    .suit().modules());
            beam.set(SuitModule.CHEST_BEAM.slot().ordinal(), SuitModule.CHEST_BEAM.key());
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(beam));
        }));
        pause("disparar el rayo", 26, () -> {
            look(mc, CameraType.FIRST_PERSON, 25, 5);
            onServer(SuitManager::fireChestBeam);
        });
        pause("captura rayo", 5, () -> Screenshot.grab(mc.gameDirectory, "rayo.png",
                mc.getMainRenderTarget(), message -> { }));
        pause("fin del rayo", 50, () -> { });
        pause("sigilo", 40, () -> onServer(SuitManager::toggleStealth));
        pause("sin sigilo", 20, () -> onServer(SuitManager::toggleStealth));
        pause("primera persona", 40, () -> mc.options.setCameraType(CameraType.FIRST_PERSON));
        pause("poner dron espia", 20, () -> onServer(player -> {
            List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
            modules.set(SuitModule.SPY_DRONE.slot().ordinal(), SuitModule.SPY_DRONE.key());
            SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
        }));
        photo(mc, "blaster_dron_hombro", 30, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 20, 5));
        pause("sacar el dron", 40, () -> {
            look(mc, CameraType.FIRST_PERSON, 0, 20);
            onServer(com.htdg9000.ironmod.suit.Drones::toggle);
        });
        double[] from = new double[2];
        pause("pilotar el dron", 30, () -> {
            check(mc.getCameraEntity() instanceof com.htdg9000.ironmod.entity.SpyDrone, "la camara no va al dron");
            from[0] = mc.getCameraEntity().getZ();
            from[1] = mc.player.getZ();
            mc.options.keyDown.setDown(true);
        });
        pause("comprobar el mando", 5, () -> {
            mc.options.keyDown.setDown(false);
            check(Math.abs(mc.getCameraEntity().getZ() - from[0]) > 1, "el dron no se mueve");
            check(Math.abs(mc.player.getZ() - from[1]) < 0.2, "se mueve el jugador");
        });
        photo(mc, "blaster_dron_vista", 20, () -> { });
        photo(mc, "blaster_dron_lejos", 30, () -> onServer(player ->
                SuitManager.gear(player).drone().setPos(player.position().add(0, 8, 32))));
        photo(mc, "blaster_dron_cerca", 30, () -> onServer(player ->
                SuitManager.gear(player).drone().setPos(player.position().add(0, 2, -5))));
        photo(mc, "blaster_dron_volviendo", 4, () -> {
            onServer(com.htdg9000.ironmod.suit.Drones::toggle);
        });
        pause("dron recogido", 60, () -> { });
        pause("comprobar camara", 5, () -> check(mc.getCameraEntity() == mc.player, "la camara no vuelve"));
        pause("guardar traje", 20, () -> onServer(SuitManager::retract));

        step("subir al portico", () -> onServer(player -> {
                    BlockPos gantry = station.south(4);
                    player.serverLevel().setBlockAndUpdate(gantry, ModBlocks.SUIT_GANTRY.get().defaultBlockState());
                    var level = player.serverLevel();
                    for (int x = -1; x <= 1; x += 2) {
                        level.setBlockAndUpdate(gantry.offset(x, 0, -1), ModBlocks.GANTRY_ARM.get().defaultBlockState());
                        level.setBlockAndUpdate(gantry.offset(x, 0, 1), ModBlocks.SMALL_ARM.get().defaultBlockState());
                    }
                    BlockPos cog = gantry.offset(0, 0, -1);
                    level.setBlockAndUpdate(cog.below(), AllBlocks.CREATIVE_MOTOR.getDefaultState()
                            .setValue(BlockStateProperties.FACING, Direction.UP));
                    level.setBlockAndUpdate(cog, AllBlocks.COGWHEEL.getDefaultState()
                            .setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
                    player.setItemInHand(InteractionHand.MAIN_HAND,
                            SuitCaseItem.create(SuitData.createDefault().withModules(List.of("visor", "", "", "blaster", "thruster", "spy_drone"))));
                    check(SuitManager.deploy(player, InteractionHand.MAIN_HAND), "no se desplego en el portico");
                    player.teleportTo(gantry.getX() + 0.5, gantry.getY() + 0.3, gantry.getZ() + 0.5);
                }),
                () -> mc.screen instanceof SuitStationScreen, 30, 600);
        photo(mc, "editor_modulos", 30, () -> { });
        photo(mc, "editor_canones", 20, () -> ((SuitStationScreen) mc.screen).showDevices());
        photo(mc, "editor_propulsores", 20, () -> ((SuitStationScreen) mc.screen)
                .showDevices(com.htdg9000.ironmod.suit.ModuleSlot.FEET));
        photo(mc, "editor_dron", 20, () -> ((SuitStationScreen) mc.screen)
                .showDevices(com.htdg9000.ironmod.suit.ModuleSlot.SHOULDERS));
        photo(mc, "editor_personalizar", 20, () -> ((SuitStationScreen) mc.screen).showTab(1));
        pause("pintar los aparatos", 20, () -> {
            SuitStationScreen screen = (SuitStationScreen) mc.screen;
            int id = screen.getMenu().containerId;
            int[] colors = {0xD6372E, 0x3C6FD1, 0x5E9B34};
            for (int i = 0; i < colors.length; i++) {
                PacketDistributor.sendToServer(new com.htdg9000.ironmod.network.ColorPayload(id,
                        SuitData.CANNON_PIECE + i, 0, colors[i]));
            }
        });
        photo(mc, "editor_aparatos", 20, () -> { });
        // Y el secundario de cada uno, sin tocar el del traje
        pause("pintar el secundario", 20, () -> {
            int id = ((SuitStationScreen) mc.screen).getMenu().containerId;
            int[] colors = {0x7FF0E6, 0xC052B0, 0xD6372E};
            for (int i = 0; i < colors.length; i++) {
                PacketDistributor.sendToServer(new com.htdg9000.ironmod.network.ColorPayload(id,
                        SuitData.CANNON_PIECE + i, 1, colors[i]));
            }
        });
        photo(mc, "editor_secundario", 20, () -> { });
        photo(mc, "editor_integridad", 20, () -> ((SuitStationScreen) mc.screen).showIntegrityHud());
        photo(mc, "editor_energia", 20, () -> ((SuitStationScreen) mc.screen).showEnergyHud());
        pause("cerrar portico", 10, () -> mc.player.closeContainer());
        photo(mc, "portico_frente", 60, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 0, 10));
        photo(mc, "portico_lado", 40, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 40, 20));
        photo(mc, "portico_espalda", 40, () -> look(mc, CameraType.THIRD_PERSON_BACK, -30, 20));
        pause("bajar del portico", 20, () -> onServer(player -> {
            BlockPos away = station.south(12);
            player.teleportTo(away.getX() + 0.5, away.getY(), away.getZ() + 0.5);
        }));
        photo(mc, "editor_hud_juego", 30, () -> {
            look(mc, CameraType.FIRST_PERSON, 0, 5);
            mc.options.hideGui = false;
        });
        photo(mc, "traje_frente", 50, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 0, 5));
        photo(mc, "traje_perfil", 30, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 55, 10));
        photo(mc, "traje_espalda", 30, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 10));
        // Los dos propulsores de las pantorrillas, puestos y como objeto
        for (SuitModule thruster : List.of(SuitModule.THRUSTER, SuitModule.MEGA_THRUSTER)) {
            pause("poner " + thruster.key(), 20, () -> onServer(player -> {
                List<String> modules = new ArrayList<>(SuitManager.gear(player).suit().modules());
                modules.set(thruster.slot().ordinal(), thruster.key());
                SuitManager.updateWornSuit(player, SuitManager.gear(player).suit().withModules(modules));
                player.setItemInHand(InteractionHand.MAIN_HAND,
                        new net.minecraft.world.item.ItemStack(ModItems.MODULES.get(thruster).get()));
            }));
            photo(mc, "blaster_" + thruster.key() + "_espalda", 30, () -> look(mc, CameraType.THIRD_PERSON_BACK, 25, 10));
            photo(mc, "blaster_" + thruster.key() + "_perfil", 20, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 100, 5));
        }
        pause("mano libre", 10, () -> onServer(player -> player.setItemInHand(InteractionHand.MAIN_HAND,
                net.minecraft.world.item.ItemStack.EMPTY)));
        // Propulsores guardados en el suelo: solo salen al volar
        pause("guardar propulsores", 20, () -> onServer(player -> SuitManager.updateWornSuit(player,
                SuitManager.gear(player).suit().withMode(SuitData.Device.THRUSTERS, SuitData.CANNON_AUTO))));
        photo(mc, "blaster_propulsor_oculto", 30, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 10));
        // Vuelo: despegue, flotando y con el turbo
        pause("subir para volar", 10, () -> onServer(player -> {
            BlockPos high = station.south(12).above(30);
            player.teleportTo(player.serverLevel(), high.getX() + 0.5, high.getY(), high.getZ() + 0.5, 0F, 0F);
        }));
        pause("despegar", 30, () -> {
            mc.player.getAbilities().flying = true;
            mc.player.onUpdateAbilities();
        });
        photo(mc, "vuelo_quieto", 20, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 15));
        pause("turbo", 40, () -> {
            look(mc, CameraType.THIRD_PERSON_BACK, 0, 0);
            mc.options.keyUp.setDown(true);
            mc.options.keySprint.setDown(true);
        });
        pause("comprobar turbo", 1, () -> {
            double speed = Math.hypot(mc.player.getX() - mc.player.xo, mc.player.getZ() - mc.player.zo);
            check(mc.player.getAbilities().flying, "no vuela");
            check(speed > 0.9, "el turbo no acelera: " + speed);
        });
        photo(mc, "vuelo_turbo", 2, () -> look(mc, CameraType.THIRD_PERSON_BACK, 0, 12));
        photo(mc, "vuelo_frente", 4, () -> look(mc, CameraType.THIRD_PERSON_FRONT, 0, 8));
        photo(mc, "vuelo_primera", 4, () -> look(mc, CameraType.FIRST_PERSON, 0, 0));
        pause("aterrizar", 20, () -> {
            mc.options.keyUp.setDown(false);
            mc.options.keySprint.setDown(false);
            mc.player.getAbilities().flying = false;
            mc.player.onUpdateAbilities();
            onServer(player -> {
                BlockPos back = station.south(12);
                player.teleportTo(player.serverLevel(), back.getX() + 0.5, back.getY(), back.getZ() + 0.5, 0F, 0F);
            });
        });

        pause("guardar el traje", 20, () -> {
            look(mc, CameraType.FIRST_PERSON, 0, 0);
            onServer(SuitManager::retract);
        });
        photo(mc, "maletin_suelo", 60, () -> onServer(player -> {
            BlockPos placed = station.west(2);
            player.setItemInHand(InteractionHand.MAIN_HAND, SuitCaseItem.create(SuitData.createDefault()));
            player.teleportTo(player.serverLevel(), placed.getX() + 0.9, placed.getY(), placed.getZ() - 0.9,
                    30F, 42F);
        }));

        // La secuencia de puesta: pisar el maletin abierto y fotografiar cada fase
        pause("pisar el maletin", 2, () -> {
            look(mc, CameraType.THIRD_PERSON_FRONT, 0, -22);
            mc.options.hideGui = true;
            onServer(player -> {
                player.getInventory().clearContent();
                BlockPos placed = station.west(2);
                player.teleportTo(player.serverLevel(), placed.getX() + 0.5, placed.getY(), placed.getZ() + 0.5,
                        0F, -22F);
            });
        });
        int[] waits = {12, 14, 18, 14, 14, 22};
        for (int i = 0; i < waits.length; i++) {
            String name = "puesta_" + (i + 1);
            pause(name, waits[i], () -> { });
            pause("captura " + name, 1, () -> Screenshot.grab(mc.gameDirectory, name + ".png",
                    mc.getMainRenderTarget(), message -> { }));
        }
        pause("comprobar puesta", 20, () -> {
            check(mc.player.getItemBySlot(EquipmentSlot.CHEST).is(ModItems.SUIT_CHESTPLATE.get()),
                    "no se puso al pisar el maletin");
            onServer(SuitManager::retract);
        });

        step("abrir ranura de artefacto",
                () -> PacketDistributor.sendToServer(new ActionPayload(ActionPayload.Action.OPEN_GEAR)),
                () -> mc.screen instanceof GearScreen, 20, 400);
        pause("cerrar ranura", 20, () -> mc.player.closeContainer());
        pause("inventario con boton", 30, () -> mc.setScreen(new InventoryScreen(mc.player)));
        pause("cerrar inventario", 10, () -> mc.setScreen(null));

        for (String id : List.of("suit_case", "repair_table")) {
            ResourceLocation item = IronMod.id(id);
            step("ponder " + id, () -> {
                        mc.setScreen(PonderUI.of(item));
                        PonderScene scene = ((PonderUI) mc.screen).getActiveScene();
                        check(IronMod.MODID.equals(scene.getId().getNamespace()), "escena inesperada " + scene.getId());
                    },
                    () -> ((PonderUI) mc.screen).getActiveScene().isFinished(), 40, 2400);
            pause("cerrar ponder " + id, 10, () -> mc.setScreen(null));
        }
        pause("fin", 40, () -> {
            LOGGER.info("SMOKE OK");
            finished = true;
            mc.stop();
        });
    }

    private ClientSmokeTest() {
    }
}
