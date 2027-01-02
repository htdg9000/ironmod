package com.htdg9000.ironmod.registry;

import com.htdg9000.ironmod.IronMod;
import com.htdg9000.ironmod.entity.SpyDrone;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModEntities {
    public static final DeferredRegister<EntityType<?>> TYPES =
            DeferredRegister.create(Registries.ENTITY_TYPE, IronMod.MODID);

    public static final DeferredHolder<EntityType<?>, EntityType<SpyDrone>> SPY_DRONE =
            TYPES.register("spy_drone", () -> EntityType.Builder.<SpyDrone>of(SpyDrone::new, MobCategory.MISC)
                    .sized(0.5F, 0.3F)
                    .eyeHeight(0.18F)
                    .clientTrackingRange(8)
                    .updateInterval(1)
                    .noSave()
                    .noSummon()
                    .build("spy_drone"));

    private ModEntities() {
    }
}
