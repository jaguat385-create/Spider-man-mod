package br.com.aracna.webmod.client;

import br.com.aracna.webmod.AracnaWebMod;
import br.com.aracna.webmod.proxy.CommonProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.relauncher.SideOnly;
import org.lwjgl.input.Keyboard;

@SideOnly(Side.CLIENT)
public class ClientProxy extends CommonProxy {
    public static int selectedMode = 0;
    public static boolean launcherActive = false;
    private KeyBinding toggle, nextMode, fire, swing, zip, cinematic;

    @Override public void preInit() {
        toggle = key("key.aracna_webmod.toggle", Keyboard.KEY_G);
        nextMode = key("key.aracna_webmod.next_mode", Keyboard.KEY_V);
        fire = key("key.aracna_webmod.fire", Keyboard.KEY_R);
        swing = key("key.aracna_webmod.swing", Keyboard.KEY_Z);
        zip = key("key.aracna_webmod.zip", Keyboard.KEY_X);
        cinematic = key("key.aracna_webmod.cinematic", Keyboard.KEY_F8);
        MinecraftForge.EVENT_BUS.register(this);
    }
    private KeyBinding key(String name, int code) {
        KeyBinding b = new KeyBinding(name, code, "key.categories.aracna_webmod");
        ClientRegistry.registerKeyBinding(b);
        return b;
    }
    @SubscribeEvent public void models(ModelRegistryEvent event) {
        model(AracnaWebMod.WEB_SHOOTER, "web_shooter");
        model(AracnaWebMod.WEB_GLOVE, "web_glove");
        model(AracnaWebMod.WEB_FLUID, "web_fluid");
    }
    private void model(Item item, String name) {
        ModelLoader.setCustomModelResourceLocation(item, 0,
            new net.minecraft.client.renderer.block.model.ModelResourceLocation(AracnaWebMod.MODID + ":" + name, "inventory"));
    }
    @Override public void init() {}
    @SubscribeEvent public void input(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        if (toggle.isPressed()) {
            launcherActive = !launcherActive;
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(launcherActive ? "§aLançador ativado" : "§cLançador desativado"), true);
        }
        if (nextMode.isPressed()) {
            selectedMode = (selectedMode + 1) % 3;
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§bDisparo: " + new String[]{"Teia normal","Teia rápida","Ponte de teia"}[selectedMode]), true);
        }
        if (fire.isPressed() && launcherActive) mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§7Disparo selecionado: " + selectedMode + ". A lógica de projétil ainda será integrada."), true);
        if (swing.isPressed()) mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§bWeb Swing: habilidade independente (integração física pendente)."), true);
        if (zip.isPressed()) mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§bWeb Zip: habilidade independente (integração física pendente)."), true);
        if (cinematic.isPressed()) mc.gameSettings.hideGUI = !mc.gameSettings.hideGUI;
    }
}