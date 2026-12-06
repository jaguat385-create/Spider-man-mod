package br.com.aracna.webmod.client;

import br.com.aracna.webmod.AracnaWebMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import org.lwjgl.glfw.GLFW;

public class AracnaWebModClient implements ClientModInitializer {
    public static boolean launcherActive = false;
    public static int selectedMode = 0;
    public static boolean cinematicMode = false;

    public static final String[] MODES = {
            "Web Swing", "Teia normal", "Caminho de teia",
            "Web Zip", "Teia rápida", "Luva de teia"
    };

    private static KeyBinding toggleLauncher;
    private static KeyBinding nextMode;
    private static KeyBinding fireWeb;
    private static KeyBinding cinematic;

    @Override
    public void onInitializeClient() {
        toggleLauncher = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aracna_webmod.toggle", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_G,
                "category.aracna_webmod.controls"));
        nextMode = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aracna_webmod.next_mode", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_V,
                "category.aracna_webmod.controls"));
        fireWeb = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aracna_webmod.fire", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_R,
                "category.aracna_webmod.controls"));
        cinematic = KeyBindingHelper.registerKeyBinding(new KeyBinding(
                "key.aracna_webmod.cinematic", InputUtil.Type.KEYSYM, GLFW.GLFW_KEY_F8,
                "category.aracna_webmod.controls"));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (toggleLauncher.wasPressed()) {
                if (hasWebShooter(client)) {
                    launcherActive = !launcherActive;
                    if (client.player != null) {
                        client.player.sendMessage(Text.literal(launcherActive
                                ? "§aLançador de teia ativado" : "§cLançador de teia desativado"), true);
                    }
                } else if (client.player != null) {
                    client.player.sendMessage(Text.literal("§eSegure o Lançador de Teia para ativá-lo."), true);
                }
            }

            while (nextMode.wasPressed()) {
                selectedMode = (selectedMode + 1) % MODES.length;
                if (client.player != null) {
                    client.player.sendMessage(Text.literal("§bModo: §f" + MODES[selectedMode]), true);
                }
            }

            while (fireWeb.wasPressed()) {
                if (launcherActive && client.player != null) {
                    client.player.sendMessage(Text.literal("§7" + MODES[selectedMode]
                            + " §8— sistema de disparo será conectado na próxima etapa."), true);
                }
            }

            while (cinematic.wasPressed()) {
                cinematicMode = !cinematicMode;
                client.options.setHudHidden(cinematicMode);
                if (client.player != null) {
                    client.player.sendMessage(Text.literal(cinematicMode
                            ? "§dModo cinematográfico ligado" : "§dModo cinematográfico desligado"), true);
                }
            }
        });

        HudRenderCallback.EVENT.register((drawContext, tickDelta) -> {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client.player == null || client.options.hudHidden || !hasWebShooter(client)) return;

            int x = 8;
            int y = 8;
            drawContext.fill(x - 4, y - 4, x + 158, y + 91, 0x99070712);
            drawContext.drawText(client.textRenderer, "§bARACNA §f| LANÇADOR", x, y, 0xFFFFFF, true);
            drawContext.drawText(client.textRenderer, "Modo: " + MODES[selectedMode], x, y + 13, 0xFFFFFF, true);
            drawContext.drawText(client.textRenderer, keyName(toggleLauncher) + "  Ativar/desativar", x, y + 27, 0xE0E0E0, true);
            drawContext.drawText(client.textRenderer, keyName(nextMode) + "  Trocar modo", x, y + 40, 0xE0E0E0, true);
            drawContext.drawText(client.textRenderer, keyName(fireWeb) + "  Disparar", x, y + 53, 0xE0E0E0, true);
            drawContext.drawText(client.textRenderer, "F8  Modo cinematográfico", x, y + 66, 0xC9B6FF, true);
        });
    }

    private static String keyName(KeyBinding key) {
        return key.getBoundKeyLocalizedText().getString();
    }

    private static boolean hasWebShooter(MinecraftClient client) {
        if (client.player == null) return false;
        return isShooter(client.player.getStackInHand(Hand.MAIN_HAND))
                || isShooter(client.player.getStackInHand(Hand.OFF_HAND));
    }

    private static boolean isShooter(ItemStack stack) {
        return stack.isOf(AracnaWebMod.WEB_SHOOTER);
    }
}
