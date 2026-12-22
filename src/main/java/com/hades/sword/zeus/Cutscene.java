package com.hades.sword.zeus;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.CameraType;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.common.NeoForge;

/** Cutscene: espaco -> nuvens -> player -> ceu -> raios. Nao da pra pular. */
public final class Cutscene {
    private static boolean active;
    private static int age, slot;
    private static long lastEnd;
    private static float yaw, oldPitch;
    private static CameraType oldCamera;

    static void register() {
        NeoForge.EVENT_BUS.addListener(Cutscene::preTick);
        NeoForge.EVENT_BUS.addListener(Cutscene::tick);
        NeoForge.EVENT_BUS.addListener((ScreenEvent.Opening e) -> {
            if (active && e.getNewScreen() != null && !(e.getNewScreen() instanceof DeathScreen)) e.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.InteractionKeyMappingTriggered e) -> {
            if (active) { e.setSwingHand(false); e.setCanceled(true); }
        });
        NeoForge.EVENT_BUS.addListener((InputEvent.MouseScrollingEvent e) -> { if (active) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((MovementInputUpdateEvent e) -> {
            if (!active) return;
            var in = e.getInput();
            in.leftImpulse = 0; in.forwardImpulse = 0;
            in.up = in.down = in.left = in.right = in.jumping = in.shiftKeyDown = false;
        });
        NeoForge.EVENT_BUS.addListener((RenderGuiLayerEvent.Pre e) -> { if (active) e.setCanceled(true); });
        NeoForge.EVENT_BUS.addListener((RenderGuiEvent.Post e) -> { if (active) overlay(e.getGuiGraphics(),
                age + e.getPartialTick().getGameTimeDeltaPartialTick(false)); });
        NeoForge.EVENT_BUS.addListener((ViewportEvent.ComputeCameraAngles e) -> {
            float a = age + (float) e.getPartialTick();
            if (active && a > 180) e.setRoll(Mth.sin(a * 2.7F) * (a > 224 ? 3F : 1F));
        });
    }

    private static void preTick(ClientTickEvent.Pre e) {
        if (!active) return;
        var o = Minecraft.getInstance().options;
        for (var key : new net.minecraft.client.KeyMapping[]{o.keyDrop, o.keyInventory, o.keySwapOffhand,
                o.keyTogglePerspective, o.keyChat, o.keyCommand, o.keyAdvancements})
            while (key.consumeClick()) {}
        for (var key : o.keyHotbarSlots) while (key.consumeClick()) {}
    }

    private static void tick(ClientTickEvent.Post e) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (p == null || mc.level == null || !p.isAlive()) { stop(mc); return; }
        if (!active) {
            for (InteractionHand hand : InteractionHand.values()) {
                ItemStack s = p.getItemInHand(hand);
                if (!(s.getItem() instanceof ZeusSwordItem) || !ZeusSwordItem.channeling(s, mc.level)) continue;
                long end = ZeusSwordItem.time(s, ZeusSwordItem.CHANNEL_END);
                if (end == lastEnd) continue;
                lastEnd = end;
                active = true;
                age = 0;
                slot = p.getInventory().selected;
                yaw = p.getYRot();
                oldPitch = p.getXRot();
                oldCamera = mc.options.getCameraType();
                if (mc.screen != null) mc.setScreen(null);
            }
            return;
        }
        if (mc.isPaused()) return;
        if (++age >= ZeusSwordItem.CHANNEL) { stop(mc); return; }
        mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        p.getInventory().selected = slot;
        p.setYRot(yaw);
        p.setXRot(0);
        p.setYHeadRot(yaw);
        p.yBodyRot = yaw;
    }

    private static void stop(Minecraft mc) {
        if (!active) return;
        active = false;
        mc.options.setCameraType(oldCamera);
        if (mc.player != null) mc.player.setXRot(oldPitch);
    }

    public record Shot(Vec3 pos, float yaw, float pitch) {}

    /** Posicao e direcao da camera; null fora da cutscene. */
    public static Shot shot(float partial) {
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer p = mc.player;
        if (!active || p == null || mc.level == null) return null;
        float a = age + partial;
        Vec3 head = p.getPosition(partial).add(0, 1.5, 0);
        Vec3 front = Vec3.directionFromRotation(0, yaw);
        Vec3 high = head.add(front.scale(25)).add(0, 90, 0);
        Vec3 near = head.add(front.scale(4.5)).add(0, 0.3, 0);
        Vec3 low = head.add(front.scale(6)).add(0, -0.9, 0);
        Vec3 pos, look = head;
        if (a < 90) {
            pos = high;
        } else if (a < 140) {
            pos = high.lerp(near, ease((a - 90) / 50));
        } else if (a < 185) {
            // olha para as nuvens e volta
            pos = near.lerp(low, ease((a - 140) / 25));
            float up = a < 170 ? ease((a - 140) / 20) : 1 - ease((a - 170) / 15);
            look = head.lerp(pos.add(front.scale(-4)).add(0, 14, 0), up);
        } else {
            pos = low.add(front.scale(ease((a - 185) / 55) * 2.5));
            look = head.add(0, 1, 0);
        }
        if (a >= 140) { // nao atravessa paredes
            HitResult hit = mc.level.clip(new ClipContext(head, pos, ClipContext.Block.VISUAL, ClipContext.Fluid.NONE, p));
            if (hit.getType() != HitResult.Type.MISS) pos = head.lerp(hit.getLocation(), 0.85);
        }
        Vec3 d = look.subtract(pos);
        float camYaw = (float) (Mth.atan2(-d.x, d.z) * Mth.RAD_TO_DEG);
        float camPitch = (float) (-Mth.atan2(d.y, d.horizontalDistance()) * Mth.RAD_TO_DEG);
        return new Shot(pos, camYaw, camPitch);
    }

    private static float ease(float t) {
        t = Mth.clamp(t, 0, 1);
        return t * t * (3 - 2 * t);
    }

    private static void overlay(GuiGraphics g, float a) {
        int w = g.guiWidth(), h = g.guiHeight();
        float space = 1 - ease((a - 70) / 25); // some enquanto as nuvens cobrem a tela
        if (space > 0) {
            int big = Math.max(w, h);
            int zoom = (int) (big * (1.05F + a * 0.003F));
            image(g, "space", w / 2F, h / 2F, zoom, space);
            image(g, "saturn", w * 0.18F - a * 0.6F, h * 0.28F - a * 0.3F, h * (0.45F + a * 0.004F), space);
            image(g, "mars", w * 0.85F + a * 0.7F, h * 0.22F - a * 0.2F, h * (0.16F + a * 0.002F), space);
            image(g, "moon", w * 0.8F + a * 1.2F, h * 0.75F + a * 0.5F, h * (0.12F + a * 0.003F), space);
            float t = Mth.clamp(a / 90, 0, 1);
            image(g, "earth", w / 2F, h * (0.62F - 0.12F * t), h * (0.25F + 3.2F * t * t * t), space);
        }
        if (a > 62 && a < 138) { // atravessando as nuvens
            float fog = Math.min(ease((a - 62) / 25), 1 - ease((a - 100) / 35));
            g.fill(0, 0, w, h, ((int) (fog * 235) << 24) | 0xDCE6F5);
            for (int i = 0; i < 26; i++) {
                float t = ((a - 62) / 30F + i * 0.137F) % 1F;
                float ang = i * 2.4F, r = t * t * Math.max(w, h) * 0.8F;
                image(g, "cloud", w / 2F + Mth.cos(ang) * r, h / 2F + Mth.sin(ang) * r,
                        h * (0.2F + t * 1.8F), fog * (1 - t * 0.5F));
            }
        }
        if (a > 150) { // ceu escurece e pisca nos raios
            int dark = (int) (ease((a - 150) / 25) * 70);
            g.fill(0, 0, w, h, (dark << 24) | 0x0A0A28);
            if (a > 182 && ((int) a - 182) % 6 < 1) g.fill(0, 0, w, h, 0x50FFF6C0);
        }
        float white = Math.max(0, 1 - Math.abs(a - 226) / 8); // clarao final
        if (white > 0) g.fill(0, 0, w, h, ((int) (white * 220) << 24) | 0xFFFBE0);
    }

    private static void image(GuiGraphics g, String name, float cx, float cy, float size, float alpha) {
        int s = (int) size;
        int tex = name.equals("space") ? 256 : 128;
        RenderSystem.enableBlend();
        g.setColor(1, 1, 1, Mth.clamp(alpha, 0, 1));
        g.blit(ResourceLocation.fromNamespaceAndPath(ZeusMod.ID, "textures/cutscene/" + name + ".png"),
                (int) cx - s / 2, (int) cy - s / 2, s, s, 0, 0, tex, tex, tex, tex);
        g.setColor(1, 1, 1, 1);
    }
}
