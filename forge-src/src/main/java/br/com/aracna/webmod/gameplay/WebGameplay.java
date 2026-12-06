package br.com.aracna.webmod.gameplay;

import br.com.aracna.webmod.AracnaWebMod;
import io.netty.buffer.ByteBuf;
import net.minecraft.block.Block;
import net.minecraft.block.BlockWeb;
import net.minecraft.block.material.Material;
import net.minecraft.entity.Entity;
import net.minecraft.entity.EntityLivingBase;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.init.Blocks;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumFacing;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.RayTraceResult;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import net.minecraftforge.event.RegistryEvent;
import net.minecraftforge.event.entity.living.LivingHurtEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.TickEvent;
import net.minecraftforge.fml.common.network.NetworkRegistry;
import net.minecraftforge.fml.common.network.simpleimpl.IMessage;
import net.minecraftforge.fml.common.network.simpleimpl.IMessageHandler;
import net.minecraftforge.fml.common.network.simpleimpl.MessageContext;
import net.minecraftforge.fml.common.network.simpleimpl.SimpleNetworkWrapper;
import net.minecraftforge.fml.relauncher.Side;
import net.minecraftforge.fml.common.registry.EntityRegistry;
import net.minecraft.entity.projectile.EntityThrowable;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.DamageSource;
import net.minecraft.util.ResourceLocation;
import net.minecraft.block.state.IBlockState;

@Mod.EventBusSubscriber(modid = AracnaWebMod.MODID)
public final class WebGameplay {
    public static final SimpleNetworkWrapper NETWORK = NetworkRegistry.INSTANCE.newSimpleChannel(AracnaWebMod.MODID);
    private static int packetId = 0;
    public static BlockTemporaryWeb TEMP_WEB;

    private WebGameplay() {}

    public static void register() {
        NETWORK.registerMessage(ActionHandler.class, ActionPacket.class, packetId++, Side.SERVER);
        EntityRegistry.registerModEntity(new ResourceLocation(AracnaWebMod.MODID, "web_projectile"),
                EntityWebProjectile.class, "web_projectile", 1, AracnaWebMod.instance, 64, 2, true);
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.register(new WebGameplay());
    }

    public static void send(int action, int mode) { NETWORK.sendToServer(new ActionPacket(action, mode)); }

    @SubscribeEvent public static void registerBlocks(RegistryEvent.Register<Block> event) {
        TEMP_WEB = new BlockTemporaryWeb();
        TEMP_WEB.setRegistryName(AracnaWebMod.MODID, "temporary_web");
        event.getRegistry().register(TEMP_WEB);
    }

    public static class ActionPacket implements IMessage {
        private int action, mode;
        public ActionPacket() {}
        public ActionPacket(int action, int mode) { this.action = action; this.mode = mode; }
        @Override public void fromBytes(ByteBuf buf) { action = buf.readInt(); mode = buf.readInt(); }
        @Override public void toBytes(ByteBuf buf) { buf.writeInt(action); buf.writeInt(mode); }
    }

    public static class ActionHandler implements IMessageHandler<ActionPacket, IMessage> {
        @Override public IMessage onMessage(ActionPacket message, MessageContext ctx) {
            final EntityPlayerMP player = ctx.getServerHandler().player;
            player.getServerWorld().addScheduledTask(() -> handle(player, message.action, message.mode));
            return null;
        }
    }

    private static void handle(EntityPlayerMP player, int action, int mode) {
        NBTTagCompound data = player.getEntityData();
        long now = player.world.getTotalWorldTime();
        if (action == 0) {
            data.setBoolean("aracna_launcher", !data.getBoolean("aracna_launcher"));
            return;
        }
        if (action == 1) { // launcher firing
            if (!data.getBoolean("aracna_launcher") || !hasItem(player, AracnaWebMod.WEB_SHOOTER)) return;
            long next = data.getLong("aracna_fire_cd");
            if (now < next) return;
            ItemStack launcher = player.getHeldItemMainhand().getItem() == AracnaWebMod.WEB_SHOOTER ? player.getHeldItemMainhand() : player.getHeldItemOffhand();
            if (launcher.isEmpty() || launcher.getItem() != AracnaWebMod.WEB_SHOOTER) return;
            NBTTagCompound launcherData = launcher.getTagCompound();
            if (launcherData == null) { launcherData = new NBTTagCompound(); launcher.setTagCompound(launcherData); }
            int ammo = launcherData.getInteger("aracna_ammo");
            if (ammo <= 0) {
                if (!consumeFluid(player)) {
                    player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§cSem Fluido de Teia para recarregar."), true);
                    return;
                }
                ammo = 20;
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§aCartucho recarregado: 20 disparos."), true);
            }
            launcherData.setInteger("aracna_ammo", ammo - 1);
            data.setLong("aracna_fire_cd", now + (mode == 1 ? 14 : 30));
            RayTraceResult hit = player.rayTrace(40.0D, 1.0F);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
            if (mode == 2) {
                makeBridge(player.world, player.getPositionEyes(1.0F), hit.hitVec);
            } else {
                EntityWebProjectile web = new EntityWebProjectile(player.world, player, mode);
                web.shoot(player, player.rotationPitch, player.rotationYaw, 0.0F, mode == 1 ? 3.2F : 2.4F, 1.0F);
                player.world.spawnEntity(web);
            }
            return;
        }
        if (action == 2) { // toggle swing
            if (data.getBoolean("aracna_swing")) {
                data.setBoolean("aracna_swing", false);
                data.setBoolean("aracna_pose_release", true);
                player.motionY = 0.25D;
            } else {
                RayTraceResult hit = player.rayTrace(32.0D, 1.0F);
                if (hit != null && hit.typeOfHit == RayTraceResult.Type.BLOCK) {
                    data.setBoolean("aracna_swing", true);
                    data.setBoolean("aracna_pose_release", false);
                    data.setDouble("aracna_anchor_x", hit.hitVec.x);
                    data.setDouble("aracna_anchor_y", hit.hitVec.y);
                    data.setDouble("aracna_anchor_z", hit.hitVec.z);
                    data.setDouble("aracna_rope_len", Math.max(3.0D, player.getDistance(hit.hitVec.x, hit.hitVec.y, hit.hitVec.z)));
                }
            }
            return;
        }
        if (action == 3) { // web zip
            if (now < data.getLong("aracna_zip_cd")) return;
            RayTraceResult hit = player.rayTrace(40.0D, 1.0F);
            if (hit == null || hit.typeOfHit != RayTraceResult.Type.BLOCK) return;
            Vec3d delta = hit.hitVec.subtract(player.getPositionVector());
            double len = Math.max(0.001D, delta.length());
            player.motionX = delta.x / len * 1.75D;
            player.motionY = delta.y / len * 1.75D + 0.12D;
            player.motionZ = delta.z / len * 1.75D;
            player.velocityChanged = true;
            data.setLong("aracna_zip_cd", now + 20);
        }
    }

    private static boolean hasItem(EntityPlayerMP player, net.minecraft.item.Item item) {
        return player.getHeldItemMainhand().getItem() == item || player.getHeldItemOffhand().getItem() == item;
    }

    private static boolean consumeFluid(EntityPlayerMP player) {
        for (int i = 0; i < player.inventory.getSizeInventory(); i++) {
            ItemStack stack = player.inventory.getStackInSlot(i);
            if (!stack.isEmpty() && stack.getItem() == AracnaWebMod.WEB_FLUID) {
                stack.shrink(1);
                return true;
            }
        }
        return false;
    }

    private static void makeBridge(World world, Vec3d from, Vec3d to) {
        double distance = from.distanceTo(to);
        int steps = Math.min(80, Math.max(1, (int)(distance * 2.0D)));
        for (int i = 1; i < steps; i++) {
            double t = i / (double)steps;
            BlockPos pos = new BlockPos(from.x + (to.x-from.x)*t, from.y + (to.y-from.y)*t, from.z + (to.z-from.z)*t);
            if (world.isAirBlock(pos) || world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                world.setBlockState(pos, TEMP_WEB.getDefaultState(), 3);
            }
        }
    }

    @SubscribeEvent public void playerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.END || event.player.world.isRemote || !(event.player instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP)event.player;
        NBTTagCompound data = player.getEntityData();
        long now = player.world.getTotalWorldTime();
        if (data.getBoolean("aracna_swing")) {
            Vec3d anchor = new Vec3d(data.getDouble("aracna_anchor_x"), data.getDouble("aracna_anchor_y"), data.getDouble("aracna_anchor_z"));
            Vec3d offset = player.getPositionVector().subtract(anchor);
            double length = Math.max(2.0D, data.getDouble("aracna_rope_len"));
            double current = Math.max(0.001D, offset.length());
            double correction = (current - length) / current;
            player.motionX -= offset.x * correction * 0.18D;
            player.motionY -= offset.y * correction * 0.18D;
            player.motionZ -= offset.z * correction * 0.18D;
            player.motionY -= 0.035D;
            player.fallDistance = 0;
            player.velocityChanged = true;
            if (player.isSneaking()) data.setBoolean("aracna_hang_pose", true);
            else data.setBoolean("aracna_hang_pose", false);
        }
        if (player.collidedHorizontally && player.isSneaking() && !player.isInWater() && !player.isOnLadder()) {
            player.motionY = Math.max(player.motionY, 0.16D);
            player.fallDistance = 0;
        }
        if (data.getBoolean("aracna_glove_equipped")) {
            long lastUse = data.getLong("aracna_glove_last_use");
            if (now - lastUse >= 2400L) {
                data.setBoolean("aracna_glove_equipped", false);
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§eLuva guardada por inatividade."), true);
            }
            if (data.getInteger("aracna_glove_uses") <= 0) {
                data.setBoolean("aracna_glove_equipped", false);
                data.setLong("aracna_glove_ready", now + 1800L);
                player.sendStatusMessage(new net.minecraft.util.text.TextComponentString("§cLuva esgotada. Retorna em 1min30s."), true);
            }
        }
        if (data.getBoolean("aracna_pose_release") && player.ticksExisted % 12 == 0) data.setBoolean("aracna_pose_release", false);
    }

    @SubscribeEvent public void gloveDamage(LivingHurtEvent event) {
        if (!(event.getSource().getTrueSource() instanceof EntityPlayerMP)) return;
        EntityPlayerMP player = (EntityPlayerMP)event.getSource().getTrueSource();
        NBTTagCompound data = player.getEntityData();
        if (data.getBoolean("aracna_glove_equipped") && data.getInteger("aracna_glove_uses") > 0) {
            event.setAmount(event.getAmount() * 1.65F);
            data.setInteger("aracna_glove_uses", data.getInteger("aracna_glove_uses") - 1);
            data.setLong("aracna_glove_last_use", player.world.getTotalWorldTime());
        }
    }

    public static class EntityWebProjectile extends EntityThrowable {
        private int mode;
        public EntityWebProjectile(World world) { super(world); }
        public EntityWebProjectile(World world, EntityLivingBase thrower, int mode) { super(world, thrower); this.mode = mode; }
        @Override protected void onImpact(RayTraceResult result) {
            if (world.isRemote) return;
            if (result.entityHit != null && result.entityHit != getThrower()) {
                result.entityHit.attackEntityFrom(DamageSource.causeThrownDamage(this, getThrower()), 1.0F);
            }
            if (result.typeOfHit == RayTraceResult.Type.BLOCK) {
                BlockPos pos = result.getBlockPos().offset(result.sideHit);
                if (world.isAirBlock(pos) || world.getBlockState(pos).getBlock().isReplaceable(world, pos)) {
                    world.setBlockState(pos, TEMP_WEB.getDefaultState(), 3);
                }
            }
            setDead();
        }
    }

    public static class BlockTemporaryWeb extends Block {
        public BlockTemporaryWeb() { super(Material.CLOTH); setHardness(0.2F); setResistance(0.2F); setLightOpacity(1); setSoundType(net.minecraft.block.SoundType.CLOTH); }
        @Override public void onBlockAdded(World world, BlockPos pos, IBlockState state) {
            if (!world.isRemote) world.scheduleUpdate(pos, this, 600);
        }
        @Override public void updateTick(World world, BlockPos pos, IBlockState state, java.util.Random random) {
            if (!world.isRemote) world.setBlockToAir(pos);
        }
        @Override public net.minecraft.util.math.AxisAlignedBB getCollisionBoundingBox(IBlockState state, net.minecraft.world.IBlockAccess world, BlockPos pos) {
            return FULL_BLOCK_AABB;
        }
        @Override public boolean isOpaqueCube(IBlockState state) { return false; }
        @Override public boolean isFullCube(IBlockState state) { return false; }
        @Override public net.minecraft.item.Item getItemDropped(IBlockState state, java.util.Random rand, int fortune) {
            return net.minecraft.init.Items.AIR;
        }
    }
}
