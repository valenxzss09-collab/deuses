package com.hades.sword.zeus;

import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;

@Mod(value = ZeusMod.ID, dist = Dist.CLIENT)
public class ZeusClient {
    static final ModelResourceLocation BASE = ModelResourceLocation.standalone(
            ResourceLocation.fromNamespaceAndPath(ZeusMod.ID, "item/zeus_sword_base"));

    public ZeusClient(IEventBus bus) {
        bus.addListener((ModelEvent.RegisterAdditional e) -> e.register(BASE));
        bus.addListener((EntityRenderersEvent.RegisterRenderers e) ->
                e.registerEntityRenderer(ZeusMod.THROWN.get(), ThrownZeusRenderer::new));
        bus.addListener((RegisterClientExtensionsEvent e) -> e.registerItem(new IClientItemExtensions() {
            private ZeusItemRenderer renderer;
            @Override
            public ZeusItemRenderer getCustomRenderer() {
                if (renderer == null) renderer = new ZeusItemRenderer();
                return renderer;
            }
            @Override
            public HumanoidModel.ArmPose getArmPose(LivingEntity entity, InteractionHand hand, ItemStack stack) {
                return ZeusSwordItem.channeling(stack, entity.level()) ? HumanoidModel.ArmPose.THROW_SPEAR : null;
            }
        }, ZeusMod.SWORD.get()));

        Cutscene.register();
    }
}
