package com.ashley.crimeadditions.gametest;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import com.mojang.math.Axis;
import com.mojang.blaze3d.platform.Lighting;
import net.minecraft.client.model.PlayerModel;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import java.nio.file.Files;
import java.nio.file.Path;

/** Opt-in development-only renderer check, excluded from the release jar. Never opens a world. */
@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class ClientVisualSmoke {
    private static int ticks;
    private static boolean opened;
    @SubscribeEvent
    public static void tick(ClientTickEvent.Post event) {
        if ((!Boolean.getBoolean("crimeadditions.visualSmoke") && !Boolean.getBoolean("crimeadditions.growerVisualSmoke") && !Boolean.getBoolean("crimeadditions.permanentVisualSmoke")) || opened) return;
        var mc = Minecraft.getInstance();
        if (++ticks > 100 && mc.getOverlay() == null && mc.screen != null) {
            opened = true;
            mc.setScreen(Boolean.getBoolean("crimeadditions.permanentVisualSmoke") ? new PermanentPreview()
                    : Boolean.getBoolean("crimeadditions.growerVisualSmoke") ? new GrowerPreview() : new Preview());
        }
    }

    private static class PermanentPreview extends Screen {
        private int frames;
        PermanentPreview() { super(Component.literal("Permanent content render check")); }
        @Override protected void init() {
            for (var entry : ModItems.ITEMS.getEntries()) {
                var model = minecraft.getItemRenderer().getModel(entry.get().getDefaultInstance(), null, null, 0);
                if (model == minecraft.getModelManager().getMissingModel()) throw new IllegalStateException("Missing model: " + entry.getId());
                if (!net.minecraft.locale.Language.getInstance().has(entry.get().getDescriptionId())) throw new IllegalStateException("Missing translation: " + entry.getId());
            }
            var extensions = net.neoforged.neoforge.client.extensions.common.IClientFluidTypeExtensions.of(ModFluids.MONEY_INK_TYPE.get());
            var atlas = Minecraft.getInstance().getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS);
            for (var location : java.util.List.of(extensions.getStillTexture(), extensions.getFlowingTexture()))
                if (atlas.apply(location).contents().name().equals(net.minecraft.client.renderer.texture.MissingTextureAtlasSprite.getLocation()))
                    throw new IllegalStateException("Missing ink sprite: " + location);
        }
        @Override public void renderBackground(GuiGraphics g, int x, int y, float partial) { g.fill(0, 0, width, height, 0xFF24272C); }
        @Override public void render(GuiGraphics g, int mx, int my, float partial) {
            renderBackground(g, mx, my, partial);
            g.drawCenteredString(font, "CrimeAdditions · Permanent content", width / 2, 12, 0xE4E8DE);
            var items = java.util.List.of(ModItems.SULFURIDE_DUST, ModItems.MONEY_INK_BUCKET, ModItems.WET_BILL,
                    ModItems.DRY_UNPRESSED_BILL, ModItems.COUNTERFEIT_MONEY_PRESS, ModItems.PRESSED_BILL,
                    ModItems.COUNTERFEIT_MONEY, ModItems.HYDROCHLORIC_ACID_BUCKET);
            for (int i=0; i<items.size(); i++) {
                int cell=width/4, x=(i%4)*cell, y=50+(i/4)*120;
                g.pose().pushPose(); g.pose().translate(x+(cell-64)/2, y, 0); g.pose().scale(4,4,1);
                g.renderItem(items.get(i).get().getDefaultInstance(), 0, 0); g.pose().popPose();
                int lineY=y+74;
                for (var line:font.split(items.get(i).get().getDescription(),cell-8)) {
                    g.drawCenteredString(font, line, x+cell/2, lineY, 0xCED5C6); lineY+=10;
                }
            }
            g.flush();
            if (++frames==40) {
                try (var image=Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                    var path=Path.of("screenshots/permanent-content.png"); Files.createDirectories(path.getParent()); image.writeToFile(path);
                } catch (java.io.IOException e) { throw new RuntimeException(e); }
                System.out.println("PERMANENT_CONTENT_RENDER_PASS: all item models, translations and ink atlas sprites");
                minecraft.stop();
            }
        }
    }

    private static class GrowerPreview extends Screen {
        private com.ashley.crimeadditions.client.GrowerScreen grower;
        private com.ashley.crimeadditions.machine.GrowerBlockEntity idleSample,activeSample;
        private int frames;
        private com.ashley.crimeadditions.machine.GrowerMenu menu;
        GrowerPreview(){super(Component.literal("Grower visual check"));}
        @Override protected void init(){
            if(net.neoforged.fml.ModList.get().isLoaded("emi")) {
                try { Class.forName("com.ashley.crimeadditions.gametest.EmiIntegrationCheck").getMethod("run").invoke(null); }
                catch(ReflectiveOperationException e) { throw new RuntimeException("EMI integration check failed",e); }
            }
            var inv=new net.minecraft.world.entity.player.Inventory(null);
            var machine=new com.ashley.crimeadditions.machine.GrowerBlockEntity(net.minecraft.core.BlockPos.ZERO,ModBlocks.INDUSTRIAL_GROWER.get().defaultBlockState());
            machine.inventory.setStackInSlot(0,new ItemStack(net.minecraft.world.item.Items.WHEAT_SEEDS,32));
            machine.inventory.setStackInSlot(1,new ItemStack(ModItems.PHYTOGRO.get(),24));
            machine.inventory.setStackInSlot(2,new ItemStack(net.minecraft.world.item.Items.DIRT));
            machine.inventory.setStackInSlot(3,new ItemStack(net.minecraft.world.item.Items.WHEAT,48));
            inv.setItem(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get(),64));inv.setItem(1,new ItemStack(ModItems.APATITE_DUST.get()));inv.setItem(2,new ItemStack(ModItems.PHYTOGRO.get()));
            machine.augments.setStackInSlot(0,new ItemStack(ModItems.GROWTH_ACCELERATOR_AUGMENT.get()));
            machine.augments.setStackInSlot(1,new ItemStack(ModItems.NUTRIENT_RECYCLER_AUGMENT.get()));
            machine.augments.setStackInSlot(2,new ItemStack(ModItems.WATER_RECYCLER_AUGMENT.get()));
            machine.augments.setStackInSlot(3,new ItemStack(ModItems.YIELD_OPTIMIZER_AUGMENT.get()));
            int[] values={640000,11000,170,320,0,0,machine.sides.packed(),12500,19602,7500,2000,1500,10000,24503,62727,197};
            var data=new net.minecraft.world.inventory.ContainerData(){public int get(int i){return(values[i/2]>>((i%2)*16))&65535;}public void set(int i,int v){}public int getCount(){return 32;}};
            menu=new com.ashley.crimeadditions.machine.GrowerMenu(0,inv,machine,data);
            grower=new com.ashley.crimeadditions.client.GrowerScreen(menu,inv,machine.getDisplayName());
            grower.init(minecraft,width,height);
            GrowerGuiRegression.run(grower,menu,width,height);
            idleSample=new com.ashley.crimeadditions.machine.GrowerBlockEntity(net.minecraft.core.BlockPos.ZERO,ModBlocks.INDUSTRIAL_GROWER.get().defaultBlockState());
            activeSample=new com.ashley.crimeadditions.machine.GrowerBlockEntity(net.minecraft.core.BlockPos.ZERO,ModBlocks.INDUSTRIAL_GROWER.get().defaultBlockState().setValue(com.ashley.crimeadditions.machine.GrowerBlock.ACTIVE,true));
        }
        @Override public void renderBackground(GuiGraphics g,int x,int y,float partial){g.fill(0,0,width,height,0xFF30353C);}
        @Override public void render(GuiGraphics g,int x,int y,float partial){
            g.fill(0,0,width,height,0xFF30353C);
            int frame=++frames;
            if(frame==41){var tab=grower.augmentTabArea();grower.mouseClicked(tab.getX()+8,tab.getY()+8,0);}
            if(frame==64)menu.machine.augments.extractItem(3,1,false);
            if(frame==65)menu.machine.augments.setStackInSlot(3,new ItemStack(ModItems.YIELD_OPTIMIZER_AUGMENT.get()));
            if(frame==72){var area=grower.augmentPanelArea();grower.mouseClicked(area.getX()+8,area.getY()+136,0);}
            var area=grower.augmentPanelArea();int mx=-100,my=-100;
            if(frame==62){mx=area.getX()+48;my=area.getY()+104;}
            if(frame==64){mx=area.getX()+57;my=area.getY()+58;}
            if(frame==66){mx=area.getX()+39;my=area.getY()+40;}
            grower.render(g,mx,my,partial);
            drawMachine(g,idleSample,55,115);drawMachine(g,activeSample,55,220);
            g.drawString(font,"Idle",43,76,0xFFDDDDDD,false);g.drawString(font,"Active",37,181,0xFFDDDDDD,false);
            if(frame==68||frame==70){
                var item=ModItems.GROWTH_ACCELERATOR_AUGMENT.get();var lines=new java.util.ArrayList<Component>();lines.add(item.getDescription());lines.addAll(item.tooltip(frame==68,frame==70));
                g.renderComponentTooltip(font,lines,area.getX()+39,area.getY()+40);
            }
            g.flush();
            String file=switch(frame){case 40->"grower-collapsed.png";case 60->"grower-expanded.png";case 62->"grower-statistics.png";case 64->"grower-empty-augment.png";case 66->"grower-tooltip-normal.png";case 68->"grower-tooltip-shift.png";case 70->"grower-tooltip-ctrl.png";case 74->"grower-sides.png";default->null;};
            if(file!=null)try(var image=Screenshot.takeScreenshot(minecraft.getMainRenderTarget())){
                Path path=Path.of("screenshots/"+file);Files.createDirectories(path.getParent());image.writeToFile(path);
            }catch(Exception e){throw new RuntimeException(e);}
            if(frame>76)minecraft.stop();
        }
        private void drawMachine(GuiGraphics g,com.ashley.crimeadditions.machine.GrowerBlockEntity machine,int x,int y){
            g.pose().pushPose();g.pose().translate(x,y,100);g.pose().scale(36,-36,36);
            g.pose().mulPose(Axis.XP.rotationDegrees(25));g.pose().mulPose(Axis.YP.rotationDegrees(135));g.pose().translate(-.5,-.5,-.5);
            var buffers=minecraft.renderBuffers().bufferSource();
            minecraft.getBlockRenderer().renderSingleBlock(machine.getBlockState(),g.pose(),buffers,0xF000F0,OverlayTexture.NO_OVERLAY);
            new com.ashley.crimeadditions.client.GrowerRenderer(null).render(machine,frames*.75f,g.pose(),buffers,0xF000F0,OverlayTexture.NO_OVERLAY);
            g.flush();g.pose().popPose();
        }
    }
    private static class Preview extends Screen {
        private int frames;
        Preview() { super(Component.literal("CrimeAdditions visual smoke test")); }
        @Override public void renderBackground(GuiGraphics graphics, int x, int y, float partial) {}
        @Override public void render(GuiGraphics g, int mouseX, int mouseY, float partial) {
            g.fill(0, 0, width, height, 0xFF20262B);
            g.drawCenteredString(font, "CrimeAdditions · Orange Jumpsuit", width / 2, 12, 0xFFF0D5);
            g.drawCenteredString(font, "NeoForge 1.21.1 renderer / custom clothing model", width / 2, 27, 0xBCC7CD);
            for (int i = 0; i < 2; i++) {
                var id = CrimeAdditions.id("block/" + (i == 0 ? "sewage_still" : "sewage_flow"));
                var sprite = minecraft.getTextureAtlas(net.minecraft.world.inventory.InventoryMenu.BLOCK_ATLAS).apply(id);
                if (!sprite.contents().name().equals(id)) throw new IllegalStateException("Missing sewage atlas sprite: " + id);
                g.blit(width / 2 - 38 + i * 42, 47, 0, 32, 32, sprite);
            }
            drawUniform(g, width * .30f, 93, -12);
            drawUniform(g, width * .70f, 93, 168);
            g.drawCenteredString(font, "FRONT", (int)(width * .30f), height - 65, 0xBCC7CD);
            g.drawCenteredString(font, "BACK", (int)(width * .70f), height - 65, 0xBCC7CD);
            int x = width/2 - 88;
            for (var entry : ModItems.ITEMS.getEntries()) {
                g.renderItem(entry.get().getDefaultInstance(), x, height - 44);
                x += 22;
            }
            g.drawCenteredString(font, "Controlled-mine ores · Sulfur · Niter · Sewage", width / 2, height - 18, 0xBCC7CD);
            g.flush();
            if (++frames == 40) {
                try (var image = Screenshot.takeScreenshot(minecraft.getMainRenderTarget())) {
                    Path file = Path.of("screenshots/crimeadditions-visual-smoke.png");
                    Files.createDirectories(file.getParent());
                    image.writeToFile(file);
                    CrimeAdditionsTestLog.success();
                } catch (Exception e) { throw new RuntimeException("Visual smoke screenshot failed", e); }
            }
            if (frames > 45) minecraft.stop();
        }
        private void drawUniform(GuiGraphics g, float x, float y, float rotation) {
            float scale = (height - 130) / 2.0f;
            var original = new HumanoidModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER_OUTER_ARMOR));
            Lighting.setupForFlatItems();
            var player = new PlayerModel<>(minecraft.getEntityModels().bakeLayer(ModelLayers.PLAYER), false);
            player.young = false;
            g.pose().pushPose();
            g.pose().translate(x, y, 100);
            g.pose().scale(scale, scale, -scale);
            g.pose().mulPose(Axis.YP.rotationDegrees(rotation));
            var skin = ResourceLocation.withDefaultNamespace("textures/entity/player/wide/steve.png");
            player.hat.visible = player.jacket.visible = player.leftSleeve.visible = player.rightSleeve.visible = player.leftPants.visible = player.rightPants.visible = false;
            player.renderToBuffer(g.pose(), minecraft.renderBuffers().bufferSource().getBuffer(RenderType.entityCutoutNoCull(skin)), 0xF000F0, OverlayTexture.NO_OVERLAY);
            g.flush();
            for (int slot = 0; slot < 3; slot++) {
                var item = slot == 0 ? ModEquipment.PRISON_JUMPSUIT.get() : slot == 1 ? ModEquipment.ORANGE_JUMPSUIT_PANTS.get() : ModEquipment.ORANGE_JUMPSUIT_BOOTS.get();
                var equipmentSlot = slot == 0 ? EquipmentSlot.CHEST : slot == 1 ? EquipmentSlot.LEGS : EquipmentSlot.FEET;
                var model = IClientItemExtensions.of(item).getHumanoidArmorModel(null, new ItemStack(item), equipmentSlot, original);
                model.young = false;
                model.setAllVisible(false);
                model.body.visible = slot < 2;
                model.leftArm.visible = model.rightArm.visible = slot == 0;
                model.leftLeg.visible = model.rightLeg.visible = slot > 0;
                var texture = CrimeAdditions.id("textures/models/armor/orange_jumpsuit_layer_" + (slot == 1 ? "2" : "1") + ".png");
                model.renderToBuffer(g.pose(), minecraft.renderBuffers().bufferSource().getBuffer(RenderType.entityCutoutNoCull(texture)), 0xF000F0, OverlayTexture.NO_OVERLAY);
                g.flush();
            }
            g.pose().popPose();
            Lighting.setupFor3DItems();
        }
    }
    private static class CrimeAdditionsTestLog {
        static void success() { com.mojang.logging.LogUtils.getLogger().info("CrimeAdditions client visual smoke rendered successfully"); }
    }
}

