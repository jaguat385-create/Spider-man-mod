package br.com.aracna.webmod.client.gui;

import br.com.aracna.webmod.AracnaWebMod;
import br.com.aracna.webmod.client.ClientProxy;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import java.io.IOException;

public class GuiWebConfig extends GuiScreen {
    private static final String[] MODES = {"Teia normal", "Teia rápida", "Ponte de teia"};
    private int page = 0;

    @Override public void initGui() { rebuildButtons(); }
    private void rebuildButtons() {
        this.buttonList.clear();
        int cx = this.width / 2;
        this.buttonList.add(new GuiButton(10, cx - 154, this.height / 2 + 72, 100, 20, "Equipamentos"));
        this.buttonList.add(new GuiButton(11, cx - 50, this.height / 2 + 72, 100, 20, "Lançador"));
        this.buttonList.add(new GuiButton(12, cx + 54, this.height / 2 + 72, 100, 20, "Habilidades"));
        if (page == 1) this.buttonList.add(new GuiButton(0, cx - 100, this.height / 2 + 38, 200, 20, "Disparo: " + MODES[ClientProxy.selectedMode]));
        this.buttonList.add(new GuiButton(1, cx - 45, this.height / 2 + 98, 90, 20, "Fechar"));
    }

    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 10) page = 0;
        else if (button.id == 11) page = 1;
        else if (button.id == 12) page = 2;
        else if (button.id == 0) ClientProxy.selectedMode = (ClientProxy.selectedMode + 1) % MODES.length;
        else if (button.id == 1) { this.mc.displayGuiScreen(null); return; }
        rebuildButtons();
    }

    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        drawDefaultBackground();
        int cx = this.width / 2;
        drawCenteredString(this.fontRenderer, "ARACNA WEB SYSTEM", cx, 18, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, "Painel de equipamentos e habilidades", cx, 31, 0x9DDFFF);
        if (page == 0) {
            drawCenteredString(this.fontRenderer, "EQUIPAMENTOS", cx, 54, 0xFFFFFF);
            renderItem(new ItemStack(AracnaWebMod.WEB_SHOOTER), cx - 105, 83);
            renderItem(new ItemStack(AracnaWebMod.WEB_GLOVE), cx - 8, 83);
            renderItem(new ItemStack(AracnaWebMod.WEB_FLUID), cx + 89, 83);
            drawCenteredString(this.fontRenderer, "Lançador de Teia", cx - 82, 119, 0xFFFFFF);
            drawCenteredString(this.fontRenderer, "Luva de Teia", cx + 15, 119, 0xFFFFFF);
            drawCenteredString(this.fontRenderer, "Fluido de Teia", cx + 112, 119, 0xFFFFFF);
            drawCenteredString(this.fontRenderer, "Use o fluido para recarregar automaticamente o cartucho.", cx, 143, 0xBBBBBB);
            drawCenteredString(this.fontRenderer, "Clique com a Luva na mão para equipar ou guardar.", cx, 155, 0xBBBBBB);
        } else if (page == 1) {
            drawCenteredString(this.fontRenderer, "CONFIGURAÇÃO DO LANÇADOR", cx, 56, 0xFFFFFF);
            drawCenteredString(this.fontRenderer, "Escolha o tipo de disparo; Swing e Zip não são munição.", cx, 74, 0xBBBBBB);
            ItemStack launcher = mc.player.getHeldItemMainhand().getItem() == AracnaWebMod.WEB_SHOOTER ? mc.player.getHeldItemMainhand() : mc.player.getHeldItemOffhand();
            int ammo = 0;
            if (!launcher.isEmpty() && launcher.getTagCompound() != null) ammo = launcher.getTagCompound().getInteger("aracna_ammo");
            drawCenteredString(this.fontRenderer, "Cartucho: " + ammo + " / 20", cx, 112, 0x9DFFB1);
            drawCenteredString(this.fontRenderer, "Fluido no inventário recarrega 20 disparos.", cx, 128, 0xBBBBBB);
        } else {
            drawCenteredString(this.fontRenderer, "HABILIDADES INDEPENDENTES", cx, 56, 0xFFFFFF);
            drawCenteredString(this.fontRenderer, "Z  -  Web Swing: balanço por corda e agachar para se pendurar.", cx, 84, 0xD8F5FF);
            drawCenteredString(this.fontRenderer, "X  -  Web Zip: impulso em direção ao ponto mirado.", cx, 102, 0xD8F5FF);
            drawCenteredString(this.fontRenderer, "Agachar junto a uma parede para escalar.", cx, 120, 0xD8F5FF);
            drawCenteredString(this.fontRenderer, "F8 - Modo cinematográfico.", cx, 138, 0xBBBBBB);
        }
        super.drawScreen(mouseX, mouseY, partialTicks);
    }

    private void renderItem(ItemStack stack, int x, int y) {
        if (stack.isEmpty()) return;
        net.minecraft.client.renderer.RenderHelper.enableGUIStandardItemLighting();
        net.minecraft.client.renderer.GlStateManager.pushMatrix();
        net.minecraft.client.renderer.GlStateManager.translate(x + 8.0F, y + 8.0F, 0.0F);
        net.minecraft.client.renderer.GlStateManager.rotate((System.currentTimeMillis() / 35L) % 360L, 0.0F, 1.0F, 0.0F);
        net.minecraft.client.renderer.GlStateManager.translate(-8.0F, -8.0F, 0.0F);
        this.itemRender.renderItemAndEffectIntoGUI(stack, 0, 0);
        this.itemRender.renderItemOverlays(this.fontRenderer, stack, 0, 0);
        net.minecraft.client.renderer.GlStateManager.popMatrix();
        net.minecraft.client.renderer.RenderHelper.disableStandardItemLighting();
    }
    @Override public boolean doesGuiPauseGame() { return false; }
}