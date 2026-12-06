package br.com.aracna.webmod;

import net.fabricmc.api.ModInitializer;
import net.minecraft.item.Item;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;

public class AracnaWebMod implements ModInitializer {
    public static final String MOD_ID = "aracna_webmod";

    public static final Item WEB_SHOOTER = register("web_shooter",
            new Item(new Item.Settings().maxCount(1)));
    public static final Item WEB_GLOVE = register("web_glove",
            new Item(new Item.Settings().maxCount(1)));

    private static Item register(String name, Item item) {
        return Registry.register(Registries.ITEM, new Identifier(MOD_ID, name), item);
    }

    @Override
    public void onInitialize() {
        // Registro dos itens. As mecânicas de teia serão adicionadas nas próximas etapas.
    }
}
