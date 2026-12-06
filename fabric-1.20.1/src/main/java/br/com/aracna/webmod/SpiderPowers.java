package br.com.aracna.webmod;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.entity.Entity;
import net.minecraft.entity.effect.StatusEffectInstance;
import net.minecraft.entity.effect.StatusEffects;
import net.minecraft.entity.mob.SpiderEntity;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Box;
import net.minecraft.util.math.Vec3d;

/**
 * Radioactive spider bite and the movement package it unlocks.
 * The unlocked flag is stored as a player command tag and persists in player data.
 */
public final class SpiderPowers {
    private static final String POWER_TAG = "aracna_radioactive_bite";
    private static final String RADIOACTIVE_SPIDER_TAG = "aracna_radioactive_spider";
    private static final Map<UUID, Boolean> WAS_GROUNDED = new HashMap<>();
    private static final double MAX_DIVE_SPEED = 6.0D;
    private static final double MAX_HORIZONTAL_DIVE_SPEED = 1.75D;

    private SpiderPowers() {}

    public static void register() {
        // A small portion of naturally spawned spiders become the unique radioactive spider.
        ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
            if (entity instanceof SpiderEntity spider
                    && !spider.getCommandTags().contains(RADIOACTIVE_SPIDER_TAG)
                    && world.getRandom().nextInt(120) == 0) {
                spider.addCommandTag(RADIOACTIVE_SPIDER_TAG);
                spider.addStatusEffect(new StatusEffectInstance(StatusEffects.GLOWING, 20 * 60 * 10, 0, false, true));
                spider.setCustomName(Text.literal("§dAranha Radioativa"));
                spider.setCustomNameVisible(true);
            }
        });

        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : server.getPlayerManager().getPlayerList()) {
                detectBite(player);
                if (!player.getCommandTags().contains(POWER_TAG)) {
                    WAS_GROUNDED.remove(player.getUuid());
                    continue;
                }
                applyPowers(player);
            }
        });
    }

    public static boolean hasPowers(Entity entity) {
        return entity instanceof ServerPlayerEntity player
                && player.getCommandTags().contains(POWER_TAG);
    }

    private static void detectBite(ServerPlayerEntity player) {
        if (player.getCommandTags().contains(POWER_TAG) || player.hurtTime <= 0) return;
        Box search = player.getBoundingBox().expand(1.35D, 0.8D, 1.35D);
        for (SpiderEntity spider : player.getWorld().getEntitiesByClass(SpiderEntity.class, search, s ->
                s.isAlive() && s.getTarget() == player
                        && s.getCommandTags().contains(RADIOACTIVE_SPIDER_TAG))) {
            player.addCommandTag(POWER_TAG);
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 20 * 60 * 60, 0, false, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 20 * 60 * 60, 1, false, false, true));
            player.sendMessage(Text.literal("§d§lPICADA RADIOATIVA! §fVocê sente algo despertar dentro de você..."), false);
            player.getWorld().sendEntityStatus(player, (byte) 46);
            break;
        }
    }

    private static void applyPowers(ServerPlayerEntity player) {
        // Strength I adds moderate melee damage; Jump Boost II improves ordinary jumps.
        if (player.age % 200 == 0) {
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.STRENGTH, 240, 0, false, false, true));
            player.addStatusEffect(new StatusEffectInstance(StatusEffects.JUMP_BOOST, 240, 1, false, false, true));
        }

        boolean grounded = player.isOnGround();
        boolean wasGrounded = WAS_GROUNDED.getOrDefault(player.getUuid(), grounded);
        Vec3d velocity = player.getVelocity();

        // Extra launch impulse is applied once, at the exact ground-to-air transition.
        if (wasGrounded && !grounded && velocity.y > 0.20D) {
            player.setVelocity(velocity.x, Math.min(1.05D, velocity.y + 0.58D), velocity.z);
            player.velocityModified = true;
            velocity = player.getVelocity();
        }
        WAS_GROUNDED.put(player.getUuid(), grounded);

        // Dive acceleration is disabled while tethered so the rope preserves momentum.
        if (!grounded && velocity.y < -0.05D && !WebNetworking.isSwinging(player)) {
            double newY = Math.max(-MAX_DIVE_SPEED, velocity.y - 0.055D);
            Vec3d look = player.getRotationVec(1.0F);
            Vec3d forward = new Vec3d(look.x, 0.0D, look.z);
            if (forward.lengthSquared() > 1.0E-5D) forward = forward.normalize().multiply(0.018D);

            double vx = velocity.x + forward.x;
            double vz = velocity.z + forward.z;
            double horizontal = Math.sqrt(vx * vx + vz * vz);
            if (horizontal > MAX_HORIZONTAL_DIVE_SPEED) {
                double scale = MAX_HORIZONTAL_DIVE_SPEED / horizontal;
                vx *= scale;
                vz *= scale;
            }

            player.setVelocity(vx, newY, vz);
            player.velocityModified = true;
        }
    }
}
