package br.com.aracna.webmod.client.gui;

import br.com.aracna.webmod.client.ClientProxy;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import java.io.IOException;

public class GuiWebConfig extends GuiScreen {
    private static final String[] MODES = {"Teia normal", "Teia rápida", "Ponte de teia"};
    @Override public void initGui() {
        this.buttonList.clear();
        int cx = this.width / 2;
        this.buttonList.add(new GuiButton(0, cx - 100, this.height / 2 - 10, 200, 20, "Disparo: " + MODES[ClientProxy.selectedMode]));
        this.buttonList.add(new GuiButton(1, cx - 100, this.height / 2 + 18, 200, 20, "Fechar"));
    }
    @Override protected void actionPerformed(GuiButton button) throws IOException {
        if (button.id == 0) {
            ClientProxy.selectedMode = (ClientProxy.selectedMode + 1) % MODES.length;
            button.displayString = "Disparo: " + MODES[ClientProxy.selectedMode];
        } else if (button.id == 1) this.mc.displayGuiScreen(null);
    }
    @Override public void drawScreen(int mouseX, int mouseY, float partialTicks) {
        this.drawDefaultBackground();
        drawCenteredString(this.fontRenderer, "ARACNA - CONFIGURAÇÃO DO LANÇADOR", this.width / 2, this.height / 2 - 55, 0xFFFFFF);
        drawCenteredString(this.fontRenderer, "Web Swing e Web Zip são habilidades separadas.", this.width / 2, this.height / 2 + 55, 0xBBBBBB);
        super.drawScreen(mouseX, mouseY, partialTicks);
    }
    @Override public boolean doesGuiPauseGame() { return false; }
}