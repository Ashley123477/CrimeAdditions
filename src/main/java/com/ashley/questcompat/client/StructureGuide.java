package com.ashley.questcompat.client;
import com.ashley.questcompat.*;
import com.mojang.blaze3d.vertex.*;
import dev.ftb.mods.ftbquests.client.ClientQuestFile;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.*;
import net.minecraft.core.*;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.neoforge.client.event.*;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import java.util.*;

@EventBusSubscriber(modid=QuestCompat.MOD_ID,value=Dist.CLIENT)
public final class StructureGuide {
    private static StructureTask task;
    private static StructureModel model;
    private static BlockPos base=BlockPos.ZERO;
    private static Rotation rotation=Rotation.NONE;
    private static boolean locked;
    private static net.minecraft.resources.ResourceLocation dimension;
    private static final Map<BlockPos,BlockEntity> ENTITIES=new HashMap<>();
    private static PreviewWorld cachedWorld;
    public static void toggle(StructureTask selected){
        var mc=Minecraft.getInstance();
        if(task!=null && task.id==selected.id && model!=null && locked){submit();return;}
        task=selected;model=null;locked=false;ENTITIES.clear();cachedWorld=null;
        PacketDistributor.sendToServer(new StructureNetwork.Request(task.id,BlockPos.ZERO,0,0));
        mc.setScreen(null);
    }
    public static void receive(StructureNetwork.Preview preview){
        var mc=Minecraft.getInstance();if(mc.level==null)return;
        var current=ClientQuestFile.INSTANCE.getBase(preview.task());if(!(current instanceof StructureTask st))return;
        if(preview.rotation()<0 || preview.rotation()>=Rotation.values().length)return;
        task=st;model=StructureModel.decode(preview.template(),mc.level.registryAccess());dimension=mc.level.dimension().location();base=preview.base();rotation=Rotation.values()[preview.rotation()];locked=preview.locked();ENTITIES.clear();
        message(locked?"Structure guide locked. Build the preview, then click its task to validate. Unfiltered right-click validation uses an empty hand.":"Right-click to lock the structure guide.");
    }
    private static void message(String text){var mc=Minecraft.getInstance();if(mc.player!=null)mc.player.displayClientMessage(Component.literal(text),false);}
    private static void submit(){
        var mc=Minecraft.getInstance();if(model==null || task==null || !locked || mc.level==null)return;
        var mismatch=model.mismatch(mc.level,base,rotation,task.ignoreState());
        if(mismatch!=null){message("Incomplete at "+mismatch.position().toShortString()+": expected "+mismatch.expected()+", found "+mismatch.actual());return;}
        PacketDistributor.sendToServer(new StructureNetwork.Request(task.id,base,rotation.ordinal(),2));
    }
    @SubscribeEvent public static void click(PlayerInteractEvent.RightClickBlock e){
        var mc=Minecraft.getInstance();if(!e.getLevel().isClientSide() || e.getHand()!=InteractionHand.MAIN_HAND || task==null || model==null)return;
        if(!locked){if(task.rightClick() && !task.validationItem(e.getItemStack()))return;updatePosition();PacketDistributor.sendToServer(new StructureNetwork.Request(task.id,base,rotation.ordinal(),1));e.setCanceled(true);}
        else if(task.validationClick(e.getItemStack())){submit();e.setCanceled(true);}
    }
    @SubscribeEvent public static void logout(ClientPlayerNetworkEvent.LoggingOut e){task=null;model=null;ENTITIES.clear();cachedWorld=null;}
    private static void updatePosition(){var mc=Minecraft.getInstance();if(mc.player!=null && mc.hitResult instanceof BlockHitResult hit && hit.getType()==HitResult.Type.BLOCK){var next=hit.getBlockPos().relative(hit.getDirection());var facing=StructureModel.facing(mc.player.getDirection());if(!next.equals(base) || facing!=rotation)ENTITIES.clear();base=next;rotation=facing;}}
    @SubscribeEvent public static void render(RenderLevelStageEvent e){
        var mc=Minecraft.getInstance();if(e.getStage()!=RenderLevelStageEvent.Stage.AFTER_TRANSLUCENT_BLOCKS || mc.level==null || task==null || model==null)return;
        if(!mc.level.dimension().location().equals(dimension)){task=null;model=null;ENTITIES.clear();cachedWorld=null;return;}
        if(ClientQuestFile.INSTANCE.selfTeamData.isCompleted(task)){task=null;model=null;ENTITIES.clear();cachedWorld=null;return;}
        if(!locked)updatePosition();
        int layer=Integer.MAX_VALUE;if(locked && task.layerMode())for(var cell:model.cells()){var pos=model.position(cell,base,rotation);if(!StructureModel.equal(cell.state().rotate(rotation),mc.level.getBlockState(pos),task.ignoreState()))layer=Math.min(layer,cell.position().getY());}
        var pose=e.getPoseStack();var camera=e.getCamera().getPosition();
        var buffers=mc.renderBuffers().bufferSource();
        if(cachedWorld==null || !cachedWorld.matches(mc.level,model,base,rotation))cachedWorld=new PreviewWorld(mc.level,model,base,rotation);
        var previewWorld=cachedWorld;
        for(var cell:model.cells()){
            if(locked && task.layerMode() && cell.position().getY()!=layer)continue;
            var pos=model.position(cell,base,rotation);var expected=cell.state().rotate(rotation);var actual=mc.level.getBlockState(pos);
            if(locked && StructureModel.equal(expected,actual,task.ignoreState()))continue;
            pose.pushPose();pose.translate(pos.getX()-camera.x,pos.getY()-camera.y,pos.getZ()-camera.z);
            var faded=new FadedBuffers(buffers,actual.isAir()?0.4f:0.65f,!actual.isAir());
            BlockEntity be=null;
            if(cell.blockEntity()!=null){
                be=ENTITIES.computeIfAbsent(pos,p->{var n=cell.blockEntity().copy();n.putInt("x",p.getX());n.putInt("y",p.getY());n.putInt("z",p.getZ());var entity=BlockEntity.loadStatic(p,expected,n,mc.level.registryAccess());if(entity!=null)entity.setLevel(mc.level);return entity;});
            }
            if(!expected.isAir()){var data=be==null?net.neoforged.neoforge.client.model.data.ModelData.EMPTY:be.getModelData();data=mc.getBlockRenderer().getBlockModel(expected).getModelData(previewWorld,pos,expected,data);mc.getBlockRenderer().renderSingleBlock(expected,pose,faded,LightTexture.FULL_BRIGHT,net.minecraft.client.renderer.texture.OverlayTexture.NO_OVERLAY,data,RenderType.entityTranslucent(net.minecraft.client.renderer.texture.TextureAtlas.LOCATION_BLOCKS));}
            if(be!=null)mc.getBlockEntityRenderDispatcher().render(be,e.getPartialTick().getGameTimeDeltaPartialTick(false),pose,faded);
            if(!expected.getFluidState().isEmpty()){
                pose.pushPose();pose.translate(-(pos.getX()&15),-(pos.getY()&15),-(pos.getZ()&15));
                var consumer=new FadedConsumer(buffers.getBuffer(RenderType.translucent()),0.4f,false,pose.last().pose());
                mc.getBlockRenderer().renderLiquid(pos,previewWorld,consumer,expected,expected.getFluidState());pose.popPose();
            }
            var outline=buffers.getBuffer(RenderType.lines());LevelRenderer.renderLineBox(pose,outline,0,0,0,1,1,1,actual.isAir()?0.3f:1,actual.isAir()?0.8f:0.2f,1,0.7f);pose.popPose();
        }
        buffers.endBatch();
    }
    private record FadedBuffers(MultiBufferSource delegate,float alpha,boolean wrong) implements MultiBufferSource {
        public VertexConsumer getBuffer(RenderType type){
            // Block-entity renderers choose their own texture atlas. Preserve that texture
            // while selecting a blending shader so cutout models also become ghosts.
            if(type instanceof com.ashley.questcompat.mixin.PreviewRenderTypeAccessor access){var state=(com.ashley.questcompat.mixin.PreviewRenderStateAccessor)(Object)access.crimequests$state();var texture=((com.ashley.questcompat.mixin.PreviewTextureInvoker)(Object)state.crimequests$texture()).crimequests$textureLocation();if(texture.isPresent())type=RenderType.entityTranslucent(texture.get());}
            return new FadedConsumer(delegate.getBuffer(type),alpha,wrong,null);
        }
    }
    private record FadedConsumer(VertexConsumer delegate,float alpha,boolean wrong,org.joml.Matrix4f transform) implements VertexConsumer {
        public VertexConsumer addVertex(float x,float y,float z){if(transform==null)delegate.addVertex(x,y,z);else{var v=new org.joml.Vector3f(x,y,z);transform.transformPosition(v);delegate.addVertex(v.x,v.y,v.z);}return this;}
        public VertexConsumer setColor(int r,int g,int b,int a){delegate.setColor(wrong?255:r,wrong?g/2:g,wrong?b/2:b,(int)(a*alpha));return this;}
        public VertexConsumer setUv(float u,float v){delegate.setUv(u,v);return this;}
        public VertexConsumer setUv1(int u,int v){delegate.setUv1(u,v);return this;}
        public VertexConsumer setUv2(int u,int v){delegate.setUv2(u,v);return this;}
        public VertexConsumer setNormal(float x,float y,float z){delegate.setNormal(x,y,z);return this;}
    }
    private static final class PreviewWorld implements net.minecraft.world.level.BlockAndTintGetter {
        private final net.minecraft.client.multiplayer.ClientLevel level;private final Map<BlockPos,BlockState> states=new HashMap<>();
        private final StructureModel model;private final BlockPos base;private final Rotation rotation;
        PreviewWorld(net.minecraft.client.multiplayer.ClientLevel l,StructureModel m,BlockPos b,Rotation r){level=l;model=m;base=b;rotation=r;for(var c:m.cells())states.put(m.position(c,b,r),c.state().rotate(r));}
        boolean matches(net.minecraft.client.multiplayer.ClientLevel l,StructureModel m,BlockPos b,Rotation r){return level==l && model==m && base.equals(b) && rotation==r;}
        public BlockState getBlockState(BlockPos p){var state=states.get(p);return state!=null?state:level.getBlockState(p);}
        public net.minecraft.world.level.material.FluidState getFluidState(BlockPos p){return getBlockState(p).getFluidState();}
        public BlockEntity getBlockEntity(BlockPos p){return ENTITIES.get(p);}
        public float getShade(Direction d,boolean shade){return level.getShade(d,shade);}
        public net.minecraft.world.level.lighting.LevelLightEngine getLightEngine(){return level.getLightEngine();}
        public int getBlockTint(BlockPos p,net.minecraft.world.level.ColorResolver resolver){return level.getBlockTint(p,resolver);}
        public int getHeight(){return level.getHeight();}
        public int getMinBuildHeight(){return level.getMinBuildHeight();}
    }
}
