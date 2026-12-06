package br.com.aracna.webmod.client;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;
public class AracnaControlScreen extends Screen {
 private int page;
 public AracnaControlScreen(){super(Text.literal("ARACNA WEB SYSTEM"));}
 protected void init(){
  int x=width/2-118,y=height/2-78;
  addDrawableChild(ButtonWidget.builder(Text.literal("HABILIDADES"),b->{page=0;clearAndInit();}).dimensions(x,y,112,20).build());
  addDrawableChild(ButtonWidget.builder(Text.literal("CONFIGURAÇÕES"),b->{page=1;clearAndInit();}).dimensions(x+124,y,112,20).build());
  if(page==0){
   addDrawableChild(ButtonWidget.builder(Text.literal("WEB SWING  [R]"),b->{AracnaWebModClient.selectedMode=0;close();}).dimensions(x,y+36,236,22).build());
   addDrawableChild(ButtonWidget.builder(Text.literal("WEB ZIP  [R]"),b->{AracnaWebModClient.selectedMode=1;close();}).dimensions(x,y+64,236,22).build());
  }else{
   addDrawableChild(ButtonWidget.builder(Text.literal("Alternar lançador  [G]"),b->close()).dimensions(x,y+36,236,22).build());
   addDrawableChild(ButtonWidget.builder(Text.literal("Modo cinematográfico  [F8]"),b->close()).dimensions(x,y+64,236,22).build());
  }
  addDrawableChild(ButtonWidget.builder(Text.literal("FECHAR"),b->close()).dimensions(x+68,y+112,100,20).build());
 }
 private void clearAndInit(){clearChildren();init();}
 public void render(DrawContext c,int mx,int my,float d){
  renderBackground(c);int x=width/2-128,y=height/2-96;c.fill(x,y,x+256,y+184,0xF20B0D14);c.fill(x,y,x+256,y+3,0xFFE53945);
  c.drawCenteredTextWithShadow(textRenderer,"ARACNA  /  WEB SYSTEM",width/2,y+12,0xFFFF5964);
  c.drawCenteredTextWithShadow(textRenderer,page==0?"SELECIONE UMA HABILIDADE":"PAINEL DE CONTROLE",width/2,y+28,0xFFE5E7EF);
  c.drawCenteredTextWithShadow(textRenderer,"FLUIDO: "+AracnaWebModClient.fluidPercent(client.player)+"%",width/2,y+158,0xFF80D8FF);super.render(c,mx,my,d);
 }
 public boolean shouldPause(){return false;}
}
