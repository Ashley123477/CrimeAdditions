package com.ashley.crimeadditions.compat.vending;

import com.ashley.ceconomy.api.security.*;
import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import net.minecraft.core.BlockPos;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class VendingPackets {
    public record Dispensed(BlockPos pos) implements CustomPacketPayload {
        public static final Type<Dispensed> TYPE=new Type<>(ResourceLocation.parse("crimeadditions:vending_dispensed"));
        public static final StreamCodec<FriendlyByteBuf,Dispensed> CODEC=StreamCodec.of(
                (buffer,payload)->buffer.writeBlockPos(payload.pos),buffer->new Dispensed(buffer.readBlockPos()));
        @Override public Type<Dispensed> type(){return TYPE;}
    }
    public record Purchase(BlockPos pos,int selection,int quantity) implements CustomPacketPayload {
        public static final Type<Purchase> TYPE=new Type<>(ResourceLocation.parse("crimeadditions:vending_purchase"));
        public static final StreamCodec<FriendlyByteBuf,Purchase> CODEC=StreamCodec.of(
                (b,p)->{b.writeBlockPos(p.pos);b.writeVarInt(p.selection);b.writeVarInt(p.quantity);},
                b->new Purchase(b.readBlockPos(),b.readVarInt(),b.readVarInt()));
        @Override public Type<Purchase> type(){return TYPE;}
    }
    public record Prices(BlockPos pos,long a,long b,long c,long d) implements CustomPacketPayload {
        public static final Type<Prices> TYPE=new Type<>(ResourceLocation.parse("crimeadditions:vending_prices"));
        public static final StreamCodec<FriendlyByteBuf,Prices> CODEC=StreamCodec.of(
                (b,p)->{b.writeBlockPos(p.pos);b.writeLong(p.a);b.writeLong(p.b);b.writeLong(p.c);b.writeLong(p.d);},
                b->new Prices(b.readBlockPos(),b.readLong(),b.readLong(),b.readLong(),b.readLong()));
        @Override public Type<Prices> type(){return TYPE;}
    }
    public static void register(RegisterPayloadHandlersEvent event) {
        var registrar=event.registrar("1");
        registrar.playToClient(Dispensed.TYPE,Dispensed.CODEC,(payload,context)->context.enqueueWork(()->VendingAudio.play(payload.pos)));
        registrar.playToServer(Purchase.TYPE,Purchase.CODEC,(p,context)->context.enqueueWork(()->{
            if(context.player() instanceof ServerPlayer player)handlePurchase(player,p);
        }));
        registrar.playToServer(Prices.TYPE,Prices.CODEC,(p,context)->context.enqueueWork(()->{
            if(context.player() instanceof ServerPlayer player)handlePrices(player,p);
        }));
    }
    public static VendingBlockEntity resolve(ServerPlayer player,BlockPos pos) {
        if(!(player.containerMenu instanceof BulkTradeScreenHandler menu)||!menu.stillValid(player)
                ||!(menu.getTradingPost() instanceof VendingBlockEntity machine))return null;
        return machine.isActive()&&!player.isSpectator()&&machine.getBlockPos().equals(pos)&&machine.getLevel()==player.level()
                &&player.level().getBlockEntity(pos)==machine&&SecurityHelper.canAccess(player,machine,SecurityAction.USE)?machine:null;
    }
    public static void handlePurchase(ServerPlayer player,Purchase request) {
        var machine=resolve(player,request.pos);
        if(machine!=null)machine.purchase(request.selection,request.quantity,player);
    }
    public static void handlePrices(ServerPlayer player,Prices request) {
        var machine=resolve(player,request.pos);
        if(machine==null||!SecurityHelper.canAccess(player,machine,SecurityAction.CONFIGURE))return;
        try { machine.configureExtraPrices(new long[]{request.a,request.b,request.c,request.d}); }catch(IllegalArgumentException ignored){}
    }
}
