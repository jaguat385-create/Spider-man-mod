package br.com.aracna.webmod.client;

import br.com.aracna.webmod.AracnaWebMod;
import br.com.aracna.webmod.WebNetworking;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.networking.v1.PacketByteBufs;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;\nimport net.minecraft.entity.EntityPose;\nimport net.minecraft.entity.effect.StatusEffects;
import net.minecraft.item.ItemStack;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.text.Text;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class AracnaWebModClient implements ClientModInitializer {
    public static boolean launcherActive;
    public static boolean cinematicMode;
    public static boolean swinging;
    public static int selectedMode;
    public static int zipCooldown;
    public static Vec3d swingAnchor;

    public static final String[] MODES = {"Web Swing", "Web Zip"};

    private static KeyBinding toggleLauncher;
    private static KeyBinding nextMode;
    private static KeyBinding useWeb;
    private static KeyBinding cinematic;
    private static KeyBinding openPanel;
    private static boolean swingKeyWasDown;

    @Override
    public void onInitializeClient() {
        toggleLauncher = key("key.aracna_webmod.toggle", GLFW.GLFW_KEY_G);
        nextMode = key("key.aracna_webmod.next_mode", GLFW.GLFW_KEY_V);
        useWeb = key("key.aracna_webmod.fire", GLFW.GLFW_KEY_R);
        cinematic = key("key.aracna_webmod.cinematic", GLFW.GLFW_KEY_F8);
        openPanel = key("key.aracna_webmod.panel", GLFW.GLFW_KEY_P);

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.world == null) {
                swinging = false;
                swingKeyWasDown = false;
                swingAnchor = null;
                return;
            }

            PlayerEntity player = client.player;\n            boolean powered = player.hasStatusEffect(StatusEffects.STRENGTH) && player.hasStatusEffect(StatusEffects.JUMP_BOOST);\n            if (powered && !swinging && !player.isOnGround() && player.getVelocity().y < -0.75D) {\n                player.setPose(EntityPose.FALL_FLYING);\n            } else if (player.getPose() == EntityPose.FALL_FLYING && !player.isFallFlying()) {\n                player.setPose(EntityPose.STANDING);\n            }
            while (toggleLauncher.wasPressed()) {
                if (hasWebGear(player)) {
                    launcherActive = !launcherActive;
                    if (!launcherActive) stopSwing();
                    player.sendMessage(Text.literal(launcherActive
                            ? "§cLançador ativado" : "§7Lançador desativado"), true);
                } else {
                    player.sendMessage(Text.literal("§eEquipe o lançador ou a luva primeiro."), true);
                }
            }

            while (nextMode.wasPressed()) {
                stopSwing();
                selectedMode = (selectedMode + 1) % MODES.length;
                player.sendMessage(Text.literal("§cARACNA §8» §f" + MODES[selectedMode]), true);
            }

            if (launcherActive && hasWebGear(player) && selectedMode == 0) {
                boolean held = useWeb.isPressed();
                if (held && !swingKeyWasDown) beginSwing(client);
                if (!held && swingKeyWasDown) stopSwing();
                swingKeyWasDown = held;
            } else {
                if (swingKeyWasDown) stopSwing();
                swingKeyWasDown = false;
                while (useWeb.wasPressed()) {
                    if (!launcherActive || !hasWebGear(player) || !hasFluid(player)) {
                        player.sendMessage(Text.literal("§cLançador desligado ou sem fluido!"), true);
                        continue;
                    }
                    if (selectedMode == 1 && zipCooldown <= 0) {
                        ClientPlayNetworking.send(WebNetworking.WEB_ZIP, PacketByteBufs.empty());
                        zipCooldown = 14;
                    }
                }
            }

            while (cinematic.wasPressed()) {
                cinematicMode = !cinematicMode;
                client.options.hudHidden = cinematicMode;
            }
            while (openPanel.wasPressed()) client.setScreen(new AracnaControlScreen());

            if (zipCooldown > 0) zipCooldown--;
            if (swinging && swingAnchor != null) renderRopeParticles(client);
        });

        HudRenderCallback.EVENT.register((draw, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || !hasWebGear(client.player)) return;

            int x = 10;
            int y = 10;
            int fluid = fluidPercent(client.player);
            draw.fill(x - 6, y - 6, x + 174, y + 79, 0xD90B0D14);
            draw.fill(x - 6, y - 6, x + 174, y - 3, 0xFFE53945);
            draw.drawText(client.textRenderer, "ARACNA  /  WEB SYSTEM", x, y, 0xFFFF5964, true);
            draw.drawText(client.textRenderer, "MODO  " + MODES[selectedMode], x, y + 15, 0xFFFFFFFF, true);
            draw.drawText(client.textRenderer, "G  Lançador     V  Alternar modo", x, y + 31, 0xFFD7D7E0, true);
            draw.drawText(client.textRenderer, "R  Usar teia      P  Interface", x, y + 44, 0xFFD7D7E0, true);
            draw.fill(x, y + 62, x + 150, y + 67, 0xFF30333D);
            draw.fill(x, y + 62, x + (150 * fluid / 100), y + 67, fluid > 25 ? 0xFF62C9E8 : 0xFFE85B62);
            draw.drawText(client.textRenderer, "FLUIDO  " + fluid + "%", x + 155, y + 60, 0xFF80D8FF, true);
        });
    }

    private static KeyBinding key(String translation, int keyCode) {
        return KeyBindingHelper.registerKeyBinding(new KeyBinding(
                translation, InputUtil.Type.KEYSYM, keyCode, "category.aracna_webmod.controls"));
    }

    private static void beginSwing(MinecraftClient client) {
        PlayerEntity player = client.player;
        if (player == null || !hasFluid(player)) return;
        HitResult hit = player.raycast(45.0D, 1.0F, false);
        if (hit.getType() != HitResult.Type.BLOCK) return;

        swingAnchor = hit.getPos();
        swinging = true;
        ClientPlayNetworking.send(WebNetworking.START_SWING, PacketByteBufs.empty());
        player.swingHand(net.minecraft.util.Hand.MAIN_HAND);
    }

    private static void stopSwing() {
        if (swinging && MinecraftClient.getInstance().getNetworkHandler() != null) {
            ClientPlayNetworking.send(WebNetworking.STOP_SWING, PacketByteBufs.empty());
        }
        swinging = false;
        swingAnchor = null;
    }

    private static void renderRopeParticles(MinecraftClient client) {
        PlayerEntity player = client.player;
        if (player == null || client.world == null || swingAnchor == null) return;
        Vec3d hand = player.getEyePos().add(player.getRotationVec(1.0F).multiply(-0.28D));
        for (int i = 1; i <= 12; i++) {
            Vec3d point = hand.lerp(swingAnchor, i / 13.0D);
            client.world.addParticle(ParticleTypes.END_ROD, point.x, point.y, point.z, 0.0D, 0.0D, 0.0D);
        }
    }

    private static boolean hasWebGear(PlayerEntity player) {
        return player.getMainHandStack().isOf(AracnaWebMod.WEB_SHOOTER)
                || player.getOffHandStack().isOf(AracnaWebMod.WEB_SHOOTER)
                || player.getMainHandStack().isOf(AracnaWebMod.WEB_GLOVE)
                || player.getOffHandStack().isOf(AracnaWebMod.WEB_GLOVE);
    }

    private static boolean hasFluid(PlayerEntity player) {
        return !findFluid(player).isEmpty();
    }

    private static ItemStack findFluid(PlayerEntity player) {
        for (int slot = 0; slot < player.getInventory().size(); slot++) {
            ItemStack stack = player.getInventory().getStack(slot);
            if (stack.isOf(AracnaWebMod.WEB_FLUID) && stack.getDamage() < stack.getMaxDamage()) return stack;
        }
        return ItemStack.EMPTY;
    }

    public static int fluidPercent(PlayerEntity player) {
        if (player == null) return 0;
        ItemStack stack = findFluid(player);
        return stack.isEmpty() ? 0 : 100 - stack.getDamage() * 100 / Math.max(1, stack.getMaxDamage());
    }
}
