package com.ashley.crimeadditions.compat.vending;

import com.ashley.ceconomy.api.currency.CurrencyHelper;
import com.ashley.ceconomy.api.helper.InventoryHelper;
import com.ashley.ceconomy.packet.TradingPostOpenEditTrade;
import com.ashley.ceconomy.screen.handler.BulkTradeScreenHandler;
import com.ashley.crimeadditions.compat.mixin.vending.SlotPositionAccessor;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

/** Nifty-style product shelves and keypad; CEconomy validates each purchase. */
public final class VendingScreen extends AbstractContainerScreen<BulkTradeScreenHandler> {
    private static final ResourceLocation METAL=ResourceLocation.parse("nifty:textures/block/vending_machine_side.png");
    private final Inventory inventory;
    private int quantity=1,selected=-1,errorTicks;
    private boolean service;
    private Component error=Component.empty();
    private Button dispense,save;
    private final List<EditBox> prices=new ArrayList<>();
    private final List<Button> shopping=new ArrayList<>();
    public VendingScreen(BulkTradeScreenHandler handler,Inventory inventory,Component title) {
        super(handler,inventory,title);this.inventory=inventory;
        imageWidth=256;imageHeight=268;inventoryLabelX=40;inventoryLabelY=174;
        // Geometry changes only on the client; server slot IDs are unchanged.
        for(int i=0;i<handler.slots.size();i++) {
            var slot=(SlotPositionAccessor)handler.slots.get(i);
            slot.crimeadditions$setX(48+(i%9)*18);
            slot.crimeadditions$setY(i<27?184+(i/9)*18:242);
        }
    }
    private VendingBlockEntity machine(){return menu.getTradingPost() instanceof VendingBlockEntity machine?machine:null;}
    private Button button(Component label,int x,int y,int width,int height,Button.OnPress press){
        return addRenderableWidget(Button.builder(label,press).bounds(leftPos+x,topPos+y,width,height).build());
    }
    @Override protected void init(){
        super.init();shopping.clear();prices.clear();save=null;
        for(int i=0;i<5;i++) {
            final int offer=i;
            shopping.add(button(Component.literal(VendingTrading.CODES.get(i)),174+(i%3)*24,72+(i/3)*22,20,18,b->selected=offer));
        }
        shopping.add(button(Component.literal("-"),174,118,20,14,b->quantity=Math.max(1,quantity-1)));
        shopping.add(button(Component.literal("+"),222,118,20,14,b->quantity=Math.min(1000,quantity+1)));
        dispense=button(Component.translatable("screen.crimeadditions.vending.dispense"),174,136,68,20,b->{
            var machine=machine();if(machine!=null)PacketDistributor.sendToServer(new VendingPackets.Purchase(machine.getBlockPos(),selected,quantity));
        });shopping.add(dispense);
        if(menu.canAccessEdit()&&machine()!=null) {
            button(Component.translatable("screen.crimeadditions.vending.prices"),184,4,42,20,b->togglePrices());
            button(Component.literal("..."),230,4,20,20,b->TradingPostOpenEditTrade.send(machine().getBlockPos()))
                    .setTooltip(Tooltip.create(Component.translatable("screen.crimeadditions.vending.stock_settings")));
            long[] initial=machine().extraPrices();
            for(int i=0;i<4;i++) {
                var field=new EditBox(font,leftPos+180,topPos+38+i*23,60,18,Component.literal(VendingTrading.CODES.get(i+1)));
                field.setMaxLength(19);field.setFilter(text->text.isEmpty()||text.matches("[0-9]+"));
                field.setValue(Long.toString(initial[i]));prices.add(addRenderableWidget(field));
            }
            save=button(Component.translatable("screen.crimeadditions.vending.save"),174,145,68,20,b->{
                try {
                    long[] values=prices.stream().mapToLong(field->Long.parseLong(field.getValue())).toArray();
                    if(Arrays.stream(values).anyMatch(price->price<1))throw new IllegalArgumentException();
                    PacketDistributor.sendToServer(new VendingPackets.Prices(machine().getBlockPos(),values[0],values[1],values[2],values[3]));service=false;setFocused(null);visibility();
                }catch(IllegalArgumentException invalid){showError(Component.translatable("screen.crimeadditions.vending.invalid_price"));}
            });
        }
        visibility();
    }
    private void togglePrices(){
        service=!service;setFocused(null);
        if(service&&machine()!=null){
            long[] current=machine().extraPrices();
            for(int i=0;i<prices.size();i++)prices.get(i).setValue(Long.toString(current[i]));
        }
        visibility();
    }
    private void visibility(){for(var b:shopping)b.visible=!service;for(var f:prices)f.visible=service;if(save!=null)save.visible=service;}
    public void showError(Component message){error=message;errorTicks=80;}
    @Override public boolean mouseClicked(double x,double y,int button){
        if(!service&&button==0)for(int i=0;i<5;i++){
            int sx=leftPos+18+(i%3)*48,sy=topPos+36+(i/3)*43;
            if(x>=sx-2&&x<sx+41&&y>=sy-2&&y<sy+40){selected=i;return true;}
        }
        return super.mouseClicked(x,y,button);
    }
    @Override protected void containerTick(){super.containerTick();if(errorTicks>0)errorTicks--;}
    @Override public boolean mouseScrolled(double x,double y,double horizontal,double vertical){
        if(!service&&x>=leftPos+174&&x<=leftPos+242&&y>=topPos+118&&y<=topPos+132){quantity=Math.clamp(quantity+(vertical>0?1:-1),1,1000);return true;}
        return super.mouseScrolled(x,y,horizontal,vertical);
    }
    @Override protected void renderBg(GuiGraphics g,float partial,int mouseX,int mouseY){
        int x=leftPos,y=topPos;var machine=machine();
        g.fill(x-2,y-2,x+258,y+270,0xFF1B1D1E);
        for(int row=0;row<17;row++)for(int col=0;col<16;col++)
            g.blit(METAL,x+col*16,y+row*16,0,0,16,Math.min(16,268-row*16),16,16);
        g.fill(x+4,y+4,x+252,y+25,0xFF25292B);
        g.drawString(font,Component.translatable("screen.crimeadditions.vending.header"),x+12,y+10,0xFFF5EBCF,false);
        g.fill(x+7,y+29,x+166,y+137,0xFF809EA1);g.fill(x+10,y+32,x+163,y+134,0xFF111819);
        g.fill(x+12,y+34,x+15,y+129,0xFF24383A);g.fill(x+151,y+34,x+154,y+129,0xFF24383A);
        if(!service)for(int i=0;i<5;i++) {
            int sx=x+18+(i%3)*48,sy=y+36+(i/3)*43;
            var stack=machine==null?ItemStack.EMPTY:machine.product(i);
            int stock=machine==null?0:InventoryHelper.countItems(machine,stack);
            if(selected==i)g.fill(sx-2,sy-2,sx+41,sy+40,0xFF31493A);
            g.renderItem(stack,sx+12,sy);
            g.fill(sx+2,sy+19,sx+39,sy+21,0xFF686B6C);g.fill(sx+4,sy+17,sx+37,sy+18,0xFF9A9B93);
            g.drawCenteredString(font,VendingTrading.CODES.get(i),sx+20,sy+23,0xFFDFDDC9);
            g.drawCenteredString(font,machine!=null&&machine.isAdminMode()?"\u221e":"x"+stock,sx+20,sy+33,
                    stock>0||(machine!=null&&machine.isAdminMode())?0xFF8EBC8D:0xFFBE7770);
        }
        if(service&&machine!=null){
            g.fill(x+7,y+29,x+244,y+137,0xFF809EA1);g.fill(x+10,y+32,x+241,y+134,0xFF111819);
            for(int i=0;i<4;i++){
                int rowY=y+38+i*23;
                g.drawString(font,VendingTrading.CODES.get(i+1),x+14,rowY+5,0xFFB3E9A0,false);
                String name=machine.product(i+1).getHoverName().getString();
                g.drawString(font,shortName(name,133),x+40,rowY+5,0xFFDFDDC9,false);
            }
            g.fill(x+9,y+141,x+164,y+167,0xFF111819);
            String a1=Component.translatable("screen.crimeadditions.vending.a1_price",CurrencyHelper.formatCurrency(machine.getTradePrice(),false)).getString();
            g.drawString(font,shortName(a1,145),x+14,y+144,0xFFB3E9A0,false);
            g.drawString(font,Component.translatable("screen.crimeadditions.vending.a1_settings"),x+14,y+156,0xFF9FAAA6,false);
        }
        if(!service){
            g.fill(x+172,y+31,x+244,y+67,0xFF161D19);Component price=Component.literal("-");
            if(machine!=null&&selected>=0)try{price=CurrencyHelper.formatCurrency(machine.productPrice(selected,quantity),true);}catch(ArithmeticException|IllegalArgumentException ignored){}
            g.drawCenteredString(font,price,x+208,y+36,0xFFB3E9A0);g.drawCenteredString(font,Component.translatable("screen.crimeadditions.vending.total"),x+208,y+51,0xFF769D70);
            g.drawCenteredString(font,Component.literal("x"+quantity),x+208,y+121,0xFFE8E8DE);
            g.fill(x+9,y+141,x+164,y+167,0xFF242829);g.fill(x+14,y+145,x+159,y+163,0xFF090D0D);g.fill(x+14,y+145,x+159,y+148,0xFF474B4B);
            g.drawCenteredString(font,Component.translatable(selected>=0?"screen.crimeadditions.vending.collection":"screen.crimeadditions.vending.select"),x+86,y+152,0xFF9FAAA6);
        }
        g.fill(x+38,y+171,x+218,y+265,0xFFC5C5BE);
        for(var slot:menu.slots){int sx=x+slot.x,sy=y+slot.y;g.fill(sx-1,sy-1,sx+17,sy+17,0xFF515756);g.fill(sx,sy,sx+16,sy+16,0xFF929B96);g.fill(sx,sy+16,sx+17,sy+17,0xFFE1E5DC);}
        dispense.active=selected>=0&&machine!=null&&!machine.product(selected).isEmpty();visibility();
    }
    private String shortName(String value,int width){
        return font.width(value)<=width?value:font.plainSubstrByWidth(value,Math.max(0,width-font.width("…")))+"…";
    }
    @Override protected void renderLabels(GuiGraphics g,int x,int y){g.drawString(font,inventory.getDisplayName(),inventoryLabelX,inventoryLabelY,0xFF363C38,false);}
    @Override public void render(GuiGraphics g,int x,int y,float partial){
        visibility();
        super.render(g,x,y,partial);
        if(errorTicks>0)g.renderTooltip(font,font.split(error,220),leftPos+22,topPos+130);
        if(machine()!=null&&!service)for(int i=0;i<5;i++){
            int sx=leftPos+18+(i%3)*48,sy=topPos+36+(i/3)*43;
            if(x>=sx-2&&x<sx+41&&y>=sy-2&&y<sy+40)g.renderTooltip(font,machine().product(i),x,y);
        }
        renderTooltip(g,x,y);
    }
}
