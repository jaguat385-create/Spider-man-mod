package br.com.fnafitems;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderers;
import net.fabricmc.fabric.api.client.rendering.v1.BuiltinItemRendererRegistry;
import br.com.fnafitems.client.FnafMeshBlockRenderer;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LightBlock;
import net.minecraft.world.level.block.state.BlockState;
import java.util.HashSet;
import java.util.Set;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import org.joml.Vector3f;

public final class FnafClientEffects implements ClientModInitializer {
    // Luzes temporárias no cliente: iluminam o cenário sem substituir blocos existentes.
    private static final Set<BlockPos> ACTIVE_LIGHTS = new HashSet<>();
    @Override
    public void onInitializeClient() {
        BlockEntityRenderers.register(FnafItemsMod.MESH_BLOCK_ENTITY, FnafMeshBlockRenderer::new);
        BuiltinItemRendererRegistry.INSTANCE.register(FnafItemsMod.LANTERNA, FnafMeshBlockRenderer::renderLantern);
        ItemProperties.register(FnafItemsMod.LANTERNA, new ResourceLocation(FnafItemsMod.MOD_ID, "on"),
                (stack, level, entity, seed) -> stack.hasTag() && stack.getTag().getBoolean("fnaf_on") ? 1.0F : 0.0F);

        ClientTickEvents.END_CLIENT_TICK.register(mc -> tickFlashlight(mc));
    }

    private static void tickFlashlight(Minecraft mc) {
        if (mc.level == null || mc.player == null) {
            clearLights(null);
            return;
        }
        if (mc.isPaused()) return;

        ItemStack held = mc.player.getMainHandItem();
        boolean on = held.is(FnafItemsMod.LANTERNA) && held.hasTag() && held.getTag().getBoolean("fnaf_on");
        if (!on) {
            clearLights(mc);
            return;
        }

        long started = held.getTag().getLong("fnaf_flashlight_started");
        long elapsed = Math.max(0L, mc.level.getGameTime() - started);
        boolean flickering = elapsed % 130L < 6L;
        if (flickering) {
            clearLights(mc);
            return;
        }

        var player = mc.player;
        var eye = player.getEyePosition();
        var direction = player.getLookAngle();
        var end = eye.add(direction.scale(15.0));
        var hit = mc.level.clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, player));
        double reach = hit.getType() == net.minecraft.world.phys.HitResult.Type.MISS
                ? 15.0 : Math.min(15.0, eye.distanceTo(hit.getLocation()));

        Set<BlockPos> nextLights = new HashSet<>();
        // Luzes reais do motor de iluminação do Minecraft, posicionadas apenas em espaços vazios.
        for (double distance = 1.0; distance <= reach; distance += 1.0) {
            double x = eye.x + direction.x * distance;
            double y = eye.y + direction.y * distance;
            double z = eye.z + direction.z * distance;
            BlockPos pos = BlockPos.containing(x, y, z);
            if (!mc.level.getBlockState(pos).isAir()) continue;
            int lightLevel = distance < 5.0 ? 4 : (distance < 10.0 ? 12 : 6);
            BlockState light = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, lightLevel);
            mc.level.setBlock(pos, light, 3);
            nextLights.add(pos.immutable());
        }

        // Ao atingir uma parede próxima, posiciona uma fonte de luz nível 15
        // no espaço livre imediatamente antes da superfície atingida.
        // Assim a parede recebe iluminação máxima mesmo a menos de 5 blocos.
        if (hit.getType() == net.minecraft.world.phys.HitResult.Type.BLOCK) {
            BlockPos wallLightPos = BlockPos.containing(hit.getLocation().subtract(direction.scale(0.05)));
            if (mc.level.getBlockState(wallLightPos).isAir()) {
                BlockState wallLight = Blocks.LIGHT.defaultBlockState().setValue(LightBlock.LEVEL, 15);
                mc.level.setBlock(wallLightPos, wallLight, 3);
                nextLights.add(wallLightPos.immutable());
            }
        }
        for (BlockPos old : ACTIVE_LIGHTS) {
            if (!nextLights.contains(old) && mc.level.getBlockState(old).is(Blocks.LIGHT)) {
                mc.level.setBlock(old, Blocks.AIR.defaultBlockState(), 3);
            }
        }
        ACTIVE_LIGHTS.clear();
        ACTIVE_LIGHTS.addAll(nextLights);

        if ((mc.level.getGameTime() & 1L) != 0L) return;
        for (double distance = 0.8; distance <= reach; distance += 0.65) {
            float intensity = distance < 5.0 ? 0.22F : (float)Math.max(0.08, 0.95 * (15.0 - distance) / 10.0);
            double spread = 0.025 + distance * 0.012;
            double x = eye.x + direction.x * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            double y = eye.y + direction.y * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            double z = eye.z + direction.z * distance + (player.getRandom().nextDouble() - 0.5) * spread;
            float scale = 0.12F + intensity * 0.18F;
            mc.level.addParticle(new DustParticleOptions(new Vector3f(1.0F, 0.91F, 0.66F), scale), x, y, z, 0, 0, 0);
        }
    }

    private static void clearLights(Minecraft mc) {
        if (mc != null && mc.level != null) {
            for (BlockPos pos : ACTIVE_LIGHTS) {
                if (mc.level.getBlockState(pos).is(Blocks.LIGHT)) {
                    mc.level.setBlock(pos, Blocks.AIR.defaultBlockState(), 3);
                }
            }
        }
        ACTIVE_LIGHTS.clear();
    }
}
