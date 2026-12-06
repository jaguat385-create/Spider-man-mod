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
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.level.block.state.BlockState;
import br.com.fnafitems.FnafItemsMod;
import br.com.fnafitems.FnafMeshBlockEntity;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.HashMap;
import java.util.Map;

/**
 * Draws the original Blockbench polygon meshes directly. Unlike vanilla block
 * models, this renderer keeps arbitrary mesh vertices and per-vertex UVs.
 */
public final class FnafMeshBlockRenderer implements BlockEntityRenderer<FnafMeshBlockEntity> {
    private static final Map<String, MeshData> CACHE = new HashMap<>();

    @Override
    public void render(FnafMeshBlockEntity entity, float partialTick, PoseStack poseStack,
                       MultiBufferSource buffers, int packedLight, int packedOverlay) {
        BlockState state = entity.getBlockState();
        String model = state.is(FnafItemsMod.ALAVANCA) ? "alavanca" : "porta";
        MeshData data = load(model);
        if (data == null) return;

        poseStack.pushPose();
        poseStack.translate(0.5D, 0.0D, 0.5D);
        poseStack.scale(1.0F / 16.0F, 1.0F / 16.0F, -1.0F / 16.0F);
        Matrix4f matrix = poseStack.last().pose();
        Matrix3f normalMatrix = poseStack.last().normal();

        for (MeshPart part : data.parts) {
            VertexConsumer consumer = buffers.getBuffer(RenderType.entityCutoutNoCull(data.texture));
            for (Face face : part.faces) {
                if (face.indices.length < 3) continue;
                for (int i = 1; i < face.indices.length - 1; i++) {
                    emitTriangle(consumer, matrix, normalMatrix, part, face,
                            face.indices[0], face.indices[i], face.indices[i + 1],
                            packedLight, packedOverlay);
                }
            }
        }
        poseStack.popPose();
    }

    private static void emitTriangle(VertexConsumer out, Matrix4f matrix, Matrix3f normalMatrix,
                                     MeshPart part, Face face, int ia, int ib, int ic,
                                     int light, int overlay) {
        float[] a = part.vertices[ia], b = part.vertices[ib], c = part.vertices[ic];
        float abx = b[0] - a[0], aby = b[1] - a[1], abz = b[2] - a[2];
        float acx = c[0] - a[0], acy = c[1] - a[1], acz = c[2] - a[2];
        float nx = aby * acz - abz * acy;
        float ny = abz * acx - abx * acz;
        float nz = abx * acy - aby * acx;
        float length = (float)Math.sqrt(nx * nx + ny * ny + nz * nz);
        if (length > 1.0E-6F) { nx /= length; ny /= length; nz /= length; }
        vertex(out, matrix, normalMatrix, a, face.uvs[ia], nx, ny, nz, light, overlay);
        vertex(out, matrix, normalMatrix, b, face.uvs[ib], nx, ny, nz, light, overlay);
        vertex(out, matrix, normalMatrix, c, face.uvs[ic], nx, ny, nz, light, overlay);
    }

    private static void vertex(VertexConsumer out, Matrix4f matrix, Matrix3f normalMatrix,
                               float[] pos, float[] uv, float nx, float ny, float nz,
                               int light, int overlay) {
        out.vertex(matrix, pos[0], pos[1], pos[2])
                .color(255, 255, 255, 255)
                .uv(uv[0], uv[1])
                .overlayCoords(overlay)
                .uv2(light)
                .normal(normalMatrix, nx, ny, nz)
                .endVertex();
    }

    private static MeshData load(String name) {
        if (CACHE.containsKey(name)) return CACHE.get(name);
        ResourceLocation id = new ResourceLocation(FnafItemsMod.MOD_ID, "meshes/" + name + ".json");
        try {
            Resource resource = Minecraft.getInstance().getResourceManager().getResource(id).orElse(null);
            if (resource == null) return null;
            JsonObject root;
            try (InputStreamReader reader = new InputStreamReader(resource.open(), StandardCharsets.UTF_8)) {
                root = JsonParser.parseReader(reader).getAsJsonObject();
            }
            JsonObject firstTexture = root.getAsJsonArray("texture").get(0).getAsJsonObject();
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
                parts.add(new MeshPart(vertices, faces));
            }
            MeshData data = new MeshData(texture, parts);
            CACHE.put(name, data);
            return data;
        } catch (Exception exception) {
            FnafItemsMod.LOGGER.error("Could not load custom mesh {}", name, exception);
            CACHE.put(name, null);
            return null;
        }
    }

    private record MeshData(ResourceLocation texture, java.util.List<MeshPart> parts) {}
    private record MeshPart(float[][] vertices, java.util.List<Face> faces) {}
    private record Face(int[] indices, float[][] uvs) {}
}
