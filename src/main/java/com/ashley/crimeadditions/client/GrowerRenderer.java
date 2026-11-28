package com.ashley.crimeadditions.client;

import com.ashley.crimeadditions.machine.GrowerBlock;
import com.ashley.crimeadditions.machine.GrowerBlockEntity;
import com.ashley.crimeadditions.machine.api.MachineFace;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.resources.ResourceLocation;

public final class GrowerRenderer implements BlockEntityRenderer<GrowerBlockEntity> {
    private static final ResourceLocation TEXTURE=ResourceLocation.withDefaultNamespace("textures/block/white_concrete.png");
    public GrowerRenderer(BlockEntityRendererProvider.Context context){}
    @Override public void render(GrowerBlockEntity machine,float partial,PoseStack pose,MultiBufferSource buffers,int light,int overlay){
        var facing=machine.getBlockState().getValue(GrowerBlock.FACING);
        for(var face:MachineFace.values()){
            if(face==MachineFace.FRONT)continue;
            pose.pushPose();pose.translate(.5,.5,.5);
            var direction=face.direction(facing);
            switch(direction){
                case NORTH->{} case SOUTH->pose.mulPose(Axis.YP.rotationDegrees(180));
                case EAST->pose.mulPose(Axis.YP.rotationDegrees(-90));case WEST->pose.mulPose(Axis.YP.rotationDegrees(90));
                case UP->pose.mulPose(Axis.XP.rotationDegrees(90));case DOWN->pose.mulPose(Axis.XP.rotationDegrees(-90));
            }
            boolean fan=face==MachineFace.LEFT||face==MachineFace.RIGHT;
            // Idle uses the baked original side art, so no opaque overlay can hide its fan.
            if(fan&&machine.getBlockState().getValue(GrowerBlock.ACTIVE))renderFan(pose,buffers.getBuffer(RenderType.entityCutoutNoCull(GrowerFan.TEXTURE)),GrowerFan.frame(machine,partial),light,overlay);
            var consumer=buffers.getBuffer(RenderType.entityCutoutNoCull(TEXTURE));
            // Slightly separated layers avoid flickering against the block and recessed panel.
            float[] depth={-.503f};
            GrowerPorts.draw(machine.sides.get(face),(x,y,w,h,color)->{
                // Keep the fan visible inside its colored port frame.
                if(fan&&color==0xFF172024)return;
                float left=x/16-.5f,right=(x+w)/16-.5f,top=.5f-y/16,bottom=.5f-(y+h)/16,z=depth[0];depth[0]-=.0001f;
                // Port colors remain readable when the unlit machine is in shade.
                quad(pose,consumer,left,top,right,bottom,z,color,color==0xFF172024?light:0xF000F0,overlay);
            });pose.popPose();
        }
    }
    private static void renderFan(PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer consumer,int frame,int light,int overlay){
        float v0=frame/(float)GrowerFan.FRAMES,v1=(frame+1)/(float)GrowerFan.FRAMES,z=-.502f;
        consumer.addVertex(pose.last(),-.25f,.25f,z).setColor(-1).setUv(0,v0).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),.25f,.25f,z).setColor(-1).setUv(1,v0).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),.25f,-.25f,z).setColor(-1).setUv(1,v1).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),-.25f,-.25f,z).setColor(-1).setUv(0,v1).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
    }
    private static void quad(PoseStack pose,com.mojang.blaze3d.vertex.VertexConsumer consumer,float left,float top,float right,float bottom,float z,int color,int light,int overlay){
        consumer.addVertex(pose.last(),left,top,z).setColor(color).setUv(0,0).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),right,top,z).setColor(color).setUv(1,0).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),right,bottom,z).setColor(color).setUv(1,1).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
        consumer.addVertex(pose.last(),left,bottom,z).setColor(color).setUv(0,1).setOverlay(overlay).setLight(light).setNormal(pose.last(),0,0,-1);
    }
}
