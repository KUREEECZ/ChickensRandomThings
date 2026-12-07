package com.chicken.randomthings.client;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.gate.GatePartBlockEntity;
import com.chicken.randomthings.gate.GatePanelMesh;
import com.chicken.randomthings.gate.GateGeometry;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;

/** Outward-facing cutout surfaces with hidden interfaces and floor contacts removed. */
public final class GatePartRenderer implements BlockEntityRenderer<GatePartBlockEntity> {
    public static void register(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ChickensRandomThings.GATE_PART_ENTITY.get(),context -> new GatePartRenderer());
    }
    @Override public void render(GatePartBlockEntity part,float partialTick,PoseStack poses,MultiBufferSource buffers,int light,int overlay) {
        if (part.panels.isEmpty()) return;
        var atlas=Minecraft.getInstance().getTextureAtlas(TextureAtlas.LOCATION_BLOCKS);
        var out=buffers.getBuffer(RenderType.entityCutout(TextureAtlas.LOCATION_BLOCKS));
        for (var face:GatePanelMesh.faces(part)) {
            var sprite=atlas.apply(face.panel().texture()); var b=face.bounds();
            float x0=(float)b.minX,x1=(float)b.maxX,y0=(float)b.minY,y1=(float)b.maxY,z0=(float)b.minZ,z1=(float)b.maxZ;
            // Counter-clockwise from outside, including the opposite side and the top.
            switch (face.side()) {
                case NORTH -> quad(out,poses,sprite,face,light,overlay,x0,y1,z0,x1,y1,z0,x1,y0,z0,x0,y0,z0);
                case SOUTH -> quad(out,poses,sprite,face,light,overlay,x1,y1,z1,x0,y1,z1,x0,y0,z1,x1,y0,z1);
                case WEST -> quad(out,poses,sprite,face,light,overlay,x0,y1,z1,x0,y1,z0,x0,y0,z0,x0,y0,z1);
                case EAST -> quad(out,poses,sprite,face,light,overlay,x1,y1,z0,x1,y1,z1,x1,y0,z1,x1,y0,z0);
                case UP -> quad(out,poses,sprite,face,light,overlay,x0,y1,z1,x1,y1,z1,x1,y1,z0,x0,y1,z0);
                case DOWN -> quad(out,poses,sprite,face,light,overlay,x0,y0,z0,x1,y0,z0,x1,y0,z1,x0,y0,z1);
            }
        }
    }
    private static void quad(VertexConsumer out,PoseStack poses,TextureAtlasSprite sprite,GatePanelMesh.Face face,int light,int overlay,float... coords) {
        var panel=face.panel(); var b=panel.box(); var side=face.side();
        float shade=side.getAxis()==net.minecraft.core.Direction.Axis.Y?1:side.getAxis()==net.minecraft.core.Direction.Axis.X?.8F:.6F;
        for (int i=0;i<4;i++) {
            float x=coords[i*3],y=coords[i*3+1],z=coords[i*3+2],u,v;
            // Interpolate across the original box so clipping does not stretch its texture.
            switch (side.getAxis()) {
                case X -> { u=map(z,b.minZ,b.maxZ,panel.alongX()?7:panel.u0(),panel.alongX()?9:panel.u1()); v=map(y,b.minY,b.maxY,panel.v1(),panel.v0()); }
                case Z -> { u=map(x,b.minX,b.maxX,panel.alongX()?panel.u0():7,panel.alongX()?panel.u1():9); v=map(y,b.minY,b.maxY,panel.v1(),panel.v0()); }
                default -> { u=map(x,b.minX,b.maxX,panel.alongX()?panel.u0():7,panel.alongX()?panel.u1():9); v=map(z,b.minZ,b.maxZ,panel.v0()+7,panel.v0()+9); }
            }
            boolean front=side.getAxis()==(panel.alongX()?net.minecraft.core.Direction.Axis.Z:net.minecraft.core.Direction.Axis.X);
            if (!front) {
                boolean wood=GateGeometry.wooden(panel.texture());
                if (side.getAxis()==net.minecraft.core.Direction.Axis.Y) {
                    double along=panel.alongX()?x:z, min=panel.alongX()?b.minX:b.minZ, max=panel.alongX()?b.maxX:b.maxZ;
                    u=wood?map(along,min,max,panel.u0(),panel.u1()):map(along,min,max,2,4);
                    v=panel.alongX()?map(z,b.minZ,b.maxZ,0,2):map(x,b.minX,b.maxX,0,2);
                } else {
                    u=side.getAxis()==net.minecraft.core.Direction.Axis.X?map(z,b.minZ,b.maxZ,wood?0:2,wood?2:4):map(x,b.minX,b.maxX,wood?0:2,wood?2:4);
                    v=map(y,b.minY,b.maxY,wood?16:2,0);
                }
            }
            out.addVertex(poses.last(),x,y,z).setColor(shade,shade,shade,1).setUv(sprite.getU(u/16),sprite.getV(v/32))
                    .setOverlay(overlay).setLight(light).setNormal(poses.last(),side.getStepX(),side.getStepY(),side.getStepZ());
        }
    }
    private static float map(double value,double min,double max,float from,float to) { return (float)(from+(to-from)*(value-min)/(max-min)); }
}
