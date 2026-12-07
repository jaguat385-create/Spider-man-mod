package com.acentury1800s.registry;

import com.acentury1800s.ACentury1800s;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class ModBlocks {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ACentury1800s.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ACentury1800s.MOD_ID);
    public static final DeferredRegister<CreativeModeTab> TABS =
            DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ACentury1800s.MOD_ID);

    public static final DeferredHolder<Block, Block> BARRO = BLOCKS.register("barro",
            () -> new Block(BlockBehaviour.Properties.of().strength(1.5F, 3.0F)));
    public static final DeferredHolder<Block, Block> MADEIRA = BLOCKS.register("madeira",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 3.0F)));
    public static final DeferredHolder<Block, Block> FOLHAS = BLOCKS.register("folhas",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.2F).noOcclusion()));
    public static final DeferredHolder<Block, Block> PEDRA = BLOCKS.register("pedra",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F)));
    public static final DeferredHolder<Block, Block> TERRA_SECA = BLOCKS.register("terra_seca",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.6F)));
    public static final DeferredHolder<Block, Block> TERRA_RACHADA = BLOCKS.register("terra_rachada",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.6F)));

    public static final DeferredHolder<Item, Item> BARRO_ITEM = blockItem("barro", BARRO);
    public static final DeferredHolder<Item, Item> MADEIRA_ITEM = blockItem("madeira", MADEIRA);
    public static final DeferredHolder<Item, Item> FOLHAS_ITEM = blockItem("folhas", FOLHAS);
    public static final DeferredHolder<Item, Item> PEDRA_ITEM = blockItem("pedra", PEDRA);
    public static final DeferredHolder<Item, Item> TERRA_SECA_ITEM = blockItem("terra_seca", TERRA_SECA);
    public static final DeferredHolder<Item, Item> TERRA_RACHADA_ITEM = blockItem("terra_rachada", TERRA_RACHADA);

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> CAATINGA_TAB = TABS.register("caatinga",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.acentury1800s"))
                    .icon(() -> new ItemStack(TERRA_SECA_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(BARRO_ITEM.get());
                        output.accept(MADEIRA_ITEM.get());
                        output.accept(FOLHAS_ITEM.get());
                        output.accept(PEDRA_ITEM.get());
                        output.accept(TERRA_SECA_ITEM.get());
                        output.accept(TERRA_RACHADA_ITEM.get());
                    }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NATUREZA_TAB = TABS.register("natureza_caatinga",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.acentury1800s.natureza"))
                    .icon(() -> new ItemStack(FOLHAS_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        // Vegetação, cactos, árvores e frutos da Caatinga serão adicionados aqui.
                    }).build());

    private static DeferredHolder<Item, Item> blockItem(String name, DeferredHolder<Block, Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private ModBlocks() {}
}