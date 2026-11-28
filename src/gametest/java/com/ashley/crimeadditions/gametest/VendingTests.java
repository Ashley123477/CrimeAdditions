package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.compat.vending.*;
import com.ashley.ceconomy.api.general.TradeHelper;
import com.ashley.ceconomy.api.helper.InventoryHelper;
import com.ashley.ceconomy.registry.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.*;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.*;

@PrefixGameTestTemplate(false)
public final class VendingTests {
    private static boolean enabled(GameTestHelper h) {
        if (net.neoforged.fml.ModList.get().isLoaded("nifty") && net.neoforged.fml.ModList.get().isLoaded("ceconomy")) return true;
        throw new IllegalStateException("Missing vending prerequisites were not filtered");
    }
    private static VendingBlockEntity machine(GameTestHelper h, BlockPos pos, String name) {
        h.setBlock(pos, BuiltInRegistries.BLOCK.get(ResourceLocation.fromNamespaceAndPath("nifty", name)));
        VendingBlockEntity be = h.getBlockEntity(pos);
        be.tick(); be.ensureUpper();
        return be;
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void allModelsShareBackendAndUpper(GameTestHelper h) {
        if (!enabled(h)) return;
        for (int i=0; i<VendingTrading.MACHINES.size(); i++) {
            BlockPos pos = new BlockPos(i*2,1,1);
            var machine=machine(h,pos,VendingTrading.MACHINES.get(i));
            h.assertTrue(machine.getType().isValid(machine.getBlockState()), "Wrong block entity type");
            h.assertTrue(h.getBlockState(pos.above()).is(VendingTrading.UPPER.get()), "Upper half missing");
            h.assertTrue(BuiltInRegistries.ITEM.getKey(machine.getTradeStack().getItem()).toString()
                    .equals("create_confectionery:full_chocolate_bar"), "Wrong chocolate item");
            h.assertTrue(!machine.isBuyMode(), "Machine must sell to customer");
            var player=h.makeMockPlayer(GameType.SURVIVAL);
            player.setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND,new ItemStack(Items.EMERALD,3));
            var base=machine.getBlockPos();
            var hit=new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(base),Direction.NORTH,base,false);
            machine.getBlockState().useWithoutItem(h.getLevel(),player,hit);
            h.assertValueEqual(player.getMainHandItem().getCount(),3,"Nifty emerald exchange still active");
            var upper=base.above();
            h.getLevel().getBlockState(upper).useWithoutItem(h.getLevel(),player,
                    new net.minecraft.world.phys.BlockHitResult(net.minecraft.world.phys.Vec3.atCenterOf(upper),Direction.NORTH,upper,false));
        }
        h.succeed();
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void walletAndBankTransactionsRemainAtomic(GameTestHelper h) {
        if (!enabled(h)) return;
        var pos=new BlockPos(1,1,1);
        var machine=machine(h,pos,"vending_machine");
        h.setBlock(pos.east(),BlockRegistry.BANK.get());
        com.ashley.ceconomy.block.entity.BankBlockEntity bank=h.getBlockEntity(pos.east());
        var player=h.makeMockPlayer(GameType.SURVIVAL);player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));
        machine.setOwner(player.getUUID());bank.setSecurityOwner(player.getUUID(),"Owner");
        machine.setTradePrice(30);machine.setAdminMode(false);
        var chocolate=machine.getTradeStack().copy();machine.setItem(0,chocolate.copyWithCount(3));
        TradeHelper.handleTrade(machine,30,1,h.getLevel(),player);
        h.assertValueEqual(machine.getItem(0).getCount(),3,"No-wallet trade removed stock");
        var wallet=new ItemStack(ItemRegistry.WALLET.get());
        wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),20L);player.getInventory().setItem(0,wallet);
        TradeHelper.handleTrade(machine,30,1,h.getLevel(),player);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),20L,"Insufficient balance charged wallet");
        wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),100L);
        TradeHelper.handleTrade(machine,30,1,h.getLevel(),player);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),70L,"Purchase charged wrong amount");
        h.assertValueEqual(machine.getItem(0).getCount(),3,"Infinite-stock machine consumed stock");
        h.assertValueEqual(bank.getCurrencyInventory().getCurrency(),0L,"Admin machine credited bank");
        h.assertValueEqual(InventoryHelper.countItems(player.getInventory(),chocolate),1,"Chocolate missing");
        for(int slot=1;slot<36;slot++)player.getInventory().setItem(slot,new ItemStack(Items.STONE,64));
        TradeHelper.handleTrade(machine,30,1,h.getLevel(),player);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),70L,"Full inventory charged wallet");
        h.assertValueEqual(machine.getItem(0).getCount(),3,"Full inventory lost stock");
        h.succeed();
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void multipleProductsUseIndependentPricesAndSharedStock(GameTestHelper h) {
        if(!enabled(h))return;
        var pos=new BlockPos(1,1,1);var machine=machine(h,pos,"vending_machine");
        h.setBlock(pos.east(),BlockRegistry.BANK.get());
        com.ashley.ceconomy.block.entity.BankBlockEntity bank=h.getBlockEntity(pos.east());
        machine.setTradePrice(30);machine.setAdminMode(false);machine.configureExtraPrices(new long[]{7,5,7,32});
        var primary=machine.getTradeStack().copy();
        var first=h.makeMockPlayer(GameType.SURVIVAL);var second=h.makeMockPlayer(GameType.SURVIVAL);first.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));second.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));
        machine.setOwner(first.getUUID());bank.setSecurityOwner(first.getUUID(),"Owner");
        second.setUUID(first.getUUID());
        var wallet1=new ItemStack(ItemRegistry.WALLET.get());wallet1.set(DataComponentRegistry.WALLET_CURRENCY.get(),1000L);first.getInventory().setItem(0,wallet1);
        var wallet2=wallet1.copy();second.getInventory().setItem(0,wallet2);
        long total=0;
        for(int i=0;i<5;i++) {
            var product=machine.product(i);
            h.assertTrue(!product.isEmpty(),"Missing vending item "+VendingTrading.PRODUCTS.get(i));
            machine.setItem(i*2,product.copy());machine.setItem(i*2+1,product.copy());
            long price=machine.productPrice(i,1);total+=price;
            machine.purchase(i,1,first);machine.purchase(i,1,second);
            h.assertValueEqual(InventoryHelper.countItems(first.getInventory(),product),1,"First customer received wrong product "+i);
            h.assertValueEqual(InventoryHelper.countItems(second.getInventory(),product),1,"Second customer received wrong product");
            h.assertValueEqual(InventoryHelper.countItems(machine,product),2,"Admin machine consumed product stock");
            h.assertTrue(ItemStack.matches(machine.getTradeStack(),primary),"Selection reconfigured primary trade");
            h.assertValueEqual(machine.getTradePrice(),30L,"Selection changed primary price");
        }
        h.assertValueEqual(wallet1.get(DataComponentRegistry.WALLET_CURRENCY.get()),1000L-total,"Incorrect mixed-product wallet debit");
        h.assertValueEqual(wallet2.get(DataComponentRegistry.WALLET_CURRENCY.get()),1000L-total,"Second customer affected first selection");
        h.assertValueEqual(bank.getCurrencyInventory().getCurrency(),0L,"Admin machine credited bank");
        var snapshot=machine.saveWithFullMetadata(h.getLevel().registryAccess());
        var restored=new VendingBlockEntity(machine.getBlockPos(),machine.getBlockState());
        restored.loadWithComponents(snapshot,h.getLevel().registryAccess());
        h.assertTrue(java.util.Arrays.equals(restored.extraPrices(),new long[]{7,5,7,32}),"Per-product prices lost on reload");
        machine.purchase(-1,1,first);machine.purchase(5,1,first);machine.purchase(1,0,first);machine.purchase(1,1001,first);
        h.assertValueEqual(wallet1.get(DataComponentRegistry.WALLET_CURRENCY.get()),1000L-total,"Invalid or sold-out purchase charged wallet");
        h.succeed();
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void packetsRequireCurrentNearbyAuthorizedMenu(GameTestHelper h) {
        if(!enabled(h))return;
        var machine=machine(h,new BlockPos(1,1,1),"vending_machine");machine.setAdminMode(true);
        // Do not log a test player in: CEconomy's login sync requires a negotiated modded connection.
        var player=new net.minecraft.server.level.ServerPlayer(h.getLevel().getServer(),h.getLevel(),
                new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"VendingPacketTest"),
                net.minecraft.server.level.ClientInformation.createDefault());
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));machine.setOwner(player.getUUID());
        var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),100L);
        player.getInventory().setItem(0,wallet);
        var packet=new VendingPackets.Purchase(machine.getBlockPos(),1,1);
        VendingPackets.handlePurchase(player,packet);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),100L,"Closed-menu packet charged wallet");
        player.containerMenu=new com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler(7,player.getInventory(),machine,true);
        VendingPackets.handlePurchase(player,new VendingPackets.Purchase(machine.getBlockPos().east(),1,1));
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos().east(12)));
        VendingPackets.handlePurchase(player,packet);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),100L,"Wrong-position/distant packet charged wallet");
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));
        machine.recordPlacement(false);
        VendingPackets.handlePurchase(player,packet);
        VendingPackets.handlePrices(player,new VendingPackets.Prices(machine.getBlockPos(),1,1,1,1));
        h.assertValueEqual(machine.productPrice(1,1),7L,"Stale authorization changed prices");
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),100L,"Stale authorization charged wallet");
        machine.recordPlacement(true);
        try {
            var mode=net.minecraft.server.level.ServerPlayerGameMode.class.getDeclaredMethod("setGameModeForPlayer",GameType.class,GameType.class);
            mode.setAccessible(true);mode.invoke(player.gameMode,GameType.CREATIVE,GameType.SURVIVAL);
        }catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
        VendingPackets.handlePrices(player,new VendingPackets.Prices(machine.getBlockPos(),11,5,7,32));
        VendingPackets.handlePrices(player,new VendingPackets.Prices(machine.getBlockPos(),-1,5,7,32));
        h.assertValueEqual(machine.productPrice(1,1),11L,"Owner price update failed or negative price accepted");
        VendingPackets.handlePurchase(player,packet);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),89L,"Authorized selected purchase charged wrong price");
        player.containerMenu=player.inventoryMenu;
        VendingPackets.handlePurchase(player,packet);
        h.assertValueEqual(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get()),89L,"Replayed closed-menu purchase charged wallet");
        h.succeed();
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void dispenseNotificationsOnlyFollowSuccessfulPurchases(GameTestHelper h) {
        if(!enabled(h))return;
        var machine=machine(h,new BlockPos(1,1,1),"vending_machine");machine.setTradePrice(30);
        var server=h.getLevel().getServer();
        var profile=new com.mojang.authlib.GameProfile(java.util.UUID.randomUUID(),"DispenseTest");
        var player=new net.minecraft.server.level.ServerPlayer(server,h.getLevel(),profile,net.minecraft.server.level.ClientInformation.createDefault());
        player.setPos(net.minecraft.world.phys.Vec3.atCenterOf(machine.getBlockPos()));
        int[] sounds={0};
        player.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(server,
                new net.minecraft.network.Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(profile,false)) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {
                if(packet instanceof net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket custom
                        && custom.payload() instanceof VendingPackets.Dispensed sound && sound.pos().equals(machine.getBlockPos()))sounds[0]++;
            }
        };
        java.util.List<net.minecraft.server.level.ServerPlayer> players;
        try {
            var field=net.minecraft.server.players.PlayerList.class.getDeclaredField("players");field.setAccessible(true);
            @SuppressWarnings("unchecked") var mutable=(java.util.List<net.minecraft.server.level.ServerPlayer>)field.get(server.getPlayerList());players=mutable;
        }catch(ReflectiveOperationException failure){throw new RuntimeException(failure);}
        players.add(player);
        try {
            machine.purchase(0,1,player);
            h.assertValueEqual(sounds[0],0,"Missing wallet emitted dispense notification");
            var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),0L);player.getInventory().setItem(0,wallet);
            machine.purchase(1,1,player);h.assertValueEqual(sounds[0],0,"Insufficient funds emitted dispense notification");
            wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),1000L);
            machine.purchase(0,2,player);h.assertValueEqual(sounds[0],1,"Primary bulk purchase did not emit exactly one dispense notification");
            for(int i=1;i<5;i++)machine.purchase(i,1,player);
            h.assertValueEqual(sounds[0],5,"Additional products did not each emit a success notification");
            machine.purchase(-1,1,player);machine.purchase(1,0,player);
            for(int slot=1;slot<36;slot++)player.getInventory().setItem(slot,new ItemStack(Items.STONE,64));
            machine.purchase(0,1,player);h.assertValueEqual(sounds[0],5,"Rejected purchase emitted dispense notification");
        }finally {players.remove(player);}
        h.succeed();
    }
    @GameTest(templateNamespace = "crimeadditions_vending", template = "empty")
    public static void reloadAndUpperBreakPreserveSecurityAndStock(GameTestHelper h) {
        if (!enabled(h)) return;
        var machine=machine(h,new BlockPos(1,1,1),"vending_machine");
        var owner=h.makeMockPlayer(GameType.SURVIVAL);machine.setOwner(owner.getUUID());
        machine.setTradePrice(47);
        for(int slot=0;slot<7;slot++)machine.setItem(slot,machine.getTradeStack().copyWithCount(1));
        var restored=new VendingBlockEntity(machine.getBlockPos(),machine.getBlockState());
        restored.loadWithComponents(machine.saveWithFullMetadata(h.getLevel().registryAccess()),h.getLevel().registryAccess());
        h.getLevel().setBlockEntity(restored);restored.tick();
        h.assertValueEqual(restored.getTradePrice(),47L,"Reload reset price");
        h.assertValueEqual(InventoryHelper.countItems(restored,restored.getTradeStack()),7,"Reload lost stock");
        h.assertTrue(restored.isOwner(owner),"Reload lost ownership");
        var upper=restored.getBlockPos().above();
        var stranger=h.makeMockPlayer(GameType.SURVIVAL);
        stranger.setUUID(java.util.UUID.randomUUID());
        var denied=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(h.getLevel(),upper,h.getLevel().getBlockState(upper),stranger);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(denied);
        h.assertTrue(denied.isCanceled(),"Upper half bypassed break security");
        h.assertTrue(h.getLevel().getBlockEntity(restored.getBlockPos())==restored,"Denied break removed base");
        var allowed=new net.neoforged.neoforge.event.level.BlockEvent.BreakEvent(h.getLevel(),upper,h.getLevel().getBlockState(upper),owner);
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(allowed);
        h.assertTrue(h.getLevel().getBlockState(upper).isAir(),"Upper half orphaned after breaking");
        h.assertTrue(h.getLevel().getBlockState(restored.getBlockPos()).isAir(),"Base survived upper break");
        var drops=h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,
                new net.minecraft.world.phys.AABB(restored.getBlockPos()).inflate(2));
        int bars=drops.stream().filter(drop -> ItemStack.isSameItemSameComponents(drop.getItem(),restored.getTradeStack()))
                .mapToInt(drop->drop.getItem().getCount()).sum();
        h.assertValueEqual(bars,7,"Upper break lost or duplicated stock");
        h.succeed();
    }
}
