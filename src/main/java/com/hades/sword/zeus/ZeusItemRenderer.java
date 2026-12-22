package com.hades.sword.zeus;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BlockEntityWithoutLevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.block.model.BakedQuad;
import net.minecraft.client.resources.model.BakedModel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;

public class ZeusItemRenderer extends BlockEntityWithoutLevelRenderer {
    public ZeusItemRenderer() {
        super(Minecraft.getInstance().getBlockEntityRenderDispatcher(), Minecraft.getInstance().getEntityModels());
    }

    @Override
    public void renderByItem(ItemStack stack, ItemDisplayContext ctx, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft mc = Minecraft.getInstance();
        boolean channel = mc.level != null && ZeusSwordItem.channeling(stack, mc.level);
        boolean power = channel || mc.level != null && ZeusSwordItem.charged(stack, mc.level);
        BakedModel model = mc.getModelManager().getModel(ZeusClient.BASE);

        pose.pushPose();
        // braco erguido: aponta a lamina para o ceu
        if (channel && (ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND || ctx == ItemDisplayContext.THIRD_PERSON_LEFT_HAND)) {
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.mulPose(Axis.ZP.rotationDegrees(ctx == ItemDisplayContext.THIRD_PERSON_RIGHT_HAND ? -90 : 90));
            pose.translate(-0.5F, -0.5F, -0.5F);
        }
        draw(model, pose, buffers.getBuffer(RenderType.entityCutout(InventoryMenu.BLOCK_ATLAS)), 1F, 1F, 1F, 1F, light, overlay);

        if (power) {
            float t = (System.currentTimeMillis() % 100000L) / 1000F;
            float pulse = 0.5F + 0.5F * (float) Math.sin(t * 8);
            pose.pushPose();
            pose.translate(0.5F, 0.5F, 0.5F);
            pose.scale(1.12F + 0.05F * pulse, 1.02F, 1.4F);
            pose.translate(-0.5F, -0.5F, -0.5F);
            draw(model, pose, buffers.getBuffer(RenderType.entityTranslucentEmissive(InventoryMenu.BLOCK_ATLAS)),
                    1F, 0.9F, 0.15F, 0.25F + 0.2F * pulse, LightTexture.FULL_BRIGHT, overlay);
            pose.popPose();
            if (ctx != ItemDisplayContext.GUI) arcs(pose.last().pose(), buffers.getBuffer(RenderType.lightning()), channel ? 7 : 3);
        }
        pose.popPose();
    }

    private static void draw(BakedModel model, PoseStack pose, VertexConsumer out,
                             float r, float g, float b, float a, int light, int overlay) {
        for (BakedQuad q : model.getQuads(null, null, RandomSource.create(42)))
            out.putBulkData(pose.last(), q, r, g, b, a, light, overlay);
    }

    /** Raiozinhos em ziguezague que mudam varias vezes por segundo. */
    private static void arcs(Matrix4f m, VertexConsumer out, int count) {
        RandomSource rand = RandomSource.create(System.currentTimeMillis() / 70);
        for (int i = 0; i < count; i++) {
            float x = 0.5F, y = -0.7F + rand.nextFloat() * 2.2F, z = 0.5F;
            for (int j = 0; j < 4; j++) {
                float nx = x + (rand.nextFloat() - 0.5F) * 0.5F;
                float ny = y + (rand.nextFloat() - 0.3F) * 0.3F;
                float nz = z + (rand.nextFloat() - 0.5F) * 0.3F;
                quad(m, out, x, y, z, nx, ny, nz, 0.012F, 0F);
                quad(m, out, x, y, z, nx, ny, nz, 0F, 0.012F);
                x = nx; y = ny; z = nz;
            }
        }
    }

    private static void quad(Matrix4f m, VertexConsumer out, float x, float y, float z,
                             float nx, float ny, float nz, float wx, float wz) {
        float[][] v = {{x - wx, y, z - wz}, {x + wx, y, z + wz}, {nx + wx, ny, nz + wz}, {nx - wx, ny, nz - wz}};
        for (int i = 0; i < 4; i++) out.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(255, 230, 90, 220);
        for (int i = 3; i >= 0; i--) out.addVertex(m, v[i][0], v[i][1], v[i][2]).setColor(255, 230, 90, 220);
    }
}
