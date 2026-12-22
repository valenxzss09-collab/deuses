package com.hades.sword.zeus;

import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LightningBolt;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

public class ZeusSwordItem extends SwordItem {
    public static final int CHANNEL = 240, CHARGED = 400, COOLDOWN = 600;
    static final String CHANNEL_END = "ZeusChannel", CHARGE_END = "ZeusCharged", CD_END = "ZeusCooldown";

    public ZeusSwordItem() {
        super(Tiers.NETHERITE, new Properties().rarity(Rarity.EPIC).fireResistant()
                .attributes(SwordItem.createAttributes(Tiers.NETHERITE, 4, -2.4F)));
    }

    static long time(ItemStack s, String key) {
        return s.getOrDefault(DataComponents.CUSTOM_DATA, CustomData.EMPTY).copyTag().getLong(key);
    }

    static void setTime(ItemStack s, String key, long value) {
        CustomData.update(DataComponents.CUSTOM_DATA, s, t -> t.putLong(key, value));
    }

    public static boolean channeling(ItemStack s, Level l) { return time(s, CHANNEL_END) > l.getGameTime(); }
    public static boolean charged(ItemStack s, Level l) {
        return !channeling(s, l) && time(s, CHARGE_END) > l.getGameTime();
    }

    static void bolt(ServerLevel level, Vec3 pos) {
        LightningBolt b = EntityType.LIGHTNING_BOLT.create(level);
        if (b == null) return;
        b.moveTo(pos);
        b.setVisualOnly(true); // nao queima nem fere o dono
        level.addFreshEntity(b);
    }

    static void shock(ServerLevel level, Entity owner, LivingEntity target, float damage) {
        target.invulnerableTime = 0;
        target.hurt(level.damageSources().indirectMagic(owner, owner), damage);
        level.sendParticles(ParticleTypes.ELECTRIC_SPARK, target.getX(), target.getY(0.5), target.getZ(), 25, 0.3, 0.6, 0.3, 0.4);
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack s = player.getItemInHand(hand);
        if (channeling(s, level)) return InteractionResultHolder.fail(s);
        if (player.isShiftKeyDown()) {
            long now = level.getGameTime();
            if (time(s, CD_END) > now) {
                if (!level.isClientSide) player.displayClientMessage(Component.literal(
                        "Energia recarregando: " + ((time(s, CD_END) - now) / 20 + 1) + "s").withStyle(ChatFormatting.YELLOW), true);
                return InteractionResultHolder.fail(s);
            }
            if (!level.isClientSide) {
                setTime(s, CHANNEL_END, now + CHANNEL);
                setTime(s, CHARGE_END, now + CHANNEL + CHARGED);
                setTime(s, CD_END, now + COOLDOWN);
                player.addEffect(new MobEffectInstance(MobEffects.MOVEMENT_SLOWDOWN, CHANNEL, 9, false, false));
                player.addEffect(new MobEffectInstance(MobEffects.DAMAGE_RESISTANCE, CHANNEL, 4, false, false));
                level.playSound(null, player.blockPosition(), SoundEvents.BEACON_ACTIVATE, SoundSource.PLAYERS, 1.5F, 1.4F);
            }
            return InteractionResultHolder.success(s);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(s);
    }

    static void tickChannel(Player player) {
        if (!(player.level() instanceof ServerLevel level)) return;
        for (InteractionHand hand : InteractionHand.values()) {
            ItemStack s = player.getItemInHand(hand);
            if (!(s.getItem() instanceof ZeusSwordItem)) continue;
            long left = time(s, CHANNEL_END) - level.getGameTime();
            if (left < 0 || left >= CHANNEL) continue;
            int age = CHANNEL - (int) left;
            level.sendParticles(ParticleTypes.ELECTRIC_SPARK, player.getX(), player.getY() + 2.4, player.getZ(), age < 140 ? 3 : 14, 0.25, 0.4, 0.25, 0.3);
            if (age >= 182 && age < 222 && age % 6 == 2) bolt(level, player.position()); // raios no player
            if (age == 225) {
                bolt(level, player.position());
                for (LivingEntity e : level.getEntitiesOfClass(LivingEntity.class, player.getBoundingBox().inflate(7),
                        x -> x != player && x.isAlive() && !x.isAlliedTo(player))) {
                    if (e instanceof Player other && !player.canHarmPlayer(other)) continue;
                    bolt(level, e.position());
                    shock(level, player, e, 12F);
                }
            }
        }
    }

    @Override
    public boolean hurtEnemy(ItemStack s, LivingEntity target, LivingEntity attacker) {
        if (attacker.level() instanceof ServerLevel level && charged(s, level)) {
            bolt(level, target.position());
            shock(level, attacker, target, 6F);
        }
        return super.hurtEnemy(s, target, attacker);
    }

    @Override public UseAnim getUseAnimation(ItemStack s) { return UseAnim.SPEAR; }
    @Override public int getUseDuration(ItemStack s, LivingEntity e) { return 72000; }

    @Override
    public void releaseUsing(ItemStack s, Level level, LivingEntity entity, int timeLeft) {
        if (!(entity instanceof Player player) || getUseDuration(s, entity) - timeLeft < 10) return;
        if (!level.isClientSide) {
            ThrownZeusSword t = new ThrownZeusSword(level, player, s.copy());
            t.shootFromRotation(player, player.getXRot(), player.getYRot(), 0F, 2.8F, 1F);
            if (player.hasInfiniteMaterials()) t.pickup = AbstractArrow.Pickup.CREATIVE_ONLY;
            level.addFreshEntity(t);
            level.playSound(null, t, SoundEvents.TRIDENT_THROW.value(), SoundSource.PLAYERS, 1F, 1.3F);
            if (!player.hasInfiniteMaterials()) player.getInventory().removeItem(s);
        }
    }

    @Override public boolean isFoil(ItemStack s) { return false; }

    @Override
    public void appendHoverText(ItemStack s, TooltipContext ctx, List<Component> lines, TooltipFlag flag) {
        lines.add(Component.translatable("item.hadessword.zeus_sword.tooltip").withStyle(ChatFormatting.GOLD, ChatFormatting.ITALIC));
        lines.add(Component.translatable("item.hadessword.zeus_sword.channel").withStyle(ChatFormatting.YELLOW));
        lines.add(Component.translatable("item.hadessword.zeus_sword.throw").withStyle(ChatFormatting.GRAY));
    }
}
