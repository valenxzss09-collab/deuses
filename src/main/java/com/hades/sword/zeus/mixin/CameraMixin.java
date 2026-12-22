package com.hades.sword.zeus.mixin;

import com.hades.sword.zeus.Cutscene;
import net.minecraft.client.Camera;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Camera.class)
public abstract class CameraMixin {
    @Shadow private boolean detached;
    @Shadow protected abstract void setPosition(Vec3 pos);
    @Shadow protected abstract void setRotation(float yRot, float xRot);

    @Inject(method = "setup", at = @At("TAIL"))
    private void zeus$cutscene(BlockGetter level, Entity entity, boolean thirdPerson, boolean mirrored,
                               float partial, CallbackInfo ci) {
        Cutscene.Shot shot = Cutscene.shot(partial);
        if (shot == null) return;
        detached = true; // mostra o corpo do player
        setRotation(shot.yaw(), shot.pitch());
        setPosition(shot.pos());
    }
}
