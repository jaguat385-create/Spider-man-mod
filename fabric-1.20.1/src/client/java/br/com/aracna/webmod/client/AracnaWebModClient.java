package br.com.aracna.webmod.client;
import br.com.aracna.webmod.AracnaWebMod;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keybinding.v1.KeyBindingHelper;
import net.fabricmc.fabric.api.client.rendering.v1.HudRenderCallback;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.client.util.InputUtil;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.HitResult;
import net.minecraft.particle.ParticleTypes;
import net.minecraft.util.math.Vec3d;
import org.lwjgl.glfw.GLFW;

public class AracnaWebModClient implements ClientModInitializer {
 public static boolean launcherActive, cinematicMode, swinging;
 public static int selectedMode, fluidTick, animationTicks, zipCooldown;
 public static Vec3d swingAnchor;
 public static double ropeLength;
 public static final String[] MODES={"Web Swing","Web Zip"};
 private static KeyBinding toggleLauncher,nextMode,fireWeb,cinematic,openPanel;
 public void onInitializeClient(){
  toggleLauncher=key("key.aracna_webmod.toggle",GLFW.GLFW_KEY_G);
  nextMode=key("key.aracna_webmod.next_mode",GLFW.GLFW_KEY_V);
  fireWeb=key("key.aracna_webmod.fire",GLFW.GLFW_KEY_R);
  cinematic=key("key.aracna_webmod.cinematic",GLFW.GLFW_KEY_F8);
  openPanel=key("key.aracna_webmod.panel",GLFW.GLFW_KEY_P);
  ClientTickEvents.END_CLIENT_TICK.register(client->{
   if(client.player==null||client.world==null)return;
   PlayerEntity p=client.player;
   while(toggleLauncher.wasPressed()){
    if(hasItem(p,AracnaWebMod.WEB_SHOOTER)){launcherActive=!launcherActive;if(!launcherActive)stopSwing();p.sendMessage(Text.literal(launcherActive?"§cLançador ativado":"§7Lançador desativado"),true);}
    else p.sendMessage(Text.literal("§eEquipe o Lançador de Teia primeiro."),true);
   }
   while(nextMode.wasPressed()){selectedMode=(selectedMode+1)%MODES.length;p.sendMessage(Text.literal("§cARACNA §8» §f"+MODES[selectedMode]),true);}
   while(fireWeb.wasPressed()){if(!launcherActive||!hasFluid(p)){p.sendMessage(Text.literal("§cLançador desligado ou sem fluido!"),true);continue;}if(selectedMode==0)toggleSwing(client);else webZip(client);}
   while(cinematic.wasPressed()){cinematicMode=!cinematicMode;client.options.setHudHidden(cinematicMode);}
   while(openPanel.wasPressed())client.setScreen(new AracnaControlScreen());
   if(swinging)tickSwing(client);if(animationTicks>0)animationTicks--;if(zipCooldown>0)zipCooldown--;
  });
  HudRenderCallback.EVENT.register((draw,delta)->{
   MinecraftClient c=MinecraftClient.getInstance();if(c.player==null||!hasItem(c.player,AracnaWebMod.WEB_SHOOTER))return;
   int x=10,y=10;draw.fill(x-5,y-5,x+166,y+76,0xC910111A);draw.fill(x-5,y-5,x+166,y-3,0xFFE53945);
   draw.drawText(c.textRenderer,"ARACNA  /  WEB SYSTEM",x,y,0xFFFF5964,true);
   draw.drawText(c.textRenderer,"MODO  "+MODES[selectedMode],x,y+15,0xFFFFFFFF,true);
   draw.drawText(c.textRenderer,"G  Lançador     V  Alternar modo",x,y+31,0xFFD7D7E0,true);
   draw.drawText(c.textRenderer,"R  Usar teia      P  Interface",x,y+44,0xFFD7D7E0,true);
   draw.drawText(c.textRenderer,"FLUIDO  "+fluidPercent(c.player)+"%",x,y+58,0xFF80D8FF,true);
  });
 }
 private static KeyBinding key(String t,int k){return KeyBindingHelper.registerKeyBinding(new KeyBinding(t,InputUtil.Type.KEYSYM,k,"category.aracna_webmod.controls"));}
 private static void toggleSwing(MinecraftClient c){
  PlayerEntity p=c.player;if(swinging){stopSwing();p.swingHand(Hand.MAIN_HAND);p.sendMessage(Text.literal("§7Teia liberada!"),true);return;}
  HitResult hit=p.raycast(32,1.0F,false);if(hit.getType()!=HitResult.Type.BLOCK){p.sendMessage(Text.literal("§eMire em um bloco para prender a teia."),true);return;}
  swingAnchor=hit.getPos();Vec3d body=p.getPos().add(0,p.getHeight()*0.65,0);ropeLength=Math.max(3,body.distanceTo(swingAnchor));swinging=true;animationTicks=12;p.swingHand(Hand.MAIN_HAND);
 }
 private static void tickSwing(MinecraftClient c){
  PlayerEntity p=c.player;if(swingAnchor==null||!hasFluid(p)){stopSwing();return;}
  Vec3d body=p.getPos().add(0,p.getHeight()*0.65,0),offset=body.subtract(swingAnchor);double d=offset.length();if(d<0.001)return;
  Vec3d radial=offset.normalize(),v=p.getVelocity().add(0,-0.035,0);v=v.subtract(radial.multiply(v.dotProduct(radial)));
  if(d>ropeLength)p.setPosition(p.getPos().subtract(radial.multiply(d-ropeLength)));
  p.setVelocity(v);p.velocityModified=true;\n  Vec3d hand=p.getEyePos().add(p.getRotationVec(1.0F).multiply(-0.35));\n  for(int i=1;i<=8;i++){double t=i/9.0;Vec3d point=hand.lerp(swingAnchor,t);c.world.addParticle(ParticleTypes.SNOWFLAKE,point.x,point.y,point.z,0,0,0);}\n  if(++fluidTick>=20){fluidTick=0;consumeFluid(p,1);}
 }
 private static void webZip(MinecraftClient c){
  PlayerEntity p=c.player;if(zipCooldown>0){p.sendMessage(Text.literal("§7Web Zip recarregando..."),true);return;}HitResult hit=p.raycast(40,1.0F,false);
  Vec3d target=hit.getType()==HitResult.Type.BLOCK?hit.getPos():p.getEyePos().add(p.getRotationVec(1).multiply(24));
  Vec3d dir=target.subtract(p.getPos().add(0,p.getHeight()*0.5,0)).normalize();
  Vec3d impulse=p.getVelocity().add(dir.multiply(1.35)).add(0,0.10,0);\n  if(impulse.length()>1.85)impulse=impulse.normalize().multiply(1.85);\n  p.setVelocity(impulse);p.velocityModified=true;p.swingHand(Hand.MAIN_HAND);animationTicks=10;zipCooldown=20;consumeFluid(p,4);
 }
 private static void stopSwing(){swinging=false;swingAnchor=null;fluidTick=0;}
 private static boolean hasItem(PlayerEntity p,net.minecraft.item.Item i){return p.getMainHandStack().isOf(i)||p.getOffHandStack().isOf(i);}
 private static ItemStack findFluid(PlayerEntity p){for(int i=0;i<p.getInventory().size();i++){ItemStack s=p.getInventory().getStack(i);if(s.isOf(AracnaWebMod.WEB_FLUID)&&s.getDamage()<s.getMaxDamage())return s;}return ItemStack.EMPTY;}
 private static boolean hasFluid(PlayerEntity p){return !findFluid(p).isEmpty();}
 private static void consumeFluid(PlayerEntity p,int n){ItemStack s=findFluid(p);if(!s.isEmpty())s.damage(n,p,e->e.sendToolBreakStatus(Hand.MAIN_HAND));}
 public static int fluidPercent(PlayerEntity p){if(p==null)return 0;ItemStack s=findFluid(p);return s.isEmpty()?0:100-s.getDamage()*100/Math.max(1,s.getMaxDamage());}
}