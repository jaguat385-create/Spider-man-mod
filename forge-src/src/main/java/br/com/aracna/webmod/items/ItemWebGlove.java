package br.com.aracna.webmod.items;

import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.text.TextComponentString;
import net.minecraft.world.World;
import net.minecraft.nbt.NBTTagCompound;

public class ItemWebGlove extends Item {
    public ItemWebGlove() { setMaxStackSize(1); }
    @Override public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (!world.isRemote) {
            NBTTagCompound data = player.getEntityData();
            long now = world.getTotalWorldTime();
            if (now < data.getLong("aracna_glove_ready")) {
                player.sendMessage(new TextComponentString("§cLuva recarregando."));
            } else {
                boolean equipped = !data.getBoolean("aracna_glove_equipped");
                data.setBoolean("aracna_glove_equipped", equipped);
                if (equipped) {
                    data.setInteger("aracna_glove_uses", 5);
                    data.setLong("aracna_glove_last_use", now);
                    player.sendMessage(new TextComponentString("§aLuva de Teia equipada (5 usos)."));
                } else player.sendMessage(new TextComponentString("§eLuva de Teia guardada."));
            }
        }
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}