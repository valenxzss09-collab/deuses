package com.hades.sword.zeus;

import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.entity.projectile.AbstractArrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/** Arremesso: cai um raio onde acerta e a espada volta para o dono. */
public class ThrownZeusSword extends AbstractArrow {
    private boolean returning;

    public ThrownZeusSword(EntityType<? extends ThrownZeusSword> type, Level level) { super(type, level); }

    public ThrownZeusSword(Level level, LivingEntity owner, ItemStack stack) {
        super(ZeusMod.THROWN.get(), owner, level, stack, null);
    }

    @Override protected ItemStack getDefaultPickupItem() { return new ItemStack(ZeusMod.SWORD.get()); }

    @Override
    public void tick() {
        if (this.inGroundTime > 4 || this.tickCount > 40) returning = true;
        Entity owner = getOwner();
        if (!level().isClientSide && returning && owner != null) {
            if (owner.isAlive() && owner.level() == level()) {
                setNoPhysics(true);
                Vec3 to = owner.getEyePosition().subtract(position());
                setDeltaMovement(getDeltaMovement().scale(0.85).add(to.normalize().scale(0.35)));
                hasImpulse = true;
            } else if (isNoPhysics()) {
                spawnAtLocation(getPickupItem(), 0.1F);
                discard();
                return;
            }
        }
        if (level().isClientSide && !inGround)
            level().addParticle(ParticleTypes.ELECTRIC_SPARK, getX(), getY(), getZ(), 0, 0, 0);
        super.tick();
    }

    @Override
    protected EntityHitResult findHitEntity(Vec3 from, Vec3 to) {
        return returning ? null : super.findHitEntity(from, to);
    }

    @Override
    protected void onHitEntity(EntityHitResult hit) {
        Entity target = hit.getEntity();
        Entity owner = getOwner();
        returning = true;
        if (level() instanceof ServerLevel level) {
            target.hurt(damageSources().trident(this, owner == null ? this : owner), 11F);
            ZeusSwordItem.bolt(level, target.position());
            if (target instanceof LivingEntity living) ZeusSwordItem.shock(level, owner == null ? this : owner, living, 5F);
        }
        setDeltaMovement(getDeltaMovement().multiply(-0.05, -0.1, -0.05));
        playSound(SoundEvents.TRIDENT_HIT, 1F, 1.2F);
    }

    @Override
    protected void onHitBlock(BlockHitResult hit) {
        super.onHitBlock(hit);
        if (!returning && level() instanceof ServerLevel level) ZeusSwordItem.bolt(level, hit.getLocation());
    }

    @Override
    protected boolean tryPickup(Player player) {
        return super.tryPickup(player)
                || isNoPhysics() && ownedBy(player) && player.getInventory().add(getPickupItem());
    }

    @Override
    public void playerTouch(Player player) {
        if (ownedBy(player) || getOwner() == null) super.playerTouch(player);
    }

    @Override protected void tickDespawn() {}
}
