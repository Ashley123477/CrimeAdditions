package com.ashley.crimeadditions.compat;

import com.ashley.crimeadditions.CrimeAdditions;

import com.ashley.crimeadditions.machine.GrowingRecipe;

import com.ashley.crimeadditions.registry.*;

import com.ashley.crimeadditions.client.GrowerScreen;

import mezz.jei.api.*;

import mezz.jei.api.constants.VanillaTypes;

import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;

import mezz.jei.api.gui.drawable.IDrawable;

import mezz.jei.api.gui.ingredient.IRecipeSlotsView;

import mezz.jei.api.helpers.IGuiHelper;

import mezz.jei.api.recipe.*;

import mezz.jei.api.recipe.category.IRecipeCategory;

import mezz.jei.api.registration.*;

import net.minecraft.client.Minecraft;

import net.minecraft.client.gui.GuiGraphics;

import net.minecraft.network.chat.Component;

import net.minecraft.resources.ResourceLocation;

import net.minecraft.world.item.ItemStack;

import net.minecraft.world.level.material.Fluids;

/** Loaded by JEI's annotation discovery only; no core/client registration references this class. */

@JeiPlugin

public final class GrowerJeiPlugin implements IModPlugin {

    public static final RecipeType<GrowingRecipe> TYPE=RecipeType.create(CrimeAdditions.MODID,"industrial_growing",GrowingRecipe.class);

    public ResourceLocation getPluginUid(){return CrimeAdditions.id("jei");}

    public void registerCategories(IRecipeCategoryRegistration r){r.addRecipeCategories(new Category(r.getJeiHelpers().getGuiHelper()));}

    public void registerRecipes(IRecipeRegistration r){var level=Minecraft.getInstance().level;if(level!=null)r.addRecipes(TYPE,level.getRecipeManager().getAllRecipesFor(ModMachines.GROWING.get()).stream().map(h->h.value()).toList());}

    public void registerRecipeCatalysts(IRecipeCatalystRegistration r){r.addRecipeCatalyst(new ItemStack(ModItems.INDUSTRIAL_GROWER.get()),TYPE);}

    public void registerGuiHandlers(IGuiHandlerRegistration r){r.addRecipeClickArea(GrowerScreen.class,88,28,18,18,TYPE);
        r.addGuiContainerHandler(GrowerScreen.class,new mezz.jei.api.gui.handlers.IGuiContainerHandler<GrowerScreen>() {
            public java.util.List<net.minecraft.client.renderer.Rect2i> getGuiExtraAreas(GrowerScreen screen){return java.util.List.of(screen.sideTabArea());}
        });}

    private static class Category implements IRecipeCategory<GrowingRecipe> {

        final IDrawable icon;Category(IGuiHelper helper){icon=helper.createDrawableIngredient(VanillaTypes.ITEM_STACK,new ItemStack(ModItems.INDUSTRIAL_GROWER.get()));}

        public RecipeType<GrowingRecipe> getRecipeType(){return TYPE;}public Component getTitle(){return Component.literal("Industrial Growing");}

        public IDrawable getIcon(){return icon;}public int getWidth(){return 170;}public int getHeight(){return 110;}

        public void setRecipe(IRecipeLayoutBuilder b,GrowingRecipe r,IFocusGroup f){

            b.addSlot(RecipeIngredientRole.INPUT,3,15).addIngredients(r.plant()).setStandardSlotBackground().addRichTooltipCallback((slot,tip)->{tip.add(Component.literal(r.consumePlant()?"Consumed: 1 per batch":"Returned to output; retention requires an augment"));r.requiredAugment().ifPresent(id->tip.add(Component.translatable("gui.crimeadditions.requires_augment",net.minecraft.core.registries.BuiltInRegistries.ITEM.containsKey(id)?net.minecraft.core.registries.BuiltInRegistries.ITEM.get(id).getDescription():Component.translatable("gui.crimeadditions.unknown_augment"))));});
            if(!r.consumePlant())b.addSlot(RecipeIngredientRole.OUTPUT,3,38).addIngredients(r.plant()).setStandardSlotBackground().addRichTooltipCallback((slot,tip)->tip.add(Component.literal("Returned plant: 1 per batch")));

            b.addSlot(RecipeIngredientRole.INPUT,26,15).addItemStack(new ItemStack(ModItems.PHYTOGRO.get(),r.phytogro())).setStandardSlotBackground();

            r.substrate().ifPresent(s->b.addSlot(RecipeIngredientRole.CATALYST,49,15).addIngredients(s).setStandardSlotBackground().addRichTooltipCallback((slot,tip)->tip.add(Component.literal("Substrate retained"))));

            b.addSlot(RecipeIngredientRole.INPUT,73,15).addFluidStack(Fluids.WATER,r.water()).setFluidRenderer(r.water(),false,12,16);

            for(int i=0;i<r.outputs().size();i++){var y=r.outputs().get(i);b.addSlot(RecipeIngredientRole.OUTPUT,109+(i%2)*23,15+(i/2)*23).addItemStack(y.item().copyWithCount(y.max())).setStandardSlotBackground().addRichTooltipCallback((slot,tip)->{tip.add(Component.literal("Count: "+y.min()+"-"+y.max()));tip.add(Component.literal("Chance: "+Math.round(y.chance()*100)+"%"));});}

        }

        public void draw(GrowingRecipe r,IRecipeSlotsView slots,GuiGraphics g,double mx,double my){var font=Minecraft.getInstance().font;

            g.drawString(font,"Inputs                 Harvest",2,0,0x444444,false);

            g.drawString(font,r.water()+" mB Water / "+r.phytogro()+" Phyto-Gro",2,65,0x444444,false);

            g.drawString(font,String.format(java.util.Locale.ROOT,"%,d FE / %.1f seconds",r.energy(),r.duration()/20.0),2,79,0x444444,false);

            g.drawString(font,r.consumePlant()?"Plant consumed":"Plant returned to output",2,94,0x356B35,false);

        }

    }

}


