package br.com.aracna.webmod;

import br.com.aracna.webmod.items.ItemWebShooter;
import br.com.aracna.webmod.items.ItemWebGlove;
import br.com.aracna.webmod.proxy.CommonProxy;
import net.minecraft.creativetab.CreativeTabs;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.SidedProxy;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

@Mod(modid = AracnaWebMod.MODID, name = AracnaWebMod.NAME, version = AracnaWebMod.VERSION, acceptedMinecraftVersions = "[1.12.2]")
@Mod.EventBusSubscriber(modid = AracnaWebMod.MODID)
public class AracnaWebMod {
    public static final String MODID = "aracna_webmod";
    public static final String NAME = "Aracna Web Mod";
    public static final String VERSION = "0.3.0";
    public static AracnaWebMod instance;

    public static final CreativeTabs TAB = new CreativeTabs("aracna_webmod") {
        @Override public ItemStack createIcon() { return new ItemStack(WEB_SHOOTER); }
    };

    @SidedProxy(clientSide = "br.com.aracna.webmod.client.ClientProxy", serverSide = "br.com.aracna.webmod.proxy.CommonProxy")
    public static CommonProxy proxy;

    public static Item WEB_SHOOTER;
    public static Item WEB_GLOVE;
    public static Item WEB_FLUID;

    @Mod.EventHandler public void preInit(FMLPreInitializationEvent event) { instance = this; br.com.aracna.webmod.gameplay.WebGameplay.register(); proxy.preInit(); }
    @Mod.EventHandler public void init(FMLInitializationEvent event) { proxy.init(); }

    @SubscribeEvent
    public static void registerItems(RegistryEvent.Register<Item> event) {
        WEB_SHOOTER = new ItemWebShooter().setRegistryName(MODID, "web_shooter").setTranslationKey(MODID + ".web_shooter").setCreativeTab(TAB).setMaxStackSize(1);
        WEB_GLOVE = new ItemWebGlove().setRegistryName(MODID, "web_glove").setTranslationKey(MODID + ".web_glove").setCreativeTab(TAB);
        WEB_FLUID = new Item().setRegistryName(MODID, "web_fluid").setTranslationKey(MODID + ".web_fluid").setCreativeTab(TAB).setMaxStackSize(16);
        event.getRegistry().registerAll(WEB_SHOOTER, WEB_GLOVE, WEB_FLUID);
    }
}
