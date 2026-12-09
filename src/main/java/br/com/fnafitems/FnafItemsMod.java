package br.com.fnafitems;

import net.fabricmc.api.ModInitializer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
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
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.EntityBlock;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.minecraft.core.Registry;

import java.util.HashMap;
import java.util.Map;

public class FnafItemsMod implements ModInitializer {
    public static final String MOD_ID = "fnaf_items";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);
    public static final ResourceLocation ALAVANCA_ID = id("alavanca");
    public static final ResourceLocation PORTA_ID = id("porta");
    public static final ResourceLocation LANTERNA_ID = id("lanterna");
    public static final ResourceLocation GRAVETO_ID = id("graveto_vermelho");

    public static final BooleanProperty POWERED = BooleanProperty.create("powered");
    public static final BooleanProperty OPEN = BooleanProperty.create("open");
    public static final DirectionProperty FACING = DirectionProperty.create("facing", Direction.Plane.HORIZONTAL);

    public static Block ALAVANCA;
    public static Block PORTA;
    public static Item ALAVANCA_ITEM;
    public static Item PORTA_ITEM;
    public static Item LANTERNA;
    public static Item GRAVETO_VERMELHO;
    public static SoundEvent SOM_ALAVANCA;
    public static SoundEvent SOM_PORTA;
    public static SoundEvent SOM_LANTERNA;
    public static BlockEntityType<FnafMeshBlockEntity> MESH_BLOCK_ENTITY;

    private static final Map<BlockPos, Long> BLOCK_LOCKS = new HashMap<>();

    private static ResourceLocation id(String path) { return new ResourceLocation(MOD_ID, path); }

    @Override
    public void onInitialize() {
        ALAVANCA = Registry.register(BuiltInRegistries.BLOCK, ALAVANCA_ID,
                new SwitchBlock(BlockBehaviour.Properties.of().mapColor(MapColor.METAL).strength(2.0F).sound(SoundType.METAL).noOcclusion()));
        PORTA = Registry.register(BuiltInRegistries.BLOCK, PORTA_ID,
                new DoorControlBlock(BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(3.0F).sound(SoundType.WOOD).noOcclusion()));
        MESH_BLOCK_ENTITY = Registry.register(BuiltInRegistries.BLOCK_ENTITY_TYPE, id("mesh_block"),
                BlockEntityType.Builder.of(FnafMeshBlockEntity::new, ALAVANCA, PORTA).build(null));

        ALAVANCA_ITEM = Registry.register(BuiltInRegistries.ITEM, ALAVANCA_ID, new BlockItem(ALAVANCA, new Item.Properties()));
        PORTA_ITEM = Registry.register(BuiltInRegistries.ITEM, PORTA_ID, new BlockItem(PORTA, new Item.Properties()));
        LANTERNA = Registry.register(BuiltInRegistries.ITEM, LANTERNA_ID, new FlashlightItem(new Item.Properties().stacksTo(1)));
        GRAVETO_VERMELHO = Registry.register(BuiltInRegistries.ITEM, GRAVETO_ID, new LinkStickItem(new Item.Properties().stacksTo(1)));

        SOM_ALAVANCA = registerSound("alavanca");
        SOM_PORTA = registerSound("porta");
        SOM_LANTERNA = registerSound("lanterna");

        CreativeModeTab tab = CreativeModeTab.builder(CreativeModeTab.Row.TOP, 7)
                .title(Component.translatable("itemGroup.fnaf_items"))
                .icon(() -> { ItemStack icon = new ItemStack(LANTERNA); icon.getOrCreateTag().putBoolean("fnaf_on", true); return icon; })
                .displayItems((parameters, output) -> {
                    output.accept(LANTERNA);
                    output.accept(ALAVANCA_ITEM);
                    output.accept(PORTA_ITEM);
                    output.accept(GRAVETO_VERMELHO);
                }).build();
        Registry.register(BuiltInRegistries.CREATIVE_MODE_TAB, id("fnaf"), tab);
    }

    private static SoundEvent registerSound(String name) {
        ResourceLocation soundId = id(name);
        return Registry.register(BuiltInRegistries.SOUND_EVENT, soundId, SoundEvent.createVariableRangeEvent(soundId));
    }

    static boolean locked(Level level, BlockPos pos, int soundTicks) {
        long now = level.getGameTime();
        Long until = BLOCK_LOCKS.get(pos);
        if (until != null && now < until) return true;
        BLOCK_LOCKS.put(pos.immutable(), now + soundTicks);
        return false;
    }

    private static VoxelShape rotateShape(VoxelShape shape, Direction facing) {
        if (facing == Direction.SOUTH) return shape;
        VoxelShape result = Shapes.empty();
        for (net.minecraft.world.phys.AABB box : shape.toAabbs()) {
            double minX = 1.0D, minZ = 1.0D, maxX = 0.0D, maxZ = 0.0D;
            double[][] corners = {
                    {box.minX, box.minZ}, {box.minX, box.maxZ},
                    {box.maxX, box.minZ}, {box.maxX, box.maxZ}
            };
            for (double[] corner : corners) {
                double x = corner[0], z = corner[1], rx, rz;
                // Match the exact Y rotation used by the block-entity renderer.
                switch (facing) {
                    case WEST -> { rx = z; rz = 1.0D - x; }
                    case NORTH -> { rx = 1.0D - x; rz = 1.0D - z; }
                    case EAST -> { rx = 1.0D - z; rz = x; }
                    default -> { rx = x; rz = z; }
                }
                minX = Math.min(minX, rx); maxX = Math.max(maxX, rx);
                minZ = Math.min(minZ, rz); maxZ = Math.max(maxZ, rz);
            }
            result = Shapes.or(result, Shapes.box(minX, box.minY, minZ, maxX, box.maxY, maxZ));
        }
        return result;
    }

    public static class SwitchBlock extends Block implements EntityBlock {
        public SwitchBlock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(POWERED, false).setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(POWERED, FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection());
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FnafMeshBlockEntity(pos, state); }
        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
        // Collision only: generated from the model's Blockbench bounding_box element.
        private static final VoxelShape LEVER_SHAPE = FnafModelHitboxes.ALAVANCA;
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return rotateShape(LEVER_SHAPE, state.getValue(FACING));
        }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return rotateShape(LEVER_SHAPE, state.getValue(FACING));
        }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            if (!level.isClientSide) {
                if (locked(level, pos, 15)) return InteractionResult.FAIL;
                boolean next = !state.getValue(POWERED);
                level.setBlock(pos, state.setValue(POWERED, next), 3);
                level.playSound(null, pos, SOM_ALAVANCA, SoundSource.BLOCKS, 1.0F, 1.0F);
                if (level instanceof ServerLevel server) {
                    BlockPos target = FnafLinks.get(server).get(pos);
                    if (target != null && server.getBlockState(target).getBlock() instanceof DoorControlBlock) {
                        // OFF abre; ON fecha. A porta sempre acompanha o estado real da alavanca.
                        DoorControlBlock.setFromLever(server, target, !next);
                    }
                }
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
    }

    public static class DoorControlBlock extends Block implements EntityBlock {
        public DoorControlBlock(BlockBehaviour.Properties properties) {
            super(properties);
            registerDefaultState(defaultBlockState().setValue(OPEN, false).setValue(FACING, Direction.NORTH));
        }
        @Override protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) { builder.add(OPEN, FACING); }
        @Override public BlockState getStateForPlacement(BlockPlaceContext context) {
            return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
        }
        @Override public BlockEntity newBlockEntity(BlockPos pos, BlockState state) { return new FnafMeshBlockEntity(pos, state); }
        @Override public RenderShape getRenderShape(BlockState state) { return RenderShape.INVISIBLE; }
        // Collision only: union of the four Blockbench bounding_box elements.
        private static final VoxelShape DOOR_LEAF_SHAPE = FnafModelHitboxes.PORTA;
        @Override public VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? Shapes.empty() : rotateShape(DOOR_LEAF_SHAPE, state.getValue(FACING));
        }
        @Override public VoxelShape getCollisionShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
            return state.getValue(OPEN) ? Shapes.empty() : rotateShape(DOOR_LEAF_SHAPE, state.getValue(FACING));
        }
        @Override public InteractionResult use(BlockState state, Level level, BlockPos pos, Player player, InteractionHand hand, BlockHitResult hit) {
            if (hand != InteractionHand.MAIN_HAND) return InteractionResult.PASS;
            // A porta é controlada exclusivamente pela alavanca conectada.
            return InteractionResult.PASS;
        }
        static void setFromLever(Level level, BlockPos pos, boolean shouldOpen) {
            BlockState state = level.getBlockState(pos);
            if (!(state.getBlock() instanceof DoorControlBlock)) return;
            if (state.getValue(OPEN) == shouldOpen || locked(level, pos, 45)) return;
            level.setBlock(pos, state.setValue(OPEN, shouldOpen), 3);
            level.playSound(null, pos, SOM_PORTA, SoundSource.BLOCKS, 1.0F, 1.0F);
        }
    }

    public static class FlashlightItem extends Item {
        public FlashlightItem(Item.Properties properties) { super(properties); }
        @Override public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            ItemStack stack = player.getItemInHand(hand);
            CompoundTag tag = stack.getOrCreateTag();
            long now = level.getGameTime();
            if (tag.getLong("fnaf_next_use") > now) return InteractionResultHolder.fail(stack);
            // Pequena trava para impedir cliques repetidos durante o som de alternância.
            tag.putLong("fnaf_next_use", now + 6);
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
            boolean leverOn = server.getBlockState(first).getValue(POWERED);
            DoorControlBlock.setFromLever(server, clicked, !leverOn);
            tag.remove("first_x"); tag.remove("first_y"); tag.remove("first_z");
            if (context.getPlayer() != null) context.getPlayer().displayClientMessage(Component.literal("Alavanca conectada à porta!"), true);
            return InteractionResult.CONSUME;
        }
    }
}
