package com.hades.sword.zeus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRenderer;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;

public class ThrownZeusRenderer extends EntityRenderer<ThrownZeusSword> {
    public ThrownZeusRenderer(EntityRendererProvider.Context ctx) { super(ctx); }

    @Override
    public void render(ThrownZeusSword e, float entityYaw, float partial, PoseStack pose, MultiBufferSource buffers, int light) {
        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(Mth.lerp(partial, e.yRotO, e.getYRot()) - 90F));
        pose.mulPose(Axis.ZP.rotationDegrees(Mth.lerp(partial, e.xRotO, e.getXRot()) - 90F));
        Minecraft.getInstance().getItemRenderer().renderStatic(e.getPickupItemStackOrigin(), ItemDisplayContext.NONE,
                light, OverlayTexture.NO_OVERLAY, pose, buffers, e.level(), e.getId());
        pose.popPose();
        super.render(e, entityYaw, partial, pose, buffers, light);
    }

    @Override
    public ResourceLocation getTextureLocation(ThrownZeusSword e) { return InventoryMenu.BLOCK_ATLAS; }
}
