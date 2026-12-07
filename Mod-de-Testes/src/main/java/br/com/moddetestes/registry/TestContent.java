package br.com.moddetestes.registry;

import br.com.moddetestes.ModDeTestes;
import br.com.moddetestes.block.FiltroBarroBlock;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

public final class TestContent {
    public static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ModDeTestes.MOD_ID);
    public static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ModDeTestes.MOD_ID);

    public static final DeferredHolder<Block, Block> BLOCO_TESTE = BLOCKS.register(
            "bloco_teste",
            () -> new Block(BlockBehaviour.Properties.of().strength(2.0F, 6.0F))
    );
    public static final DeferredHolder<Block, Block> BLOCO_SEM_COLISAO = BLOCKS.register(
            "bloco_sem_colisao",
            () -> new Block(BlockBehaviour.Properties.of().strength(0.5F).noCollission())
    );
    public static final DeferredHolder<Block, Block> FILTRO_BARRO = BLOCKS.register(
            "filtro_barro",
            () -> new FiltroBarroBlock(BlockBehaviour.Properties.of().strength(1.5F).noOcclusion())
    );
    public static final DeferredHolder<Item, Item> BLOCO_TESTE_ITEM = ITEMS.register(
            "bloco_teste", () -> new BlockItem(BLOCO_TESTE.get(), new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> BLOCO_SEM_COLISAO_ITEM = ITEMS.register(
            "bloco_sem_colisao", () -> new BlockItem(BLOCO_SEM_COLISAO.get(), new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> FILTRO_BARRO_ITEM = ITEMS.register(
            "filtro_barro", () -> new BlockItem(FILTRO_BARRO.get(), new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> ITEM_TESTE = ITEMS.register(
            "item_teste", () -> new Item(new Item.Properties())
    );
    public static final DeferredHolder<Item, Item> BALDE_VAZIO_TESTE = ITEMS.register(
            "balde_vazio_teste", () -> new Item(new Item.Properties().stacksTo(1))
    );
    public static final DeferredHolder<Item, Item> BALDE_COM_AGUA_TESTE = ITEMS.register(
            "balde_com_agua_teste", () -> new Item(new Item.Properties().stacksTo(1))
    );

    private TestContent() {}
}
