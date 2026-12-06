package br.com.fnafitems.client;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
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
import java.util.HashMap;
import java.util.Map;
import java.util.WeakHashMap;

/** Renders the original Blockbench polygon meshes and their state animations. */
public final class FnafMeshBlockRenderer implements BlockEntityRenderer<FnafMeshBlockEntity> {
    private static final Map<String, MeshData> CACHE = new HashMap<>();
    private static final Map<FnafMeshBlockEntity, AnimationTrack> ANIMATIONS = new WeakHashMap<>();

    public FnafMeshBlockRenderer(net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider.Context context) {}

    @Override
    public boolean shouldRenderOffScreen(FnafMeshBlockEntity entity) { return true; }

    @Override
    public void render(FnafMeshBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = entity.getBlockState();
        String model = state.is(FnafItemsMod.ALAVANCA) ? "alavanca" : "porta";
        MeshData data = load(model, 0);
        if (data == null) return;

        poseStack.pushPose();
        if (model.equals("porta")) {
            // Fit the complete door frame to 2 blocks wide by 3 blocks tall.
            // The source mesh bounds are X[-43,8], Y[-36,52], Z[-10,10].
            float sx = 2.0F / 51.0F;
            float sy = 3.0F / 88.0F;
            float sz = sx;
            poseStack.translate(0.5F - (-17.5F * sx), 36.0F * sy, 0.5F);
            poseStack.scale(sx, sy, -sz);
        } else {
            // The lever model is authored around its own center and keeps native Blockbench scale.
            poseStack.translate(0.5D, 0.0D, 0.5D);
            poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, -1.0F / 16.0F);
        }
        Matrix4f matrix = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();
        double now = Minecraft.getInstance().level == null ? 0.0D
                : Minecraft.getInstance().level.getGameTime() + partialTick;

        for (MeshPart part : data.parts) {
            float animatedY = animationOffset(entity, model, part.bone, state, now);
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(data.texture));
            for (Face face : part.faces) {
                if (face.indices.length < 3) continue;
                for (int i = 1; i < face.indices.length - 1; i++) {
                    emitTriangle(consumer, matrix, normalMatrix, part, face, animatedY,
                            face.indices[0], face.indices[i], face.indices[i + 1],
                            packedLight, packedOverlay);
                }
            }
        }
        poseStack.popPose();
    }

    private static void emitTriangle(VertexConsumer out, Matrix4f matrix, Matrix3f normalMatrix,
                                     MeshPart part, Face face, float animatedY, int ia, int ib, int ic,
                                     int light, int overlay) {
        float[] a = part.vertices[ia], b = part.vertices[ib], c = part.vertices[ic];
        float abx = b[0] - a[0], aby = b[1] - a[1], abz = b[2] - a[2];
        float acx = c[0] - a[0], acy = c[1] - a[1], acz = c[2] - a[2];
        float nx = aby * acz - abz * acy;
        float ny = abz * acx - abx * acz;
        float nz = abx * acy - aby * acx;
        float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0E-6F) { nx /= length; ny /= length; nz /= length; }
        vertex(out, matrix, normalMatrix, a, face.uvs[ia], animatedY, nx, ny, nz, light, overlay);
        vertex(out, matrix, normalMatrix, b, face.uvs[ib], animatedY, nx, ny, nz, light, overlay);
        vertex(out, matrix, normalMatrix, c, face.uvs[ic], animatedY, nx, ny, nz, light, overlay);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normalMatrix,
                               float[] pos, float[] uv, float animatedY, float nx, float ny, float nz,
                               int light, int overlay) {
        out.vertex(matrix, pos[0], pos[1] + animatedY, pos[2])
                .color(255, 255, 255, 255)
                .uv(uv[0], uv[1])
                .overlayCoords(overlay)
                .uv2(light)
                .normal(normalMatrix, nx, ny, nz)
                .endVertex();
    }

    private static float animationOffset(FnafMeshBlockEntity entity, String model, String bone,
                                         BlockState state, double now) {
        if (bone == null) return 0.0F;
        boolean targetState;
        String animation;
        if (model.equals("alavanca") && bone.equals("Alavanca")) {
            targetState = state.getValue(FnafItemsMod.POWERED);
            animation = targetState ? "on" : "off";
        } else if (model.equals("porta") && bone.equals("Porta")) {
            targetState = state.getValue(FnafItemsMod.OPEN);
            animation = targetState ? "open" : "Closed";
        } else return 0.0F;

        AnimationTrack track = ANIMATIONS.get(entity);
        if (track == null) {
            track = new AnimationTrack(targetState, animation, now);
            ANIMATIONS.put(entity, track);
        } else if (track.state != targetState) {
            track.state = targetState;
            track.animation = animation;
            track.startedAt = now;
        }
        return sampleAnimation(track.animation, (float)(now - track.startedAt));
    }

    private static float sampleAnimation(String name, float seconds) {
        float[][] keys;
        if (name.equals("on")) keys = new float[][]{{0.0F,-7.4F},{0.25F,-0.1F},{0.4167F,-0.4F},{0.625F,0.0F}};
        else if (name.equals("off")) keys = new float[][]{{0.0F,0.0F},{0.25F,-6.8F},{0.4167F,-7.1F},{0.625F,-7.4F}};
        else if (name.equals("open")) keys = new float[][]{{0.0F,0.0F},{0.6667F,45.0F},{0.7917F,41.0F},{0.9167F,44.0F},{1.0F,44.0F}};
        else keys = new float[][]{{0.0F,44.0F},{0.2083F,41.0F},{0.3333F,44.0F},{0.625F,0.0F}};
        if (seconds <= keys[0][0]) return keys[0][1];
        for (int i = 1; i < keys.length; i++) {
            if (seconds <= keys[i][0]) {
                float span = keys[i][0] - keys[i - 1][0];
                float t = span <= 0.0F ? 1.0F : (seconds - keys[i - 1][0]) / span;
                return keys[i - 1][1] + (keys[i][1] - keys[i - 1][1]) * t;
            }
        }
        return keys[keys.length - 1][1];
    }

    public static void renderLantern(net.minecraft.world.item.ItemStack stack,
                                     net.minecraft.world.item.ItemDisplayContext mode,
                                     PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        boolean on = stack.hasTag() && stack.getTag().getBoolean("fnaf_on");
        MeshData data = load("lanterna", on ? 1 : 0);
        if (data == null) return;
        poseStack.pushPose();
        poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, 1.0F / 16.0F);
        Matrix4f matrix = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();
        VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(data.texture));
        for (MeshPart part : data.parts) {
            for (Face face : part.faces) {
                if (face.indices.length < 3) continue;
                for (int i = 1; i < face.indices.length - 1; i++) {
                    emitTriangle(consumer, matrix, normalMatrix, part, face, 0.0F,
                            face.indices[0], face.indices[i], face.indices[i + 1], light, overlay);
                }
            }
        }
        poseStack.popPose();
    }

    private static MeshData load(String name) { return load(name, 0); }

    private static MeshData load(String name, int textureIndex) {
        String cacheKey = name + "#" + textureIndex;
        if (CACHE.containsKey(cacheKey)) return CACHE.get(cacheKey);
        ResourceLocation id = new ResourceLocation(FnafItemsMod.MOD_ID, "meshes/" + name + ".json");
        try {
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(id).orElse(null);
            if (resource == null) return null;
            JsonObject root;
            try (InputStreamReader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(reader).getAsJsonObject();
            }
            JsonObject firstTexture = root.getAsJsonArray("texture").get(textureIndex).getAsJsonObject();
            ResourceLocation texture = new ResourceLocation(FnafItemsMod.MOD_ID, "textures/mesh/" + firstTexture.get("file").getAsString());
            int textureWidth = firstTexture.get("width").getAsInt();
            int textureHeight = firstTexture.get("height").getAsInt();
            java.util.ArrayList<MeshPart> parts = new java.util.ArrayList<>();
            for (var meshElement : root.getAsJsonArray("meshes")) {
                JsonObject mesh = meshElement.getAsJsonObject();
                JsonObject verticesJson = mesh.getAsJsonObject("vertices");
                java.util.ArrayList<String> ids = new java.util.ArrayList<>(verticesJson.keySet());
                Map<String, Integer> indexById = new HashMap<>();
                float[][] vertices = new float[ids.size()][3];
                for (int i = 0; i < ids.size(); i++) {
                    String vertexId = ids.get(i);
                    indexById.put(vertexId, i);
                    JsonArray p = verticesJson.getAsJsonArray(vertexId);
                    vertices[i][0] = p.get(0).getAsFloat();
                    vertices[i][1] = p.get(1).getAsFloat();
                    vertices[i][2] = p.get(2).getAsFloat();
                }
                java.util.ArrayList<Face> faces = new java.util.ArrayList<>();
                for (var faceElement : mesh.getAsJsonArray("faces")) {
                    JsonObject faceJson = faceElement.getAsJsonObject();
                    JsonArray faceVertices = faceJson.getAsJsonArray("vertices");
                    JsonObject faceUv = faceJson.getAsJsonObject("uv");
                    int[] indices = new int[faceVertices.size()];
                    float[][] uvs = new float[ids.size()][2];
                    for (int i = 0; i < faceVertices.size(); i++) {
                        String vertexId = faceVertices.get(i).getAsString();
                        Integer index = indexById.get(vertexId);
                        if (index == null) continue;
                        indices[i] = index;
                        JsonArray uv = faceUv.getAsJsonArray(vertexId);
                        uvs[index][0] = uv.get(0).getAsFloat() / textureWidth;
                        uvs[index][1] = uv.get(1).getAsFloat() / textureHeight;
                    }
                    faces.add(new Face(indices, uvs));
                }
                String bone = mesh.has("bone") && !mesh.get("bone").isJsonNull()
                        ? mesh.get("bone").getAsString() : "";
                parts.add(new MeshPart(vertices, faces, bone));
            }
            MeshData data = new MeshData(texture, parts);
            CACHE.put(cacheKey, data);
            return data;
        } catch (Exception exception) {
            FnafItemsMod.LOGGER.error("Could not load custom mesh {}", name, exception);
            CACHE.put(cacheKey, null);
            return null;
        }
    }

    private static final class AnimationTrack {
        private boolean state;
        private String animation;
        private double startedAt;
        private AnimationTrack(boolean state, String animation, double startedAt) {
            this.state = state;
            this.animation = animation;
            this.startedAt = startedAt - (animation.equals("open") ? 1.0D : animation.equals("Closed") ? 0.625D : 0.625D);
        }
    }

    private record MeshData(ResourceLocation texture, java.util.List<MeshPart> parts) {}
    private record MeshPart(float[][] vertices, java.util.List<Face> faces, String bone) {}
    private record Face(int[] indices, float[][] uvs) {}
}
