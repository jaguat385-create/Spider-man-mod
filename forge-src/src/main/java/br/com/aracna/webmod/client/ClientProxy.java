package br.com.aracna.webmod.client;

import br.com.aracna.webmod.AracnaWebMod;
import br.com.aracna.webmod.gameplay.WebGameplay;
import br.com.aracna.webmod.proxy.CommonProxy;
import net.minecraft.client.Minecraft;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.item.Item;
import net.minecraft.client.renderer.entity.RenderSnowball;
import net.minecraftforge.client.event.ModelRegistryEvent;
import net.minecraftforge.client.event.RenderGameOverlayEvent;
import net.minecraftforge.client.model.ModelLoader;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import net.minecraftforge.fml.client.registry.RenderingRegistry;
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
    @Override public void init() {
        RenderingRegistry.registerEntityRenderingHandler(WebGameplay.EntityWebProjectile.class,
            manager -> new RenderSnowball<>(manager, AracnaWebMod.WEB_FLUID, Minecraft.getMinecraft().getRenderItem()));
    }
    @SubscribeEvent public void input(InputEvent.KeyInputEvent event) {
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        if (toggle.isPressed()) {
            launcherActive = !launcherActive;
            WebGameplay.send(0, 0);
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString(launcherActive ? "§aLançador ativado" : "§cLançador desativado"), true);
        }
        if (nextMode.isPressed()) {
            selectedMode = (selectedMode + 1) % 3;
            mc.player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§bDisparo: " + new String[]{"Teia normal","Teia rápida","Ponte de teia"}[selectedMode]), true);
        }
        if (fire.isPressed() && launcherActive) WebGameplay.send(1, selectedMode);
        if (swing.isPressed()) WebGameplay.send(2, 0);
        if (zip.isPressed()) WebGameplay.send(3, 0);
        if (cinematic.isPressed()) mc.gameSettings.hideGUI = !mc.gameSettings.hideGUI;
    }
    @SubscribeEvent public void overlay(RenderGameOverlayEvent.Post event) {
        if (event.getType() != RenderGameOverlayEvent.ElementType.ALL) return;
        Minecraft mc = Minecraft.getMinecraft();
        if (mc.player == null) return;
        int x = 8, y = 8;
        String[] modes = {"Teia normal", "Teia rápida", "Ponte de teia"};
        mc.fontRenderer.drawStringWithShadow("ARACNA  |  " + (launcherActive ? "Lançador ON" : "Lançador OFF"), x, y, 0xFFFFFF);
        mc.fontRenderer.drawStringWithShadow("Disparo: " + modes[selectedMode], x, y + 11, 0xBFEFFF);
        mc.fontRenderer.drawStringWithShadow("G Lançador  R Disparar  V Modo", x, y + 22, 0xDDDDDD);
        mc.fontRenderer.drawStringWithShadow("Z Web Swing  X Web Zip  F8 Cinemático", x, y + 33, 0xDDDDDD);
        int fluid = 0;
        for (int i = 0; i < mc.player.inventory.getSizeInventory(); i++) {
            net.minecraft.item.ItemStack stack = mc.player.inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() == AracnaWebMod.WEB_FLUID) fluid += stack.getCount();
        }
        mc.fontRenderer.drawStringWithShadow("Fluido: " + fluid, x, y + 44, 0xFFFFFF);
    }
}