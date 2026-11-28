package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.compat.trash.*;
import com.ashley.crimeadditions.compat.vending.*;
import com.ashley.ceconomy.registry.*;
import com.ashley.ceconomy.api.helper.InventoryHelper;
import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.*;
import net.minecraft.nbt.*;
import net.minecraft.network.*;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.*;
import net.minecraft.world.*;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.*;
import net.minecraft.world.item.*;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.block.entity.*;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.storage.ServerLevelData;
import net.minecraft.world.phys.*;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;
import static com.ashley.crimeadditions.gametest.TrashTests.check;

/** Reproducers first, followed by seeded state-machine and transaction stress. */
@PrefixGameTestTemplate(false)
public final class IntegrationAbuseTests {
    static Block block(String name) { return BuiltInRegistries.BLOCK.get(ResourceLocation.parse("nifty:"+name)); }
    static BlockPos pos(GameTestHelper h) { return h.absolutePos(new BlockPos(3,2,3)); }
    static BlockEntity bin(GameTestHelper h,String name) {
        var p=pos(h);h.getLevel().setBlockAndUpdate(p,block(name).defaultBlockState());return h.getLevel().getBlockEntity(p);
    }
    static VendingBlockEntity machine(GameTestHelper h,String name) {
        var p=pos(h);h.getLevel().setBlockAndUpdate(p,block(name).defaultBlockState());
        var be=(VendingBlockEntity)h.getLevel().getBlockEntity(p);be.tick();return be;
    }
    static void clean(ServerLevel level,BlockPos pos) {
        level.removeBlock(pos,false);level.removeBlock(pos.above(),false);
        level.getBlockTicks().clearArea(new BoundingBox(pos.getX(),pos.getY(),pos.getZ(),pos.getX(),pos.getY(),pos.getZ()));
    }
    static BlockEntity reload(GameTestHelper h,BlockEntity old,CompoundTag tag) {
        var level=h.getLevel();var p=old.getBlockPos();level.removeBlockEntity(p);
        var be=BlockEntity.loadStatic(p,level.getBlockState(p),tag,level.registryAccess());
        check(be!=null,"Block entity reload returned null");level.setBlockEntity(be);be.onLoad();return be;
    }

    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void trashLiveDataReloadCannotForgetOpenViewers(GameTestHelper h) {
        var level=h.getLevel();long time=level.getGameTime();var be=bin(h,"garbage_can");var inventory=(Container)be;
        var player=h.makeMockPlayer(GameType.SURVIVAL);var menu=((MenuProvider)be).createMenu(1,player.getInventory(),player);
        try {
            inventory.setItem(0,new ItemStack(Items.DIAMOND,8));
            var tag=be.saveWithFullMetadata(level.registryAccess());
            // /data merge block and other server-side data edits reload the existing entity.
            be.loadWithComponents(tag,level.registryAccess());inventory.setItem(1,new ItemStack(Items.EMERALD));
            check(((TrashCleanup)be).crimeadditions$cleanupAt()==-1,"BUG: live NBT reload forgot a viewer and armed deletion while GUI remained open");
            TrashTests.advance(level,time+12000);check(!inventory.isEmpty(),"Live reload deleted an open inventory");
            menu.removed(player);check(((TrashCleanup)be).crimeadditions$cleanupAt()==level.getGameTime()+6000,"Live reload lost the final close");
            h.succeed();
        } finally {clean(level,pos(h));((ServerLevelData)level.getLevelData()).setGameTime(time);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void trashLiveDataReloadClearsSlotsAbsentFromSnapshot(GameTestHelper h) {
        var be=bin(h,"garbage_can_metal");var inventory=(Container)be;
        try {
            inventory.setItem(0,new ItemStack(Items.DIAMOND,9));inventory.setItem(26,new ItemStack(Items.EMERALD,17));
            var tag=be.saveWithFullMetadata(h.getLevel().registryAccess());tag.remove("Item26");
            be.loadWithComponents(tag,h.getLevel().registryAccess());
            check(inventory.getItem(0).getCount()==9 && inventory.getItem(26).isEmpty(),"BUG: removed trash slots survived a data reload and could reappear");
            h.succeed();
        }finally{clean(h.getLevel(),pos(h));}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void trashCorruptFutureDeadlineCannotDisableCleanupForever(GameTestHelper h) {
        var level=h.getLevel();long time=level.getGameTime();var be=bin(h,"dumpster");
        try {
            ((Container)be).setItem(0,new ItemStack(Items.DIAMOND));var tag=be.saveWithFullMetadata(level.registryAccess());
            level.getBlockTicks().clearArea(new BoundingBox(be.getBlockPos()));
            level.scheduleTick(be.getBlockPos(),be.getBlockState().getBlock(),Integer.MAX_VALUE);
            tag.putLong("CrimeAdditionsTrashCleanupAt",Long.MAX_VALUE);be=reload(h,be,tag);
            check(((TrashCleanup)be).crimeadditions$cleanupAt()==time+6000,"BUG: corrupt future deadline postpones cleanup indefinitely");
            TrashTests.advance(level,time+6000);check(((Container)be).isEmpty(),"Recovered deadline did not execute");
            var player=h.makeMockPlayer(GameType.SURVIVAL);var menu=((MenuProvider)be).createMenu(3,player.getInventory(),player);
            ((Container)be).setItem(0,new ItemStack(Items.DIAMOND));tag=be.saveWithFullMetadata(level.registryAccess());
            tag.putLong("CrimeAdditionsTrashCleanupAt",Long.MAX_VALUE);level.scheduleTick(be.getBlockPos(),be.getBlockState().getBlock(),Integer.MAX_VALUE);
            be.loadWithComponents(tag,level.registryAccess());check(((TrashCleanup)be).crimeadditions$cleanupAt()==-1,"Corrupt live reload ignored its viewer");
            menu.removed(player);TrashTests.advance(level,level.getGameTime()+6000);
            check(((Container)be).isEmpty(),"Conflicting future tick survived live reload and prevented cleanup after closing");h.succeed();
        }finally{clean(level,pos(h));((ServerLevelData)level.getLevelData()).setGameTime(time);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void vendingMalformedInventorySizesRemainBoundedAndKeepStock(GameTestHelper h) {
        var machine=machine(h,"vending_machine");
        try {
            machine.setItem(0,new ItemStack(Items.DIAMOND,11));machine.setItem(26,new ItemStack(Items.EMERALD,13));
            var source=machine.saveWithFullMetadata(h.getLevel().registryAccess());
            for(int size:new int[]{-1,0,1,26,27,28,1024,Integer.MAX_VALUE}) {
                var tag=source.copy();tag.getCompound("Inventory").putInt("Size",size);
                var restored=new VendingBlockEntity(machine.getBlockPos(),machine.getBlockState());
                restored.loadWithComponents(tag,h.getLevel().registryAccess());
                check(restored.getContainerSize()==27,"BUG: malformed saved size changes vending inventory shape: "+size);
                check(restored.getItem(0).getCount()==11 && restored.getItem(26).getCount()==13,"Normalization lost valid stock");
                check(tag.getCompound("Inventory").getInt("Size")==size,"Loading mutated its input tag");
            }
            h.succeed();
        }finally{clean(h.getLevel(),pos(h));}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void vendingMalformedPriceArraysRecoverConfiguredDefaults(GameTestHelper h) {
        var machine=machine(h,"vending_machine_cola");long[] previous=VendingTrading.EXTRA_PRICES.stream().mapToLong(value->value.get()).toArray();
        try {
            for(int i=0;i<4;i++)VendingTrading.EXTRA_PRICES.get(i).set(41L+i);
            var source=machine.saveWithFullMetadata(h.getLevel().registryAccess());
            for(long[] prices:new long[][]{{0,1,2,3},{-1,7,5,7},{},{1,2,3},{1,2,3,4,5}}) {
                var tag=source.copy();tag.putLongArray("VendingExtraPrices",prices);tag.putBoolean("VendingPricesInitialized",true);
                var restored=new VendingBlockEntity(machine.getBlockPos(),machine.getBlockState());restored.setLevel(h.getLevel());restored.loadWithComponents(tag,h.getLevel().registryAccess());restored.tick();
                check(Arrays.equals(restored.extraPrices(),new long[]{41,42,43,44}),"BUG: invalid price array bypassed configured default recovery: "+Arrays.toString(prices));
            }
            h.succeed();
        }finally{for(int i=0;i<4;i++)VendingTrading.EXTRA_PRICES.get(i).set(previous[i]);clean(h.getLevel(),pos(h));}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void trashReplacementTimersCannotEraseNewBlocksOrDuplicateDrops(GameTestHelper h) {
        var level=h.getLevel();long time=level.getGameTime();var p=pos(h);
        try {
            for(String name:TrashCans.PATHS) {
                var be=bin(h,name);var inventory=(Container)be;inventory.setItem(0,new ItemStack(Items.DIAMOND,23));
                long old=((TrashCleanup)be).crimeadditions$cleanupAt();
                level.setBlockAndUpdate(p,Blocks.CHEST.defaultBlockState());
                ((Container)level.getBlockEntity(p)).setItem(0,new ItemStack(Items.EMERALD,17));
                TrashTests.advance(level,old);
                check(((Container)level.getBlockEntity(p)).getItem(0).getCount()==17,"Old timer erased replacement chest");
                clean(level,p);
                be=bin(h,name);inventory=(Container)be;inventory.setItem(0,new ItemStack(Items.DIAMOND,7));old=((TrashCleanup)be).crimeadditions$cleanupAt();
                clean(level,p);TrashTests.advance(level,level.getGameTime()+100);be=bin(h,name);inventory=(Container)be;inventory.setItem(0,new ItemStack(Items.EMERALD,19));
                // Reinsert an old callback to simulate same-ID replacement before the old deadline.
                level.scheduleTick(p,block(name),(int)(old-level.getGameTime()));
                TrashTests.advance(level,old);check(inventory.getItem(0).getCount()==19,"Old timer erased a fresh same-ID bin");
                TrashTests.advance(level,((TrashCleanup)be).crimeadditions$cleanupAt());check(inventory.isEmpty(),"Replacement countdown failed");clean(level,p);
            }
            h.succeed();
        }finally{clean(level,p);((ServerLevelData)level.getLevelData()).setGameTime(time);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void nestedItemsHoppersAndAllRemovalPathsAreSafe(GameTestHelper h) {
        var level=h.getLevel();long time=level.getGameTime();
        try {
            for(String name:TrashCans.PATHS) {
                var be=bin(h,name);var inventory=(Container)be;
                var nested=new ItemStack(Items.SHULKER_BOX);var named=new ItemStack(Items.DIAMOND_SWORD);named.set(DataComponents.CUSTOM_NAME,Component.literal("Crash test \u2603"));
                nested.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(named,new ItemStack(Items.DIAMOND,64))));
                var remainder=HopperBlockEntity.addItem(null,inventory,nested.copy(),Direction.UP);
                check(remainder.isEmpty() && ((TrashCleanup)be).crimeadditions$cleanupAt()==level.getGameTime()+6000,"Hopper insertion did not arm bin: "+name);
                var tag=be.saveWithFullMetadata(level.registryAccess());be=reload(h,be,tag);inventory=(Container)be;
                check(ItemStack.matches(inventory.getItem(0),nested),"Nested components changed on save");
                check(ItemStack.matches(inventory.removeItemNoUpdate(0),nested),"Whole-slot removal damaged contents");
                check(((TrashCleanup)be).crimeadditions$cleanupAt()==-1,"Whole-slot removal left timer armed");
                inventory.setItem(26,new ItemStack(Items.ENDER_PEARL,16));check(inventory.removeItem(26,7).getCount()==7,"Partial removal failed");
                long due=((TrashCleanup)be).crimeadditions$cleanupAt();TrashTests.advance(level,due);check(inventory.isEmpty(),"Remaining partial stack not deleted");
                clean(level,pos(h));
            }
            h.succeed();
        }finally{clean(level,pos(h));((ServerLevelData)level.getLevelData()).setGameTime(time);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void vendingRandomizedPurchasesRemainAtomicAndIsolated(GameTestHelper h) {
        var random=new Random(Long.getLong("crimeadditions.stressSeed",548821L));
        var one=h.makeMockPlayer(GameType.SURVIVAL);var two=h.makeMockPlayer(GameType.SURVIVAL);two.setUUID(UUID.randomUUID());one.setPos(Vec3.atCenterOf(pos(h)));two.setPos(Vec3.atCenterOf(pos(h)));
        int operations=0;
        try {
            for(String name:VendingTrading.MACHINES) {
                var machine=machine(h,name);machine.configureExtraPrices(new long[]{11,13,17,19});machine.setTradeAmount(2);machine.setTradePrice(23);
                var a=new ItemStack(ItemRegistry.WALLET.get());a.set(DataComponentRegistry.WALLET_CURRENCY.get(),100000L);one.getInventory().setItem(0,a);
                var b=a.copy();two.getInventory().setItem(0,b);long balanceA=100000,balanceB=100000;
                for(int i=0;i<500;i++) {
                    var player=random.nextBoolean()?one:two;var wallet=player==one?a:b;
                    if(i%10==0)for(var who:List.of(one,two))for(int slot=1;slot<36;slot++)who.getInventory().setItem(slot,ItemStack.EMPTY);
                    int selection=random.nextInt(5),quantity=1+random.nextInt(3);var product=machine.product(selection);
                    int before=InventoryHelper.countItems(player.getInventory(),product);long price=machine.productPrice(selection,quantity);
                    machine.purchase(selection,quantity,player);
                    if(player==one)balanceA-=price;else balanceB-=price;
                    check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==(player==one?balanceA:balanceB),"Non-atomic wallet debit");
                    check(InventoryHelper.countItems(player.getInventory(),product)==before+quantity*(selection==0?2:1),"Wrong product/amount delivered");
                    check(machine.getTradePrice()==23 && machine.getTradeAmount()==2,"Product selection mutated primary trade");operations++;
                }
                clean(h.getLevel(),pos(h));
            }
            System.out.println("VENDING_TRANSACTION_STRESS_PASS purchases="+operations);h.succeed();
        }finally{clean(h.getLevel(),pos(h));}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void vendingInvalidRequestsOverflowAndStaleMenusAreRejected(GameTestHelper h) {
        var machine=machine(h,"vending_machine_quantum");var level=h.getLevel();
        var player=new ServerPlayer(level.getServer(),level,new com.mojang.authlib.GameProfile(UUID.randomUUID(),"AbuseTest"),ClientInformation.createDefault());
        player.connection=new net.minecraft.server.network.ServerGamePacketListenerImpl(level.getServer(),new Connection(net.minecraft.network.protocol.PacketFlow.SERVERBOUND),player,
                net.minecraft.server.network.CommonListenerCookie.createInitial(player.getGameProfile(),false)) {
            @Override public void send(net.minecraft.network.protocol.Packet<?> packet) {}
        };
        player.setPos(Vec3.atCenterOf(machine.getBlockPos()));machine.setOwner(player.getUUID());
        var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),1000L);player.getInventory().setItem(0,wallet);
        try {
            player.containerMenu=new BulkTradeScreenHandler(5,player.getInventory(),machine,false);
            int requests=0;
            for(int selection:new int[]{Integer.MIN_VALUE,-1,0,1,4,5,Integer.MAX_VALUE})for(int quantity:new int[]{Integer.MIN_VALUE,-1,0,1001,Integer.MAX_VALUE}) {
                VendingPackets.handlePurchase(player,new VendingPackets.Purchase(machine.getBlockPos(),selection,quantity));requests++;
            }
            machine.configureExtraPrices(new long[]{Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE,Long.MAX_VALUE});machine.setTradePrice(Long.MAX_VALUE);
            for(int i=0;i<5000;i++) {VendingPackets.handlePurchase(player,new VendingPackets.Purchase(machine.getBlockPos(),i%5,1000));requests++;}
            check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==1000,"Invalid or overflow purchase charged wallet");
            var original=machine.extraPrices();
            for(long bad:new long[]{Long.MIN_VALUE,-1,0})VendingPackets.handlePrices(player,new VendingPackets.Prices(machine.getBlockPos(),bad,7,7,7));
            check(Arrays.equals(machine.extraPrices(),original),"Unauthorized price packet reconfigured machine");
            var p=machine.getBlockPos();level.removeBlock(p,false);level.setBlockAndUpdate(p,block("vending_machine_quantum").defaultBlockState());
            for(int i=0;i<1000;i++){VendingPackets.handlePurchase(player,new VendingPackets.Purchase(p,1,1));requests++;}
            check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==1000,"Stale menu purchased from replacement machine");
            System.out.println("VENDING_PACKET_STRESS_PASS requests="+requests);h.succeed();
        }finally{player.containerMenu=player.inventoryMenu;clean(level,pos(h));}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void payloadCodecsRejectTruncationAndPreserveExtremeValues(GameTestHelper h) {
        int count=0;
        for(int value:new int[]{Integer.MIN_VALUE,-1,0,1,1000,Integer.MAX_VALUE}) {
            var buffer=new FriendlyByteBuf(io.netty.buffer.Unpooled.buffer());
            try {
                var request=new VendingPackets.Purchase(new BlockPos(-29999999,-64,29999999),value,value);
                VendingPackets.Purchase.CODEC.encode(buffer,request);int length=buffer.readableBytes();
                var copy=new FriendlyByteBuf(buffer.copy());
                try{check(VendingPackets.Purchase.CODEC.decode(copy).equals(request),"Packet roundtrip changed extremes");}finally{copy.release();}
                for(int size=0;size<length;size++) {
                    var truncated=new FriendlyByteBuf(buffer.copy(0,size));boolean rejected=false;
                    try {VendingPackets.Purchase.CODEC.decode(truncated);}catch(IndexOutOfBoundsException|IllegalArgumentException expected){rejected=true;}finally{truncated.release();}
                    check(rejected,"Truncated purchase packet decoded");count++;
                }
            }finally{buffer.release();}
        }
        System.out.println("VENDING_CODEC_STRESS_PASS truncated="+count);h.succeed();
    }

    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void trashBreaksExplosionsAndStaleMenusCannotDuplicateItems(GameTestHelper h) {
        var level=h.getLevel();var p=pos(h);var player=h.makeMockPlayer(GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(p));
        var other=h.makeMockPlayer(GameType.SURVIVAL);other.setUUID(UUID.randomUUID());other.setPos(Vec3.atCenterOf(p));
        var area=new AABB(p).inflate(3);
        try {
            for(String name:TrashCans.PATHS)for(boolean explode:new boolean[]{false,true}) {
                for(var item:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area))item.discard();
                var be=bin(h,name);var inventory=(Container)be;
                var menu=((MenuProvider)be).createMenu(1,player.getInventory(),player);var second=((MenuProvider)be).createMenu(2,other.getInventory(),other);
                check(menu.stillValid(player) && second.stillValid(other),"Fixture menu was not valid before removal");inventory.setItem(0,new ItemStack(Items.DIAMOND,32));
                if(explode)level.getBlockState(p).onExplosionHit(level,p,new Explosion(level,null,p.getX(),p.getY(),p.getZ(),2,false,Explosion.BlockInteraction.DESTROY),(stack,drop)->{});
                else level.destroyBlock(p,true);
                check(!menu.stillValid(player) && !second.stillValid(other),"Destroyed bin retained valid menus");
                int drops=level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area).stream().filter(item->item.getItem().is(Items.DIAMOND)).mapToInt(item->item.getItem().getCount()).sum();
                check(drops==32,"Bin removal lost/duplicated stock: "+name+" explosion="+explode+" drops="+drops);
                check(inventory.isEmpty(),"Removed inventory retained dropped items");
                check(menu.quickMoveStack(player,0).isEmpty(),"Stale menu extracted a dropped stack");menu.removed(player);second.removed(other);clean(level,p);
            }
            System.out.println("TRASH_DESTRUCTION_STRESS_PASS cases=18");h.succeed();
        }finally{clean(level,p);for(var item:level.getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class,area))item.discard();}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void copiedVendingItemsCannotReactivateSurvivalPlacements(GameTestHelper h) {
        var level=h.getLevel();var p=pos(h);
        try {
            for(String name:VendingTrading.MACHINES)for(var mode:List.of(GameType.CREATIVE,GameType.SURVIVAL))for(boolean sneaking:new boolean[]{false,true}) {
                var source=machine(h,name);source.setTradePrice(83);source.configureExtraPrices(new long[]{21,23,27,29});
                var data=source.saveWithFullMetadata(level.registryAccess());data.putBoolean("VendingActive",true);clean(level,p);
                level.setBlockAndUpdate(p.below(),Blocks.STONE.defaultBlockState());
                var item=new ItemStack(block(name));item.set(DataComponents.BLOCK_ENTITY_DATA,net.minecraft.world.item.component.CustomData.of(data));
                var player=h.makeMockPlayer(mode);player.setShiftKeyDown(sneaking);player.setPos(Vec3.atCenterOf(p).add(0,0,-2));player.setItemInHand(InteractionHand.MAIN_HAND,item);
                var hit=new BlockHitResult(Vec3.atCenterOf(p.below()).add(0,0.5,0),Direction.UP,p.below(),false);
                var context=new net.minecraft.world.item.context.BlockPlaceContext(player,InteractionHand.MAIN_HAND,item,hit);
                check(((BlockItem)item.getItem()).place(context).consumesAction(),"Actual block-item placement failed: "+name+" "+mode);
                var placed=(VendingBlockEntity)level.getBlockEntity(p);check(placed!=null,"Actual item placement created no vending entity");
                boolean active=mode==GameType.CREATIVE;
                check(placed.isActive()==active && placed.isAdminMode()==active,"Copied item bypassed placement policy");
                check(placed.getTradePrice()==83 && Arrays.equals(placed.extraPrices(),new long[]{21,23,27,29}),"Item placement reset copied settings");
                check(placed.isOwner(player),"Copied item retained the previous owner");
                clean(level,p);
            }
            System.out.println("VENDING_ITEM_PLACEMENT_STRESS_PASS cases=16");h.succeed();
        }finally{clean(level,p);}
    }
    @GameTest(templateNamespace="crimeadditions_vending",template="empty")
    public static void vendingCustomNestedProductsAndHugeAmountsStayAtomic(GameTestHelper h) {
        var player=h.makeMockPlayer(GameType.SURVIVAL);player.setPos(Vec3.atCenterOf(pos(h)));
        try {
            for(String name:VendingTrading.MACHINES) {
                var be=machine(h,name);var box=new ItemStack(Items.SHULKER_BOX);
                box.set(DataComponents.CONTAINER,ItemContainerContents.fromItems(List.of(new ItemStack(Items.DIAMOND,64))));box.set(DataComponents.CUSTOM_NAME,Component.literal("Nested vending product"));
                be.setTradeStack(box);be.setTradeAmount(1);be.setTradePrice(31);
                player.getInventory().clearContent();var wallet=new ItemStack(ItemRegistry.WALLET.get());wallet.set(DataComponentRegistry.WALLET_CURRENCY.get(),1000L);player.getInventory().setItem(0,wallet);
                be.purchase(0,2,player);
                check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==938 && InventoryHelper.countItems(player.getInventory(),box)==2,"Nested product transaction damaged components or price");
                be.setTradeAmount(Integer.MAX_VALUE);be.purchase(0,1000,player);
                check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==938,"Overflowing primary item count charged wallet");
                be.setTradeAmount(0);be.purchase(0,1,player);check(wallet.get(DataComponentRegistry.WALLET_CURRENCY.get())==938,"Zero item amount charged wallet");
                clean(h.getLevel(),pos(h));
            }
            h.succeed();
        }finally{clean(h.getLevel(),pos(h));}
    }
}
