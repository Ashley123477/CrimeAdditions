package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.CrimeAdditions;
import com.ashley.crimeadditions.registry.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.*;
import net.minecraft.client.renderer.ItemBlockRenderTypes;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.extensions.common.*;

@EventBusSubscriber(modid = CrimeAdditions.MODID, value = Dist.CLIENT)
public final class CrimeAdditionsClient {
    private static final ModelLayerLocation CLOTHING = new ModelLayerLocation(CrimeAdditions.id("uniform"), "main");
    private static final ModelLayerLocation TROUSERS = new ModelLayerLocation(CrimeAdditions.id("uniform_pants"), "main");
    private static HumanoidModel<LivingEntity> uniform, trousers, boots;
    @SubscribeEvent
    public static void renderers(EntityRenderersEvent.RegisterRenderers event){event.registerBlockEntityRenderer(ModMachines.GROWER.get(),GrowerRenderer::new);}
    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            ItemBlockRenderTypes.setRenderLayer(ModAgriculture.CARROT_CAKE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModAgriculture.CHOCOLATE_CAKE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModAgriculture.SPICE_CAKE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModAgriculture.POTION_CAKE.get(), RenderType.cutout());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.LIGHT_OIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_LIGHT_OIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HEAVY_OIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_HEAVY_OIL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.REFINED_FUEL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_REFINED_FUEL.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SUPERHEATED_OPIUM.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_SUPERHEATED_OPIUM.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.MOLTEN_OBSIDIAN.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_MOLTEN_OBSIDIAN.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.MOLTEN_REDSTONE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_MOLTEN_REDSTONE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.HYDROCHLORIC_ACID.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_HYDROCHLORIC_ACID.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.LATEX.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_LATEX.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.SEWAGE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_SEWAGE.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.VENOM.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_VENOM.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.MONEY_INK.get(), RenderType.translucent());
            ItemBlockRenderTypes.setRenderLayer(ModFluids.FLOWING_MONEY_INK.get(), RenderType.translucent());
        });
    }
    @SubscribeEvent
    public static void layers(EntityRenderersEvent.RegisterLayerDefinitions event) {
        // Close-fitting cloth instead of bulky vanilla armor dilation.
        event.registerLayerDefinition(CLOTHING, () -> LayerDefinition.create(
                HumanoidModel.createMesh(new CubeDeformation(0.20f), 0), 64, 32));
        event.registerLayerDefinition(TROUSERS, () -> LayerDefinition.create(
                HumanoidModel.createMesh(new CubeDeformation(0.10f), 0), 64, 32));
    }
    @SubscribeEvent
    public static void rebake(EntityRenderersEvent.AddLayers event) { uniform = null; trousers = null; boots = null; }

    private static HumanoidModel<LivingEntity> bootsModel() {
        var root = Minecraft.getInstance().getEntityModels().bakeLayer(CLOTHING);
        var parts = new java.util.HashMap<String, ModelPart>();
        for (var name : java.util.List.of("head", "hat", "body", "right_arm", "left_arm"))
            parts.put(name, root.getChild(name));
        for (boolean left : new boolean[]{false, true}) {
            // Keep the original foot UVs and surface positions, omitting the
            // transparent upper leg. Preview renderers measure geometry, not alpha.
            var sides = new ModelPart.Cube(0, 25, -2, 9.15f, -2, 4, 3, 4,
                    .2f, .05f, .2f, left, 64, 32,
                    java.util.EnumSet.of(net.minecraft.core.Direction.NORTH, net.minecraft.core.Direction.SOUTH,
                            net.minecraft.core.Direction.EAST, net.minecraft.core.Direction.WEST));
            var sole = new ModelPart.Cube(0, 16, -2, 9.15f, -2, 4, 3, 4,
                    .2f, .05f, .2f, left, 64, 32, java.util.EnumSet.of(net.minecraft.core.Direction.UP));
            var leg = new ModelPart(java.util.List.of(sides, sole), java.util.Map.of());
            var pose = PartPose.offset(left ? 1.9f : -1.9f, 12, 0);
            leg.setInitialPose(pose); leg.loadPose(pose);
            parts.put(left ? "left_leg" : "right_leg", leg);
        }
        return new HumanoidModel<>(new ModelPart(java.util.List.of(), parts));
    }
    @SubscribeEvent
    public static void extensions(RegisterClientExtensionsEvent event) {
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xFFD6A23B; }
        }, ModFluids.LIGHT_OIL_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xFF392719; }
        }, ModFluids.HEAVY_OIL_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xE8F4DD73; }
        }, ModFluids.REFINED_FUEL_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xFFA52A2A; }
        }, ModFluids.SUPERHEATED_OPIUM_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return CrimeAdditions.id("block/molten_obsidian_still"); }
            @Override public ResourceLocation getFlowingTexture() { return CrimeAdditions.id("block/molten_obsidian_flow"); }
            @Override public int getTintColor() { return 0xFFFFFFFF; }
        }, ModFluids.MOLTEN_OBSIDIAN_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xFFFF2414; }
        }, ModFluids.MOLTEN_REDSTONE_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xB0E4EACF; }
        }, ModFluids.HYDROCHLORIC_ACID_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xFFF5F1E5; }
        }, ModFluids.LATEX_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xF017241E; }
        }, ModFluids.MONEY_INK_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return CrimeAdditions.id("block/sewage_still"); }
            @Override public ResourceLocation getFlowingTexture() { return CrimeAdditions.id("block/sewage_flow"); }
            @Override public int getTintColor() { return 0xDFFFFFFF; }
        }, ModFluids.SEWAGE_TYPE.get());
        event.registerFluidType(new IClientFluidTypeExtensions() {
            @Override public ResourceLocation getStillTexture() { return ResourceLocation.withDefaultNamespace("block/water_still"); }
            @Override public ResourceLocation getFlowingTexture() { return ResourceLocation.withDefaultNamespace("block/water_flow"); }
            @Override public int getTintColor() { return 0xE680C52A; }
        }, ModFluids.VENOM_TYPE.get());
        event.registerItem(new IClientItemExtensions() {
            @Override
            public HumanoidModel<?> getHumanoidArmorModel(LivingEntity entity, ItemStack stack, EquipmentSlot slot, HumanoidModel<?> original) {
                if (slot == EquipmentSlot.LEGS) {
                    if (trousers == null) {
                        trousers = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(TROUSERS));
                        // The shirt supplies the waist; the pants texture has no torso.
                        trousers.body.skipDraw = true;
                    }
                    return trousers;
                }
                if (slot == EquipmentSlot.FEET) {
                    if (boots == null) boots = bootsModel();
                    return boots;
                }
                if (uniform == null) uniform = new HumanoidModel<>(Minecraft.getInstance().getEntityModels().bakeLayer(CLOTHING));
                return uniform;
            }
        }, ModEquipment.PRISON_JUMPSUIT.get(), ModEquipment.ORANGE_JUMPSUIT_PANTS.get(), ModEquipment.ORANGE_JUMPSUIT_BOOTS.get());
    }
    @SubscribeEvent
    public static void itemColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Item event) {
        event.register((stack, tint) -> tint == 1 ? com.ashley.crimeadditions.block.PotionCakeBlockEntity.frostingColor(stack.getOrDefault(net.minecraft.core.component.DataComponents.POTION_CONTENTS,
                net.minecraft.world.item.alchemy.PotionContents.EMPTY)) : -1, ModAgriculture.POTION_CAKE_ITEM.get());
        event.register(new net.neoforged.neoforge.client.model.DynamicFluidContainerModel.Colors(),
                ModItems.HYDROCHLORIC_ACID_BUCKET.get(), ModItems.LIGHT_OIL_BUCKET.get(),
                ModItems.HEAVY_OIL_BUCKET.get(), ModItems.REFINED_FUEL_BUCKET.get());
    }
    @SubscribeEvent
    public static void blockColors(net.neoforged.neoforge.client.event.RegisterColorHandlersEvent.Block event) {
        event.register((state, level, pos, tint) -> {
            if (tint != 0) return -1;
            if (level != null && pos != null && level.getBlockEntity(pos) instanceof com.ashley.crimeadditions.block.PotionCakeBlockEntity cake)
                return com.ashley.crimeadditions.block.PotionCakeBlockEntity.frostingColor(cake.contents());
            return com.ashley.crimeadditions.block.PotionCakeBlockEntity.frostingColor(net.minecraft.world.item.alchemy.PotionContents.EMPTY);
        }, ModAgriculture.POTION_CAKE.get());
    }
    @SubscribeEvent
    public static void screens(net.neoforged.neoforge.client.event.RegisterMenuScreensEvent event) { event.register(ModMachines.MENU.get(), GrowerScreen::new); }
    private CrimeAdditionsClient() {}
}
