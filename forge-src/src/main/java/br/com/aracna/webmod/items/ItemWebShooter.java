package br.com.aracna.webmod.items;

import br.com.aracna.webmod.client.gui.GuiWebConfig;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.EnumHand;
import net.minecraft.util.EnumActionResult;
import net.minecraft.world.World;

public class ItemWebShooter extends Item {
    @Override
    public ActionResult<ItemStack> onItemRightClick(World world, EntityPlayer player, EnumHand hand) {
        ItemStack stack = player.getHeldItem(hand);
        if (world.isRemote) player.openGuiDummy();
        return new ActionResult<ItemStack>(EnumActionResult.SUCCESS, stack);
    }
}