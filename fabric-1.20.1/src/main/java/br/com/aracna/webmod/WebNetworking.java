package br.com.aracna.webmod;

import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import java.util.UUID;

import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.util.Hand;
import net.minecraft.util.Identifier;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Vec3d;

/**
 * Server-authoritative movement abilities. The client requests an action; the
 * server validates the target and owns the rope constraint and zip impulse.
 */
public final class WebNetworking {
    public static final Identifier START_SWING = new Identifier(AracnaWebMod.MOD_ID, "start_swing");
    public static final Identifier STOP_SWING = new Identifier(AracnaWebMod.MOD_ID, "stop_swing");
    public static final Identifier WEB_ZIP = new Identifier(AracnaWebMod.MOD_ID, "web_zip");

    private static final double SWING_RANGE = 45.0D;
    private static final double ZIP_RANGE = 40.0D;
    private static final double MAX_ZIP_SPEED = 2.65D;
    private static final int ZIP_FALL_PROTECTION_TICKS = 35;

    private static final Map<UUID, SwingState> SWINGS = new HashMap<>();
    private static final Map<UUID, Integer> ZIP_PROTECTION = new HashMap<>();

    private WebNetworking() {}

    public static void register() {
        ServerPlayNetworking.registerGlobalReceiver(START_SWING, (server, player, handler, buf, responseSender) ->
                server.execute(() -> startSwing(player)));
        ServerPlayNetworking.registerGlobalReceiver(STOP_SWING, (server, player, handler, buf, responseSender) ->
                server.execute(() -> stopSwing(player)));
        ServerPlayNetworking.registerGlobalReceiver(WEB_ZIP, (server, player, handler, buf, responseSender) ->
                server.execute(() -> webZip(player)));

        ServerTickEvents.END_SERVER_TICK.register(server -> tick(server.getPlayerManager().getPlayerList()));
    }

    public static boolean isSwinging(PlayerEntity player) {
        return SWINGS.containsKey(player.getUuid());
    }

    private static void startSwing(ServerPlayerEntity player) {
        if (!hasWebShooter(player) || !hasFluid(player)) return;
        HitResult hit = player.raycast(SWING_RANGE, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) return;

        Vec3d anchor = hit.getPos();
        BlockPos blockPos = BlockPos.ofFloored(anchor);
        if (!player.getWorld().getBlockState(blockPos).isSolidBlock(player.getWorld(), blockPos)) return;

        Vec3d body = bodyPosition(player);
        double length = body.distanceTo(anchor);
        if (length < 2.0D || length > SWING_RANGE) return;
        SWINGS.put(player.getUuid(), new SwingState(anchor, length, blockPos));
    }

    private static void stopSwing(ServerPlayerEntity player) {
        SWINGS.remove(player.getUuid());
    }

    private static void webZip(ServerPlayerEntity player) {
        if (!hasWebShooter(player) || !hasFluid(player)) return;
        HitResult hit = player.raycast(ZIP_RANGE, 1.0F, false);
        Vec3d target = hit.getType() == HitResult.Type.BLOCK
                ? hit.getPos()
                : player.getEyePos().add(player.getRotationVec(1.0F).multiply(24.0D));

        Vec3d origin = bodyPosition(player);
        Vec3d direction = target.subtract(origin);
        if (direction.lengthSquared() < 0.001D) return;

        Vec3d velocity = direction.normalize().multiply(MAX_ZIP_SPEED).add(0.0D, 0.12D, 0.0D);
        player.setVelocity(velocity);
        player.velocityModified = true;
        player.fallDistance = 0.0F;
        ZIP_PROTECTION.put(player.getUuid(), ZIP_FALL_PROTECTION_TICKS);
        consumeFluid(player, 4);
    }

    private static void tick(Iterable<ServerPlayerEntity> players) {
        Iterator<Map.Entry<UUID, SwingState>> iterator = SWINGS.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<UUID, SwingState> entry = iterator.next();
            ServerPlayerEntity player = findPlayer(players, entry.getKey());
            if (player == null || player.isRemoved() || player.isSpectator()
                    || !hasWebShooter(player) || !hasFluid(player)) {
                iterator.remove();
                continue;
            }

            SwingState rope = entry.getValue();
            if (!player.getWorld().getBlockState(rope.anchorBlock()).isSolidBlock(player.getWorld(), rope.anchorBlock())) {
                iterator.remove();
                continue;
            }

            // Minecraft already applies gravity. We only enforce the rope's
            // maximum length and remove outward radial velocity at full tension.
            Vec3d body = bodyPosition(player);
            Vec3d offset = body.subtract(rope.anchor());
            double distance = offset.length();
            if (distance < 1.0E-5D) continue;

            if (distance > rope.length()) {
                Vec3d radial = offset.multiply(1.0D / distance);
                Vec3d correctedBody = rope.anchor().add(radial.multiply(rope.length()));
                Vec3d correctedPlayer = correctedBody.subtract(0.0D, player.getHeight() * 0.55D, 0.0D);
                player.setPosition(correctedPlayer);

                Vec3d velocity = player.getVelocity();
                double outwardSpeed = velocity.dotProduct(radial);
                if (outwardSpeed > 0.0D) {
                    velocity = velocity.subtract(radial.multiply(outwardSpeed));
                    player.setVelocity(velocity);
                    player.velocityModified = true;
                }
            }

            if (player.age % 20 == 0) consumeFluid(player, 1);
        }

        Iterator<Map.Entry<UUID, Integer>> protection = ZIP_PROTECTION.entrySet().iterator();
        while (protection.hasNext()) {
            Map.Entry<UUID, Integer> entry = protection.next();
            ServerPlayerEntity player = findPlayer(players, entry.getKey());
            if (player == null || player.isRemoved()) {
                protection.remove();
                continue;
            }
            player.fallDistance = 0.0F;
            int remaining = entry.getValue() - 1;
            if (remaining <= 0 || player.isOnGround()) protection.remove();
            else entry.setValue(remaining);
        }
    }

    private static ServerPlayerEntity findPlayer(Iterable<ServerPlayerEntity> players, UUID id) {
        for (ServerPlayerEntity player : players) if (player.getUuid().equals(id)) return player;
        return null;
    }

    private static Vec3d bodyPosition(PlayerEntity player) {
        return player.getPos().add(0.0D, player.getHeight() * 0.55D, 0.0D);
    }

    private static boolean hasWebShooter(PlayerEntity player) {
        return player.getMainHandStack().isOf(AracnaWebMod.WEB_SHOOTER)
                || player.getOffHandStack().isOf(AracnaWebMod.WEB_SHOOTER)
                || player.getMainHandStack().isOf(AracnaWebMod.WEB_GLOVE)
                || player.getOffHandStack().isOf(AracnaWebMod.WEB_GLOVE);
    }

    private static ItemStack findFluid(PlayerEntity player) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(AracnaWebMod.WEB_FLUID) && stack.getDamage() < stack.getMaxDamage()) return stack;
        }
        return ItemStack.EMPTY;
    }

    private static boolean hasFluid(PlayerEntity player) {
        return !findFluid(player).isEmpty();
    }

    private static void consumeFluid(PlayerEntity player, int amount) {
        ItemStack stack = findFluid(player);
        if (!stack.isEmpty()) stack.damage(amount, player, entity -> entity.sendToolBreakStatus(Hand.MAIN_HAND));
    }

    private record SwingState(Vec3d anchor, double length, BlockPos anchorBlock) {}
}
