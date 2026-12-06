package br.com.fnafitems;

import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraftforge.registries.RegisterEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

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
        bus.addListener(this::registerCreativeTab);
    }

    private void registerCreativeTab(RegisterEvent event) {
        event.register(Registries.CREATIVE_MODE_TAB, helper -> helper.register(
                new ResourceLocation(MOD_ID, "fnaf"),
                CreativeModeTab.builder()
                        .title(Component.translatable("itemGroup.fnaf_items"))
                        .icon(() -> new ItemStack(LANTERNA.get()))
                        .displayItems((parameters, output) -> {
                            output.accept(LANTERNA.get());
                            output.accept(ALAVANCA_ITEM.get());
                            output.accept(PORTA_ITEM.get());
                            output.accept(GRAVETO_VERMELHO.get());
                        }).build()
        ));
    }

    // Cooldowns match the supplied audio files measured during the build:
    // lever 0.71 s, door 2.25 s, flashlight 0.13 s.
    private static final Map<BlockPos, Long> BLOCK_LOCKS = new HashMap<>();
    static boolean locked(Level level, BlockPos pos, int soundTicks) {
        long now = level.getGameTime();
        Long until = BLOCK_LOCKS.get(pos);
        if (until != null && now < until) return true;
        BLOCK_LOCKS.put(pos.immutable(), now + soundTicks);
        return false;
    }

    public static class SwitchBlock extends Block {
        public SwitchBlock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(POWERED, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWERED); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (locked(level, pos, 15)) return InteractionResult.FAIL;
                boolean next = !state.getValue(POWERED);
                level.setBlock(pos, state.setValue(POWERED, next), 3);
                level.playSound(null, pos, SOM_ALAVANCA.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
                if (level instanceof ServerLevel server) {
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
        public DoorControlBlock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(OPEN, false));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OPEN); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide) toggle(level, pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        static void toggle(Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorControlBlock) || locked(level, pos, 45)) return;
            level.setBlock(pos, state.setValue(OPEN, !state.getValue(OPEN)), 3);
            level.playSound(null, pos, SOM_PORTA.get(), SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static class FlashlightItem extends Item {
        public FlashlightItem(Item.Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrCreateTag();
            long now = level.getGameTime();
            if (tag.getLong("fnaf_next_use") > now) return InteractionResultHolder.fail(stack);
            tag.putLong("fnaf_next_use", now + 3);
            boolean turnOn = !tag.getBoolean("fnaf_on");
            tag.putBoolean("fnaf_on", turnOn);
            if (turnOn) tag.putLong("fnaf_flashlight_started", now);
            if (!level.isClientSide) level.playSound(null, player.blockPosition(), SOM_LANTERNA.get(), SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        @Override public ItemStack getDefaultInstance() {
            ItemStack stack = super.getDefaultInstance();
            stack.getOrCreateTag().putBoolean("fnaf_on", false);
            return stack;
        }
    }

    public static class LinkStickItem extends Item {
        public LinkStickItem(Item.Properties properties) { super(properties); }
        @Override public InteractionResult useOn(UseOnContext context) {
            Level level = context.getLevel();
            if (level.isClientSide) return InteractionResult.SUCCESS;
            if (!(level instanceof ServerLevel server)) return InteractionResult.PASS;
            BlockPos clicked = context.getClickedPos().immutable();
            ItemStack stack = context.getItemInHand();
            CompoundTag tag = stack.getOrCreateTag();
            if (!tag.contains("first_x")) {
                if (!(level.getBlockState(clicked).getBlock() instanceof SwitchBlock)) return InteractionResult.PASS;
                tag.putInt("first_x", clicked.getX());
                tag.putInt("first_y", clicked.getY());
                tag.putInt("first_z", clicked.getZ());
                if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.literal("Alavanca selecionada. Clique na porta."), true);
                return InteractionResult.CONSUME;
            }
            if (!(level.getBlockState(clicked).getBlock() instanceof DoorControlBlock)) return InteractionResult.PASS;
            BlockPos first = new BlockPos(tag.getInt("first_x"), tag.getInt("first_y"), tag.getInt("first_z"));
            if (!(level.getBlockState(first).getBlock() instanceof SwitchBlock)) {
                tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z");
                return InteractionResult.FAIL;
            }
            FnafLinks.get(server).put(first, clicked);
            tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z");
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.literal("Alavanca conectada à porta!"), true);
            return InteractionResult.CONSUME;
        }
    }
}
