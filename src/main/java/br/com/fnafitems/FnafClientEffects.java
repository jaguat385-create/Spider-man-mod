package br.com.fnafitems;

import net.minecraft.client.Minecraft;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RegisterItemColorHandlersEvent;
import net.minecraftforge.event.TickEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import org.joml.Vector3f;

@Mod.EventBusSubscriber(modid = FnafItemsMod.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class FnafClientEffects {
    private FnafClientEffects() {}

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> net.minecraft.client.renderer.item.ItemProperties.register(
                FnafItemsMod.LANTERNA.get(),
                new ResourceLocation(FnafItemsMod.MOD_ID, "on"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().getBoolean("fnaf_on") ? 1.0F : 0.0F
        ));
    }

    @Mod.EventBusSubscriber(modid = FnafItemsMod.MOD_ID, value = Dist.CLIENT)
    public static final class ClientTicks {
        @SubscribeEvent
        public static void onClientTick(TickEvent.ClientTickEvent event) {
            if (event.phase != TickEvent.Phase.END) return;
            Minecraft mc = Minecraft.getInstance();
            if (mc.level == null || mc.player == null || mc.isPaused()) return;
            ItemStack held = mc.player.getMainHandItem();
            if (!held.is(FnafItemsMod.LANTERNA.get()) || !held.hasTag() || !held.getTag().getBoolean("fnaf_on")) return;

            long started = held.getTag().getLong("fnaf_flashlight_started");
            long elapsed = Math.max(0L, mc.level.getGameTime() - started);
            long cycle = elapsed % 130L; // 6.5 seconds
            if (cycle < 6L) return;      // 0.3 second flicker

            if ((mc.level.getGameTime() & 1L) != 0L) return;
            var player = mc.player;
            var eye = player.getEyePosition();
            var direction = player.getLookAngle();
            for (double distance = 0.8; distance <= 22.0; distance += 0.65) {
                float intensity;
                if (distance < 5.0) intensity = 0.22F;
                else if (distance <= 15.0) intensity = 0.95F;
                else intensity = (float)Math.max(0.0, 0.95 * (22.0 - distance) / 7.0);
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
}
