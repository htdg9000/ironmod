package com.htdg9000.ironmod.mixin;

import com.htdg9000.ironmod.client.AimArm;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Levanta el brazo que dispara despues de que vainilla haya colocado el muneco. */
@Mixin(HumanoidModel.class)
public abstract class HumanoidModelMixin {
    @Inject(method = "setupAnim(Lnet/minecraft/world/entity/LivingEntity;FFFFF)V", at = @At("TAIL"))
    private void ironmod$aim(LivingEntity entity, float limbSwing, float limbSwingAmount, float ageInTicks,
                             float headYaw, float headPitch, CallbackInfo info) {
        AimArm.pose((HumanoidModel<?>) (Object) this, entity, headYaw, headPitch, ageInTicks);
    }
}
