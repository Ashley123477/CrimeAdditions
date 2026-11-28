package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.client.GrowerScreen;
import com.ashley.crimeadditions.machine.GrowerMenu;
import com.ashley.crimeadditions.machine.augment.AugmentItem;
import com.ashley.crimeadditions.registry.ModItems;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.*;

/** Runs against the actual ContainerScreen and vanilla slot finder during the opt-in client smoke. */
public final class GrowerGuiRegression {
    private static void check(boolean value,String message){if(!value)throw new IllegalStateException(message);}
    private static Object find(GrowerScreen screen,double x,double y){
        try{var method=AbstractContainerScreen.class.getDeclaredMethod("findSlot",double.class,double.class);method.setAccessible(true);return method.invoke(screen,x,y);}
        catch(ReflectiveOperationException e){throw new IllegalStateException("Cannot inspect vanilla GUI hit testing",e);}
    }
    public static void run(GrowerScreen screen,GrowerMenu menu,int width,int height){
        var registry=RegistryAccess.fromRegistryOfRegistries(BuiltInRegistries.REGISTRY);
        var saved=menu.machine.augments.serializeNBT(registry);
        check(!screen.augmentsOpen(),"Default panel collapsed");
        var area=screen.augmentPanelArea();check(find(screen,area.getX()+39,area.getY()+40)==null,"No invisible slot is clickable while closed");
        for(int i=7;i<11;i++)check(!menu.slots.get(i).isActive(),"Closed slots inactive");
        var tab=screen.augmentTabArea();check(screen.mouseClicked(tab.getX()+8,tab.getY()+8,0)&&screen.augmentsOpen(),"Tab expands panel");
        area=screen.augmentPanelArea();check(area.getWidth()==96&&screen.sideTabArea().getWidth()==96,"Recipe-viewer exclusion expands with panel");
        check(find(screen,area.getX()+39,area.getY()+40)==menu.slots.get(7),"Visible first slot hitbox matches rendering");
        check(find(screen,area.getX()+57,area.getY()+58)==menu.slots.get(10),"Visible last slot hitbox matches 18px grid");
        tab=screen.augmentTabArea();screen.mouseClicked(tab.getX()+8,tab.getY()+8,0);
        area=screen.augmentPanelArea();check(!screen.augmentsOpen()&&find(screen,area.getX()+39,area.getY()+40)==null,"Collapse disables hitbox immediately");
        check(saved.equals(menu.machine.augments.serializeNBT(registry)),"Repeated toggle preserves every installed item");
        screen.init(Minecraft.getInstance(),320,240);tab=screen.augmentTabArea();screen.mouseClicked(tab.getX()+8,tab.getY()+8,0);
        area=screen.augmentPanelArea();check(area.getX()+area.getWidth()<=316&&find(screen,area.getX()+39,area.getY()+40)==menu.slots.get(7),"Narrow-screen repositioning keeps slots and hitboxes aligned");
        tab=screen.augmentTabArea();screen.mouseClicked(tab.getX()+8,tab.getY()+8,0);screen.init(Minecraft.getInstance(),width,height);
        check(GrowerScreen.emptyAugmentTooltip().getString().equals("Augment Slot"),"Empty tooltip is exactly the translated Augment Slot label");
        var item=ModItems.GROWTH_ACCELERATOR_AUGMENT.get();var normal=item.getDefaultInstance().getTooltipLines(Item.TooltipContext.EMPTY,null,TooltipFlag.NORMAL);
        check(normal.stream().anyMatch(c->c.getString().equals("Hold [Shift] for details")),"Normal item hover has Shift hint");
        check(normal.stream().noneMatch(c->c.getString().contains("crimeadditions:")||c.getString().contains("drive_tuning")||c.getString().contains("THROUGHPUT")),"Normal tooltip contains no internal IDs or categories");
        var detail=item.tooltip(true,false).stream().map(c->c.getString()).toList();
        check(detail.contains("+25% Growth Speed")&&detail.contains("+35% FE Usage")&&detail.contains("Industrial Grower")&&detail.contains("Hold [Ctrl] for compatibility"),"Shift details use actual effects and translated labels");
        var compatibility=item.tooltip(false,true).stream().map(c->c.getString()).toList();
        check(compatibility.contains("Efficiency Module")&&compatibility.contains("3")&&compatibility.stream().noneMatch(s->s.contains("crimeadditions:")),"Ctrl shows human-readable conflicts and installed limit");
        check(ModItems.ARBOREAL_AUGMENT.get().tooltip(true,false).stream().anyMatch(c->c.getString().equals("Unlocks Tree & Sapling Recipes")),"Tree specialization uses understandable language");
        check(saved.equals(menu.machine.augments.serializeNBT(registry)),"Resize and tooltip checks never mutate machine contents");
        System.out.println("GROWER_GUI_REGRESSION_PASSED: collapsed/open hitboxes, toggling, inventory preservation, narrow-screen positioning, viewer exclusion and normal/Shift/Ctrl tooltips");
    }
    private GrowerGuiRegression(){}
}
