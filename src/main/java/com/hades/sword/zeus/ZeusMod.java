package com.hades.sword.zeus;

import net.minecraft.core.registries.Registries;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

@Mod(ZeusMod.ID)
public class ZeusMod {
    public static final String ID = "hadessword";
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ID);
    private static final DeferredRegister<EntityType<?>> ENTITIES = DeferredRegister.create(Registries.ENTITY_TYPE, ID);

    public static final DeferredItem<ZeusSwordItem> SWORD = ITEMS.register("zeus_sword", ZeusSwordItem::new);
    public static final DeferredHolder<EntityType<?>, EntityType<ThrownZeusSword>> THROWN = ENTITIES.register("zeus_sword",
            () -> EntityType.Builder.<ThrownZeusSword>of(ThrownZeusSword::new, MobCategory.MISC)
                    .sized(0.5F, 0.5F).clientTrackingRange(4).updateInterval(20).build("zeus_sword"));

    public ZeusMod(IEventBus bus) {
        ITEMS.register(bus);
        ENTITIES.register(bus);
        bus.addListener((BuildCreativeModeTabContentsEvent e) -> {
            if (e.getTabKey() == CreativeModeTabs.COMBAT) e.accept(SWORD.get());
        });
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Post e) -> ZeusSwordItem.tickChannel(e.getEntity()));
    }
}
