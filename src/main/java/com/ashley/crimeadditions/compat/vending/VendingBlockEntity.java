package com.ashley.crimeadditions.compat.vending;

import com.ashley.ceconomy.block.entity.TradingPostBlockEntity;
import net.minecraft.core.*;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** CEconomy owns the complete transaction, stock, wallet and security implementation. */
public final class VendingBlockEntity extends TradingPostBlockEntity {
    private boolean initialized;
    private long[] extraPrices = {7,5,7,32};
    private boolean pricesInitialized;
    // Missing provenance is an existing city machine. Placement always overrides
    // this flag, including any copied block-entity data carried by the item.
    private boolean active = true;
    private boolean placementRecorded;
    public VendingBlockEntity(BlockPos pos, BlockState state) { super(VendingTrading.ENTITY.get(), pos, state); }
    public boolean isActive() { return active; }
    public void recordPlacement(boolean creative) {
        active=creative;placementRecorded=true;
        enforcePolicy();setChanged();sync();
    }
    private void enforcePolicy() {
        super.setAdminMode(active);
        super.setBuyMode(false);
        if(super.getMatchBinding()!=null)super.setMatchBinding(null);
    }
    @Override public boolean isAdminMode() { return active; }
    @Override public void setAdminMode(boolean ignored) { super.setAdminMode(active); }
    @Override public boolean isBuyMode() { return false; }
    @Override public void setBuyMode(boolean ignored) { super.setBuyMode(false); }
    @Override public com.ashley.ceconomy.api.trade.TradeMatchBinding getMatchBinding() { return null; }
    @Override public void setMatchBinding(com.ashley.ceconomy.api.trade.TradeMatchBinding ignored) { super.setMatchBinding(null); }
    @Override public boolean isTradeValid() { return active && (selection==0?super.isTradeValid():!selectedStack.isEmpty()&&selectedPrice>0); }
    // Selection 1-4 is only non-zero inside purchase(); saved data and client sync read the base fields, not these getters.
    private int selection;
    private ItemStack selectedStack=ItemStack.EMPTY;
    private long selectedPrice;
    @Override public ItemStack getTradeStack() { return selection==0?super.getTradeStack():selectedStack; }
    @Override public int getTradeAmount() { return selection==0?super.getTradeAmount():1; }
    @Override public long getTradePrice() { return selection==0?super.getTradePrice():selectedPrice; }
    @Override public long getBulkTradePrice(int sets) {
        if(selection==0)return super.getBulkTradePrice(sets);
        if(sets<1||sets>1000)throw new IllegalArgumentException("Invalid vending quantity");
        return Math.multiplyExact(selectedPrice,sets);
    }
    @Override public boolean isHiddenFromFind() { return !active || super.isHiddenFromFind(); }
    public void tick() {
        if(!active) {
            if(!level.isClientSide && level.getGameTime()%20==0)ensureUpper();
            return;
        }
        if (!level.isClientSide) {
            if (!pricesInitialized) {
                for(int i=0;i<4;i++)extraPrices[i]=VendingTrading.EXTRA_PRICES.get(i).get();
                pricesInitialized=true;setChanged();sync();
            }
            if (!initialized) {
                var id = ResourceLocation.fromNamespaceAndPath("create_confectionery", "full_chocolate_bar");
                if (BuiltInRegistries.ITEM.containsKey(id)) {
                    setTradeStack(new ItemStack(BuiltInRegistries.ITEM.get(id)));
                    setTradeAmount(1);
                    setTradePrice(VendingTrading.PRICE.get());
                    setBuyMode(false);
                    initialized = true;
                    setChanged();
                    sync();
                }
            }
            if (level.getGameTime() % 20 == 0) ensureUpper();
        }
        TradingPostBlockEntity.tick(level, worldPosition, getBlockState(), this);
    }
    public ItemStack product(int index) {
        if(index==0)return super.getTradeStack().copyWithCount(1);
        if(index<0||index>=VendingTrading.PRODUCTS.size())return ItemStack.EMPTY;
        var id=ResourceLocation.parse(VendingTrading.PRODUCTS.get(index));
        return BuiltInRegistries.ITEM.containsKey(id)?new ItemStack(BuiltInRegistries.ITEM.get(id)):ItemStack.EMPTY;
    }
    public long productPrice(int index,int quantity) {
        if(index==0)return super.getBulkTradePrice(quantity);
        if(index<1||index>4||quantity<1||quantity>1000)throw new IllegalArgumentException("Invalid vending selection");
        return Math.multiplyExact(extraPrices[index-1],quantity);
    }
    public long[] extraPrices(){return extraPrices.clone();}
    public void configureExtraPrices(long[] prices) {
        if(prices.length!=4||java.util.Arrays.stream(prices).anyMatch(price->price<1))throw new IllegalArgumentException("Invalid prices");
        extraPrices=prices.clone();pricesInitialized=true;setChanged();sync();
    }
    public void purchase(int index,int quantity,net.minecraft.world.entity.player.Player player) {
        if(!active||level==null||level.isClientSide||isBuyMode()||getMatchBinding()!=null||index<0||index>4||quantity<1||quantity>1000)return;
        try {
            if(index==0)com.ashley.ceconomy.api.general.TradeHelper.handleTrade(this,getBulkTradePrice(quantity),Math.multiplyExact(quantity,getTradeAmount()),level,player);
            else {
                // CEconomy only trades with the live block entity at this position, so this machine serves the selection while the trade runs.
                var stack=product(index);long unit=extraPrices[index-1];
                if(selection!=0||stack.isEmpty())return;
                selection=index;selectedStack=stack;selectedPrice=unit;
                try{com.ashley.ceconomy.api.general.TradeHelper.handleTrade(this,productPrice(index,quantity),quantity,level,player);}
                finally{selection=0;selectedStack=ItemStack.EMPTY;selectedPrice=0;}
            }
        }catch(ArithmeticException|IllegalArgumentException ignored){}
    }
    public void ensureUpper() {
        if (level != null && !level.isClientSide && worldPosition.getY() < level.getMaxBuildHeight() - 1
                && VendingTrading.isMachine(level.getBlockState(worldPosition).getBlock())
                && level.getBlockState(worldPosition.above()).isAir()) {
            level.setBlock(worldPosition.above(), VendingTrading.UPPER.get().defaultBlockState(), 3);
        }
    }
    @Override public void onSuccessfulTrade(int amount) {
        super.onSuccessfulTrade(amount);
        dispenseSound();
    }
    public void dispenseSound() {
        if(level instanceof net.minecraft.server.level.ServerLevel serverLevel)
            net.neoforged.neoforge.network.PacketDistributor.sendToPlayersNear(serverLevel,null,
                    worldPosition.getX()+0.5,worldPosition.getY()+1.0,worldPosition.getZ()+0.5,24,
                    new VendingPackets.Dispensed(worldPosition));
    }
    @Override public void onLoad() {
        super.onLoad();
        if(level!=null && !level.isClientSide) {
            // One-time upgrade for pre-policy saves, without resetting offers/stock.
            enforcePolicy();
            if(!placementRecorded){placementRecorded=true;setChanged();}
            sync();
        }
        ensureUpper();
    }
    @Override protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putBoolean("VendingInitialized", initialized);
        tag.putLongArray("VendingExtraPrices",extraPrices);
        tag.putBoolean("VendingPricesInitialized",pricesInitialized);
        tag.putBoolean("VendingActive",active);
    }
    @Override public void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        // CEconomy's generic handler trusts the serialized size. This cabinet is
        // always 27 slots; bound the allocation before the inherited loader runs.
        var inventory = tag.getCompound("Inventory");
        CompoundTag normalized = tag;
        if (!inventory.contains("Size", net.minecraft.nbt.Tag.TAG_INT) || inventory.getInt("Size") != 27) {
            normalized = tag.copy();
            var bounded = inventory.copy();
            bounded.putInt("Size", 27);
            normalized.put("Inventory", bounded);
        }
        super.loadAdditional(normalized, registries);
        placementRecorded=tag.contains("VendingActive",net.minecraft.nbt.Tag.TAG_BYTE);
        active=!placementRecorded || tag.getBoolean("VendingActive");
        initialized = tag.getBoolean("VendingInitialized");
        long[] prices=tag.getLongArray("VendingExtraPrices");
        boolean validPrices=prices.length==4&&java.util.Arrays.stream(prices).allMatch(price->price>0);
        if(validPrices)extraPrices=prices;
        pricesInitialized=tag.getBoolean("VendingPricesInitialized")&&validPrices;
    }
}
