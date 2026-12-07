package br.com.moddetestes;

import br.com.moddetestes.registry.TestContent;
import net.minecraft.world.item.CreativeModeTabs;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;

@Mod(ModDeTestes.MOD_ID)
public final class ModDeTestes {
    public static final String MOD_ID = "moddetestes";

    public ModDeTestes(IEventBus modEventBus) {
        TestContent.BLOCKS.register(modEventBus);
        TestContent.ITEMS.register(modEventBus);
        modEventBus.addListener(this::addCreativeContents);
    }

    private void addCreativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(TestContent.BLOCO_TESTE_ITEM.get());
            event.accept(TestContent.BLOCO_SEM_COLISAO_ITEM.get());
            event.accept(TestContent.ITEM_TESTE.get());
            event.accept(TestContent.BALDE_VAZIO_TESTE.get());
            event.accept(TestContent.BALDE_COM_AGUA_TESTE.get());
            event.accept(TestContent.FILTRO_BARRO_ITEM.get());
        }
    }
}
