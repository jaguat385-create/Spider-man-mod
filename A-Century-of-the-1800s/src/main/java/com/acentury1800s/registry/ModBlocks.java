package com.acentury1800s.registry;

import com.acentury1800s.ACentury1800s;
import com.acentury1800s.block.ArtisanalWorkbenchBlock;
import com.acentury1800s.block.ClayFilterBlock;
import com.acentury1800s.block.SpringWaterBlock;
import com.acentury1800s.item.EffectDrinkItem;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FlowerBlock;
import net.minecraft.world.effect.MobEffects;
import com.acentury1800s.block.HarmfulCactusBlock;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import com.acentury1800s.effect.ModEffects;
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
    public static final DeferredHolder<Block, Block> FLOR_CACTO = BLOCKS.register("flor_cacto",
            () -> new FlowerBlock(MobEffects.SATURATION, 0, BlockBehaviour.Properties.of().noCollission().instabreak().sound(SoundType.GRASS)));
    public static final DeferredHolder<Block, Block> MANDACARU = BLOCKS.register("mandacaru",
            () -> new HarmfulCactusBlock(BlockBehaviour.Properties.of().strength(0.4F).randomTicks().sound(SoundType.WOOL)));
    public static final DeferredHolder<Block, Block> XIQUE_XIQUE = BLOCKS.register("xique_xique",
            () -> new HarmfulCactusBlock(BlockBehaviour.Properties.of().strength(0.4F).randomTicks().sound(SoundType.WOOL)));

    public static final DeferredHolder<Item, Item> BARRO_ITEM = blockItem("barro", BARRO);
    public static final DeferredHolder<Item, Item> MADEIRA_ITEM = blockItem("madeira", MADEIRA);
    public static final DeferredHolder<Item, Item> FOLHAS_ITEM = blockItem("folhas", FOLHAS);
    public static final DeferredHolder<Item, Item> PEDRA_ITEM = blockItem("pedra", PEDRA);
    public static final DeferredHolder<Item, Item> TERRA_SECA_ITEM = blockItem("terra_seca", TERRA_SECA);
    public static final DeferredHolder<Item, Item> TERRA_RACHADA_ITEM = blockItem("terra_rachada", TERRA_RACHADA);
    public static final DeferredHolder<Item, Item> FLOR_CACTO_ITEM = blockItem("flor_cacto", FLOR_CACTO);
    public static final DeferredHolder<Item, Item> MANDACARU_ITEM = blockItem("mandacaru", MANDACARU);
    public static final DeferredHolder<Item, Item> XIQUE_XIQUE_ITEM = blockItem("xique_xique", XIQUE_XIQUE);
    public static final DeferredHolder<Block, Block> BANCADA_ARTESANAL = BLOCKS.register("bancada_artesanal",
            () -> new ArtisanalWorkbenchBlock(BlockBehaviour.Properties.of().strength(2.0F, 3.0F).sound(SoundType.WOOD)));
    public static final DeferredHolder<Item, Item> BANCADA_ARTESANAL_ITEM = blockItem("bancada_artesanal", BANCADA_ARTESANAL);
    public static final DeferredHolder<Item, Item> CANTARO_VAZIO = ITEMS.register("cantaro_vazio",
            () -> new Item(new Item.Properties().stacksTo(16)));
    public static final DeferredHolder<Item, Item> CANTARO_COM_AGUA = ITEMS.register("cantaro_com_agua",
            () -> new EffectDrinkItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible().build()), ModEffects.ASIA));
    public static final DeferredHolder<Item, Item> CANTARO_COM_AGUA_NASCENTE = ITEMS.register("cantaro_com_agua_nascente",
            () -> new Item(new Item.Properties().stacksTo(1)));
    public static final DeferredHolder<Item, Item> CANTARO_COM_AGUA_FILTRADA = ITEMS.register("cantaro_com_agua_filtrada",
            () -> new EffectDrinkItem(new Item.Properties().stacksTo(1).food(new net.minecraft.world.food.FoodProperties.Builder().nutrition(0).saturationModifier(0).alwaysEdible().build()), null));
    public static final DeferredHolder<Block, Block> FILTRO_BARRO = BLOCKS.register("filtro_barro",
            () -> new ClayFilterBlock(BlockBehaviour.Properties.of().strength(0.8F).sound(SoundType.GRAVEL)));
    public static final DeferredHolder<Item, Item> FILTRO_BARRO_ITEM = blockItem("filtro_barro", FILTRO_BARRO);
    public static final DeferredHolder<Block, Block> NASCENTE = BLOCKS.register("nascente",
            () -> new SpringWaterBlock(BlockBehaviour.Properties.of().strength(100.0F).noLootTable().noCollission().noOcclusion()));
    public static final DeferredHolder<Item, Item> FILTRO_BARRO_QUEBRADO = ITEMS.register("filtro_barro_quebrado",
            () -> new Item(new Item.Properties()));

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
                        output.accept(BANCADA_ARTESANAL_ITEM.get());
                        output.accept(CANTARO_VAZIO.get());
                        output.accept(CANTARO_COM_AGUA.get());
                        output.accept(FILTRO_BARRO_ITEM.get());
                    }).build());

    public static final DeferredHolder<CreativeModeTab, CreativeModeTab> NATUREZA_TAB = TABS.register("natureza_caatinga",
            () -> CreativeModeTab.builder()
                    .title(Component.translatable("itemGroup.acentury1800s.natureza"))
                    .icon(() -> new ItemStack(FOLHAS_ITEM.get()))
                    .displayItems((parameters, output) -> {
                        output.accept(FLOR_CACTO_ITEM.get());
                        output.accept(MANDACARU_ITEM.get());
                        output.accept(XIQUE_XIQUE_ITEM.get());
                    }).build());

    private static DeferredHolder<Item, Item> blockItem(String name, DeferredHolder<Block, Block> block) {
        return ITEMS.register(name, () -> new BlockItem(block.get(), new Item.Properties()));
    }

    private ModBlocks() {}
}