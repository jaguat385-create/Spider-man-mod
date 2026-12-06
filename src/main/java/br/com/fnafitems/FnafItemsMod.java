package br.com.fnafitems;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.event.CreativeModeTabEvent;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTab.Builder;
import net.minecraft.world.item.CreativeModeTab.DisplayItemsGenerator;
import net.minecraft.world.item.CreativeModeTab.TabVisibility;
import net.minecraft.world.item.CreativeModeTab.Output;
import net.minecraft.world.item.CreativeModeTab.Row;
import net.minecraft.world.item.CreativeModeTab.Type;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.BlockBehaviour.Properties;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Item;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraftforge.registries.RegistryObject;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import java.util.HashMap;
import java.util.Map;

@Mod(FnafItemsMod.MOD_ID)
public class FnafItemsMod {
    public static final String MOD_ID = "fnaf_items";
    public static final DeferredRegister<Block> BLOCKS = DeferredRegister.create(ForgeRegistries.BLOCKS, MOD_ID);
    public static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final DeferredRegister<SoundEvent> SOUNDS = DeferredRegister.create(ForgeRegistries.SOUND_EVENTS, MOD_ID);

    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public static final RegistryObject<Block> ALAVANCA = BLOCKS.register("alavanca",
            () -> new SwitchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()));
    public static final RegistryObject<Block> PORTA = BLOCKS.register("porta",
            () -> new DoorControlBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F).sound(SoundType.WOOD).noOcclusion()));

    public static final RegistryObject<Item> ALAVANCA_ITEM = ITEMS.register("alavanca",
            () -> new BlockItem(ALAVANCA.get(), new Item.Properties()));
    public static final RegistryObject<Item> PORTA_ITEM = ITEMS.register("porta",
            () -> new BlockItem(PORTA.get(), new Item.Properties()));
    public static final RegistryObject<Item> LANTERNA = ITEMS.register("lanterna", () -> new FlashlightItem(new Item.Properties().stacksTo(1)));
    public static final RegistryObject<Item> GRAVETO_VERMELHO = ITEMS.register("graveto_vermelho", () -> new LinkStickItem(new Item.Properties().stacksTo(1)));

    public static final RegistryObject<SoundEvent> SOM_ALAVANCA = sound("alavanca");
    public static final RegistryObject<SoundEvent> SOM_PORTA = sound("porta");
    public static final RegistryObject<SoundEvent> SOM_LANTERNA = sound("lanterna");

    private static RegistryObject<SoundEvent> sound(String name) {
        ResourceLocation id = new ResourceLocation(MOD_ID, name);
        return SOUNDS.register(name, () -> SoundEvent.createVariableRangeEvent(id));
    }

    public FnafItemsMod() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        BLOCKS.register(bus);
        ITEMS.register(bus);
        SOUNDS.register(bus);
        bus.addListener(this::addCreative);
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(LANTERNA);
            event.accept(GRAVETO_VERMELHO);
        }
        if (event.getTabKey() == CreativeModeTabs.REDSTONE_BLOCKS) {
            event.accept(ALAVANCA_ITEM);
            event.accept(PORTA_ITEM);
        }
    }

    private static final Map<BlockPos, Long> BLOCK_LOCKS = new HashMap<>();
    static boolean locked(Level level, BlockPos pos, int ticks) {
        long now = level.getGameTime();
        Long until = BLOCK_LOCKS.get(pos);
        if (until != null && now < until) return true;
        BLOCK_LOCKS.put(pos.immutable(), now + ticks);
        return false;
    }

    public static class SwitchBlock extends Block {
        public SwitchBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(POWERED, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWERED); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide) {
                if (locked(level, pos, 18)) return InteractionResult.FAIL;
                boolean next = !state.getValue(POWERED);
                level.setBlock(pos, state.setValue(POWERED, next), 3);
                level.playSound(null, pos, SOM_ALAVANCA.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                if (next && level instanceof ServerLevel server) {
                    BlockPos target = FnafLinks.get(server).get(pos);
                    if (target != null && server.getBlockState(target).getBlock() instanceof DoorControlBlock) {
                        DoorControlBlock.toggle(server, target);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class DoorControlBlock extends Block {
        public DoorControlBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OPEN); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (!level.isClientSide) toggle(level, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        static void toggle(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorControlBlock) || locked(level, pos, 30)) return;
            level.setBlock(pos, state.setValue(OPEN, !state.getValue(OPEN)), 3);
            level.playSound(null, pos, SOM_PORTA.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static class FlashlightItem extends Item {
        public FlashlightItem(Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrCreateTag();
            long now = level.getGameTime();
            if (tag.getLong("fnaf_next_use") > now) return InteractionResultHolder.fail(stack);
            tag.putLong("fnaf_next_use", now + 16);
            boolean on = !tag.getBoolean("fnaf_on");
            tag.putBoolean("fnaf_on", on);
            if (!level.isClientSide) level.playSound(null, player.blockPosition(), SOM_LANTERNA.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        @Override public net.minecraft.world.item.ItemStack getDefaultInstance() {
            ItemStack stack = super.getDefaultInstance();
            stack.getOrCreateTag().putBoolean("fnaf_on", false);
            return stack;
        }
    }

    public static class LinkStickItem extends Item {
        public LinkStickItem(Properties properties) { super(properties); }
        @Override public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;
            BlockPos clicked = context.getClickedPos().immutable();
            ItemStack stack = context.getItemInHand();
            CompoundTag tag = stack.getOrCreateTag();
            if (!tag.contains("first_x")) {
                if (!(level.getBlockState(clicked).getBlock() instanceof SwitchBlock)) return InteractionResult.PASS;
                tag.putInt("first_x", clicked.getX()); tag.putInt("first_y", clicked.getY()); tag.putInt("first_z", clicked.getZ());
                context.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.literal("Alavanca selecionada. Clique na porta."), true);
                return InteractionResult.CONSUME;
            }
            if (!(level.getBlockState(clicked).getBlock() instanceof DoorControlBlock)) return InteractionResult.PASS;
            BlockPos first = new BlockPos(tag.getInt("first_x"), tag.getInt("first_y"), tag.getInt("first_z"));
            if (!(level.getBlockState(first).getBlock() instanceof SwitchBlock)) { tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z"); return InteractionResult.FAIL; }
            FnafLinks.get(server).put(first, clicked);
            tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z");
            context.getPlayer().displayClientMessage(net.minecraft.network.chat.Component.literal("Alavanca conectada à porta!"), true);
            return InteractionResult.CONSUME;
        }
    }
}
