package br.com.fnafitems;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class FnafClientEffects implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        ItemProperties.register(FnafItemsMod.LANTERNA, new ResourceLocation(FnafItemsMod.MOD_ID, "on"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().getBoolean("fnaf_on") ? 1.0F : 0.0F);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> tickFlashlight(mc));
    }

    private static void tickFlashlight(Minecraft mc) {
        if (mc.level == null || mc.player == null || mc.isPaused()) return;
        ItemStack held = mc.player.getMainHandItem();
        if (!held.is(FnafItemsMod.LANTERNA) || !held.hasTag() || !held.getTag().getBoolean("fnaf_on")) return;

        long started = held.getTag().getLong("fnaf_flashlight_started");
        long elapsed = Math.max(0L, mc.level.getGameTime() - started);
        if (elapsed % 130L < 6L) return;

        if ((mc.level.getGameTime() & 1L) != 0L) return;
        var player = mc.player;
        var eye = player.getEyePosition();
        var direction = player.getLookAngle();
        for (double distance = 0.8; distance <= 15.0; distance += 0.65) {
            float intensity;
            if (distance < 5.0) intensity = 0.22F;
            else if (distance <= 15.0) intensity = 0.95F;
            else intensity = (float)Math.max(0.0, 0.95 * (15.0 - distance) / 10.0);
            if (intensity <= 0.02F) continue;
            double spread = 0.025 + distance * 0.012;
            double x = eye.x + direction.x * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            double y = eye.y + direction.y * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            double z = eye.z + direction.z * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            float scale = 0.12F + intensity * 0.18F;
            mc.level.addParticle(new DustParticleOptions(new Vector3f(1.0F, 0.91F, 0.66F), scale), x, y, z, 0, 0, 0);
        }
    }
}
