package com.ashley.crimeadditions.gametest;

import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.*;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Runs with Nifty alone as well as the complete economy integration. */
@PrefixGameTestTemplate(false)
public final class VendingEmeraldTests {
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void emeraldsNeverBuyOrDispenseItems(GameTestHelper h) {
        String[] machines={"vending_machine","vending_machine_cola","vending_machine_pepsi","vending_machine_quantum"};
        for(int i=0;i<machines.length;i++) {
            var relative=new BlockPos(i*2,1,1);
            h.setBlock(relative,BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty",machines[i])));
            var pos=h.absolutePos(relative);var player=h.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(Items.EMERALD,3));
            player.setItemInHand(InteractionHand.OFF_HAND,new ItemStack(Items.EMERALD,3));
            var hit=new BlockHitResult(Vec3.atCenterOf(pos),Direction.NORTH,pos,false);
            var state=h.getLevel().getBlockState(pos);
            state.useWithoutItem(h.getLevel(),player,hit);
            for(var hand:InteractionHand.values())state.useItemOn(player.getItemInHand(hand),h.getLevel(),player,hand,hit);
            h.assertValueEqual(player.getMainHandItem().getCount(),3,"Machine consumed main-hand emeralds: "+machines[i]);
            h.assertValueEqual(player.getOffhandItem().getCount(),3,"Machine consumed off-hand emeralds: "+machines[i]);
            for(int slot=1;slot<36;slot++)h.assertTrue(player.getInventory().getItem(slot).isEmpty(),"Machine dispensed free items: "+machines[i]);
            h.assertTrue(h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,new AABB(pos).inflate(1)).isEmpty(),
                    "Machine dropped free items: "+machines[i]);
        }
        h.succeed();
    }
}
