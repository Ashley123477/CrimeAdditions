package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.vending.*;
import com.ashley.ceconomy.registry.*;
import com.ashley.ceconomy.api.helper.InventoryHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static com.ashley.crimeadditions.gametest.TrashTests.check;

@PrefixGameTestTemplate(false)
public final class IntegrationMinimalTests {
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void absentNiftyOrMissingOptionalProductsLoadSafely(GameTestHelper h) {
        if(!net.neoforged.fml.ModList.get().isLoaded("nifty")) {
            check(!BuiltInRegistries.BLOCK_ENTITY_TYPE.containsKey(ResourceLocation.parse("crimeadditions:vending_machine")),"Absent Nifty registered a vending entity");
            System.out.println("ABSENT_NIFTY_STARTUP_PASS");h.succeed();return;
        }
        var player=h.makeMockPlayer(GameType.SURVIVAL);
        try {
            for(String name:VendingTrading.MACHINES) {
                var machine=IntegrationAbuseTests.machine(h,name);
                check(machine.product(0).isEmpty() && machine.product(2).isEmpty() && machine.product(4).isEmpty(),"Minimal fixture unexpectedly contains Create products");
                var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),100L);player.getInventory().clearContent();player.getInventory().setItem(0,wallet);
                machine.purchase(0,1,player);check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==100,"Missing primary product charged wallet");
                machine.purchase(1,1,player);check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==93,"Available Nifty product failed without Create/Confectionery/Curios");
                check(InventoryHelper.countItems(player.getInventory(),machine.product(1))==1,"Nifty bottle missing in minimal runtime");IntegrationAbuseTests.clean(h.getLevel(),IntegrationAbuseTests.pos(h));
            }
            System.out.println("MISSING_OPTIONAL_PRODUCTS_PASS variants=4");h.succeed();
        }finally{IntegrationAbuseTests.clean(h.getLevel(),IntegrationAbuseTests.pos(h));}
    }
}
