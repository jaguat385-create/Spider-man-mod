package br.com.fnafitems.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.level.block.state.BlockState;
import br.com.fnafitems.FnafItemsMod;
import br.com.fnafitems.FnafMeshBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Renders original Blockbench cuboids directly, preserving each cube's bounds, pivot and UV faces. */
public final class FnafMeshBlockRenderer implements BlockEntityRenderer<FnafMeshBlockEntity> {
    private static final Map<String, CubeModel> CACHE = new HashMap<>();
    private static final Map<FnafMeshBlockEntity, AnimationTrack> ANIMATIONS = new WeakHashMap<>();

    public FnafMeshBlockRenderer(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {}
    @Override public boolean shouldRenderOffScreen(FnafMeshBlockEntity entity) { return true; }

    @Override
    public void render(FnafMeshBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = entity.getBlockState();
        String model = state.is(FnafItemsMod.ALAVANCA) ? "alavanca" : "porta";
        CubeModel data = load(model, 0);
        if (data == null) return;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.mulPose(Axis.YP.rotationDegrees(state.getValue(FnafItemsMod.FACING).toYRot()));
        poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, -1.0F / 16.0F);
        double now = Minecraft.getInstance().level == null ? 0.0D
                : Minecraft.getInstance().level.getGameTime() + partialTick;
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(data.texture));
        for (Cube cube : data.cubes) {
            float animatedY = animationOffset(entity, model, cube.bone, state, now);
            renderCube(consumer, poseStack.last().pose(), poseStack.last().normal(),
                    cube, animatedY, packedLight, packedOverlay);
        }
        poseStack.popPose();
    }

    public static void renderLantern(net.minecraft.world.item.ItemStack stack,
                                     net.minecraft.world.item.ItemDisplayContext mode,
                                     PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        boolean on = stack.hasTag() && stack.getTag().getBoolean("fnaf_on");
        CubeModel data = load("lanterna", on ? 1 : 0);
        if (data == null) return;
        poseStack.pushPose();
        poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(data.texture));
        for (Cube cube : data.cubes)
            renderCube(consumer, poseStack.last().pose(), poseStack.last().normal(), cube, 0, light, overlay);
        poseStack.popPose();
    }

    private static void renderCube(VertexConsumer out, Matrix4f matrix, Matrix3f normalMatrix,
                                   Cube cube, float animatedY, int light, int overlay) {
        float x0=Math.min(cube.from[0],cube.to[0]), x1=Math.max(cube.from[0],cube.to[0]);
        float y0=Math.min(cube.from[1],cube.to[1]), y1=Math.max(cube.from[1],cube.to[1]);
        float z0=Math.min(cube.from[2],cube.to[2]), z1=Math.max(cube.from[2],cube.to[2]);
        float[][][] positions = {
            {{x0,y1,z0},{x1,y1,z0},{x1,y0,z0},{x0,y0,z0}}, // north
            {{x1,y1,z1},{x0,y1,z1},{x0,y0,z1},{x1,y0,z1}}, // south
            {{x1,y1,z0},{x1,y1,z1},{x1,y0,z1},{x1,y0,z0}}, // east
            {{x0,y1,z1},{x0,y1,z0},{x0,y0,z0},{x0,y0,z1}}, // west
            {{x0,y1,z1},{x1,y1,z1},{x1,y1,z0},{x0,y1,z0}}, // up
            {{x0,y0,z0},{x1,y0,z0},{x1,y0,z1},{x0,y0,z1}}  // down
        };
        String[] sides={"north","south","east","west","up","down"};
        for (int f=0; f<sides.length; f++) {
            FaceUV face=cube.faces.get(sides[f]);
            if (face==null) continue;
            float[][] p=new float[4][3];
            for(int i=0;i<4;i++) p[i]=rotate(positions[f][i],cube.pivot,cube.rotation);
            float[][] uv=face.uvs();
            float[] a=p[0], b=p[1], c=p[2];
            float abx=b[0]-a[0], aby=b[1]-a[1], abz=b[2]-a[2];
            float acx=c[0]-a[0], acy=c[1]-a[1], acz=c[2]-a[2];
            float nx=aby*acz-abz*acy, ny=abz*acx-abx*acz, nz=abx*acy-aby*acx;
            float len=(float)Math.sqrt(nx*nx+ny*ny+nz*nz);
            if(len>1.0E-6F){nx/=len;ny/=len;nz/=len;}
            for(int i=0;i<4;i++) {
                float[] pos=p[i];
                out.vertex(matrix,pos[0],pos[1]+animatedY,pos[2])
                    .color(255,255,255,255).uv(uv[i][0],uv[i][1])
                    .overlayCoords(overlay).uv2(light).normal(normalMatrix,nx,ny,nz).endVertex();
            }
        }
    }

    private static float[] rotate(float[] point,float[] pivot,float[] rotation) {
        double x=point[0]-pivot[0], y=point[1]-pivot[1], z=point[2]-pivot[2];
        double rx=Math.toRadians(rotation[0]), ry=Math.toRadians(rotation[1]), rz=Math.toRadians(rotation[2]);
        double c=Math.cos(rx),s=Math.sin(rx); double ny=y*c-z*s,nz=y*s+z*c; y=ny;z=nz;
        c=Math.cos(ry);s=Math.sin(ry); double nx=x*c+z*s; nz=-x*s+z*c; x=nx;z=nz;
        c=Math.cos(rz);s=Math.sin(rz); nx=x*c-y*s; ny=x*s+y*c; x=nx;y=ny;
        return new float[]{(float)(x+pivot[0]),(float)(y+pivot[1]),(float)(z+pivot[2])};
    }

    private static float animationOffset(FnafMeshBlockEntity entity,String model,String bone,BlockState state,double now) {
        if(bone==null)return 0;
        boolean targetState; String animation;
        if(model.equals("alavanca")&&bone.equals("Alavanca")) {
            targetState=state.getValue(FnafItemsMod.POWERED);
            animation=targetState?"off":"on";
        } else if(model.equals("porta")&&bone.equals("Porta")) {
            targetState=state.getValue(FnafItemsMod.OPEN);
            animation=targetState?"open":"Closed";
        } else return 0;
        AnimationTrack track=ANIMATIONS.get(entity);
        if(track==null){track=new AnimationTrack(targetState,animation,now);ANIMATIONS.put(entity,track);}
        else if(track.state!=targetState){track.state=targetState;track.animation=animation;track.startedAt=now;}
        return sampleAnimation(track.animation,(float)(now-track.startedAt));
    }

    private static float sampleAnimation(String name,float seconds) {
        float[][] keys;
        if(name.equals("on"))keys=new float[][]{{0,-7.4F},{0.25F,-0.1F},{0.4167F,-0.4F},{0.625F,0}};
        else if(name.equals("off"))keys=new float[][]{{0,0},{0.25F,-6.8F},{0.4167F,-7.1F},{0.625F,-7.4F}};
        else if(name.equals("open"))keys=new float[][]{{0,0},{0.6667F,45},{0.7917F,41},{0.9167F,44},{1,44}};
        else keys=new float[][]{{0,44},{0.2083F,41},{0.3333F,44},{0.625F,0}};
        if(seconds<=keys[0][0])return keys[0][1];
        for(int i=1;i<keys.length;i++)if(seconds<=keys[i][0]){
            float span=keys[i][0]-keys[i-1][0],t=span<=0?1:(seconds-keys[i-1][0])/span;
            return keys[i-1][1]+(keys[i][1]-keys[i-1][1])*t;
        }
        return keys[keys.length-1][1];
    }

    private static CubeModel load(String name,int textureIndex) {
        String key=name+"#"+textureIndex;
        if(CACHE.containsKey(key))return CACHE.get(key);
        ResourceLocation id=new ResourceLocation(FnafItemsMod.MOD_ID,"meshes/"+name+".json");
        try {
            Resource resource=Minecraft.getInstance().getResourceManager().getResource(id).orElse(null);
            if(resource==null)return null;
            JsonObject root;
            try(InputStreamReader reader=new InputStreamReader(resource.open(),StandardCharsets.UTF_8)){
                root=JsonParser.parseReader(reader).getAsJsonObject();
            }
            JsonObject tex=root.getAsJsonArray("texture").get(textureIndex).getAsJsonObject();
            ResourceLocation texture=new ResourceLocation(FnafItemsMod.MOD_ID,"textures/mesh/"+tex.get("file").getAsString());
            float tw=tex.get("width").getAsFloat(),th=tex.get("height").getAsFloat();
            ArrayList<Cube> cubes=new ArrayList<>();
            for(var element:root.getAsJsonArray("cubes")) {
                JsonObject obj=element.getAsJsonObject();
                float[] from=vector(obj.getAsJsonArray("from")),to=vector(obj.getAsJsonArray("to"));
                float[] pivot=vector(obj.getAsJsonArray("pivot")),rotation=vector(obj.getAsJsonArray("rotation"));
                String bone=obj.has("bone")&&!obj.get("bone").isJsonNull()?obj.get("bone").getAsString():null;
                Map<String,FaceUV> faces=new HashMap<>();
                JsonObject fs=obj.getAsJsonObject("faces");
                for(String side:fs.keySet()){
                    JsonObject f=fs.getAsJsonObject(side);
                    JsonArray uv=f.getAsJsonArray("uv"),size=f.getAsJsonArray("size");
                    faces.put(side,new FaceUV(uv.get(0).getAsFloat()/tw,uv.get(1).getAsFloat()/th,
                        (uv.get(0).getAsFloat()+size.get(0).getAsFloat())/tw,
                        (uv.get(1).getAsFloat()+size.get(1).getAsFloat())/th,
                        f.has("rotation")?f.get("rotation").getAsInt():0));
                }
                cubes.add(new Cube(from,to,pivot,rotation,bone,faces));
            }
            CubeModel model=new CubeModel(texture,cubes);CACHE.put(key,model);return model;
        } catch(Exception e) {
            FnafItemsMod.LOGGER.error("Could not load cuboid model {}",name,e);CACHE.put(key,null);return null;
        }
    }

    private static float[] vector(JsonArray a){return new float[]{a.get(0).getAsFloat(),a.get(1).getAsFloat(),a.get(2).getAsFloat()};}
    private static final class AnimationTrack {
        private boolean state; private String animation; private double startedAt;
        private AnimationTrack(boolean state,String animation,double startedAt){
            this.state=state;this.animation=animation;
            this.startedAt=startedAt-(animation.equals("open")?1.0D:0.625D);
        }
    }
    private record CubeModel(ResourceLocation texture,ArrayList<Cube> cubes){}
    private record Cube(float[] from,float[] to,float[] pivot,float[] rotation,String bone,Map<String,FaceUV> faces){}
    private record FaceUV(float u0,float v0,float u1,float v1,int rotation){
        float[][] uvs(){
            float[][] values={{u0,v0},{u1,v0},{u1,v1},{u0,v1}};
            int turns=((rotation%360)+360)%360/90;
            for(int t=0;t<turns;t++){float[] first=values[0];values[0]=values[1];values[1]=values[2];values[2]=values[3];values[3]=first;}
            return values;
        }
    }
}