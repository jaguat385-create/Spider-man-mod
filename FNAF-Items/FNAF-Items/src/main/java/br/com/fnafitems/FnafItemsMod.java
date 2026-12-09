package br.com.fnafitems;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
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
import net.minecraft.world.item.*;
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
import net.minecraft.core.Registry;
import net.minecraft.world.level.saveddata.SavedData;

import java.util.HashMap;
import java.util.Map;

public class FnafItemsMod implements ModInitializer {
    public static final String MOD_ID = "fnaf_items";
    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");

    public static final Block ALAVANCA = new SwitchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion());
    public static final Block PORTA = new DoorControlBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F).sound(SoundType.WOOD).noOcclusion());
    public static final Item ALAVANCA_ITEM = new BlockItem(ALAVANCA, new Item.Properties());
    public static final Item PORTA_ITEM = new BlockItem(PORTA, new Item.Properties());
    public static final Item LANTERNA = new FlashlightItem(new Item.Properties().stacksTo(1));
    public static final Item GRAVETO_VERMELHO = new LinkStickItem(new Item.Properties().stacksTo(1));
    public static final SoundEvent SOM_ALAVANCA = sound("alavanca");
    public static final SoundEvent SOM_PORTA = sound("porta");
    public static final SoundEvent SOM_LANTERNA = sound("lanterna");

    private static SoundEvent sound(String name) {
        return SoundEvent.createVariableRangeEvent(new ResourceLocation(MOD_ID, name));
    }

    @Override
    public void onInitialize() {
        Registry.register(Registries.BLOCK, id("alavanca"), ALAVANCA);
        Registry.register(Registries.BLOCK, id("porta"), PORTA);
        Registry.register(Registries.ITEM, id("alavanca"), ALAVANCA_ITEM);
        Registry.register(Registries.ITEM, id("porta"), PORTA_ITEM);
        Registry.register(Registries.ITEM, id("lanterna"), LANTERNA);
        Registry.register(Registries.ITEM, id("graveto_vermelho"), GRAVETO_VERMELHO);
        Registry.register(Registries.SOUND_EVENT, id("alavanca"), SOM_ALAVANCA);
        Registry.register(Registries.SOUND_EVENT, id("porta"), SOM_PORTA);
        Registry.register(Registries.SOUND_EVENT, id("lanterna"), SOM_LANTERNA);
        Registry.register(Registries.CREATIVE_MODE_TAB, id("fnaf"),
                CreativeModeTab.builder().title(Component.translatable("itemGroup.fnaf_items"))
                        .icon(() -> new ItemStack(LANTERNA))
                        .displayItems((parameters, output) -> {
                            output.accept(LANTERNA); output.accept(ALAVANCA_ITEM);
                            output.accept(PORTA_ITEM); output.accept(GRAVETO_VERMELHO);
                        }).build());
        UseBlockCallback.EVENT.register((player, level, hand, hit) -> {
            if (hand != InteractionHand.MAIN_HAND || level.isClientSide) return InteractionResult.PASS;
            BlockState state = level.getBlockState(hit.getBlockPos());
            if (state.getBlock() instanceof SwitchBlock || state.getBlock() instanceof DoorControlBlock)
                return state.use(level, player, hand, hit);
            return InteractionResult.PASS;
        });
    }

    public static ResourceLocation id(String path) { return new ResourceLocation(MOD_ID, path); }

    private static final Map<BlockPos, Long> BLOCK_LOCKS = new HashMap<>();
    static boolean locked(Level level, BlockPos pos, int soundTicks) {
        long now = level.getGameTime();
        Long until = BLOCK_LOCKS.get(pos);
        if (until != null && now < until) return true;
        BLOCK_LOCKS.put(pos.immutable(), now + soundTicks);
        return false;
    }

    public static class SwitchBlock extends Block {
        public SwitchBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(POWERED, false)); }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWERED); }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (locked(level, pos, 15)) return InteractionResult.FAIL;
                boolean next = !state.getValue(POWERED);
                level.setBlock(pos, state.setValue(POWERED, next), 3);
                level.playSound(null, pos, SOM_ALAVANCA, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (level instanceof ServerLevel server) {
                    BlockPos target = FnafLinks.get(server).get(pos);
                    if (target != null && server.getBlockState(target).getBlock() instanceof DoorControlBlock)
                        DoorControlBlock.toggle(server, target);
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class DoorControlBlock extends Block {
        public DoorControlBlock(Properties properties) { super(properties); registerDefaultState(defaultBlockState().setValue(OPEN, false)); }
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
            level.playSound(null, pos, SOM_PORTA, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static class FlashlightItem extends Item {
        public FlashlightItem(Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrCreateTag();
            long now = level.getGameTime();
            if (tag.getLong("fnaf_next_use") > now) return InteractionResultHolder.fail(stack);
            tag.putLong("fnaf_next_use", now + 3);
            boolean turnOn = !tag.getBoolean("fnaf_on");
            tag.putBoolean("fnaf_on", turnOn);
            if (turnOn) tag.putLong("fnaf_flashlight_started", now);
            if (!level.isClientSide) level.playSound(null, player.blockPosition(), SOM_LANTERNA, SoundSource.PLAYERS, 1.0F, 1.0F);
            return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
        }
        @Override public ItemStack getDefaultInstance() {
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
                if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.literal("Alavanca selecionada. Clique na porta."), true);
                return InteractionResult.CONSUME;
            }
            if (!(level.getBlockState(clicked).getBlock() instanceof DoorControlBlock)) return InteractionResult.PASS;
            BlockPos first = new BlockPos(tag.getInt("first_x"), tag.getInt("first_y"), tag.getInt("first_z"));
            if (!(level.getBlockState(first).getBlock() instanceof SwitchBlock)) {
                tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z"); return InteractionResult.FAIL;
            }
            FnafLinks.get(server).put(first, clicked);
            tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z");
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.literal("Alavanca conectada à porta!"), true);
            return InteractionResult.CONSUME;
        }
    }
}
