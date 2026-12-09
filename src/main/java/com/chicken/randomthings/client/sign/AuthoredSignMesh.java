package com.chicken.randomthings.client.sign;

import com.chicken.randomthings.ChickensRandomThings;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.FaceInfo;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import org.joml.Quaternionf;
import org.joml.Vector3f;

/**
 * Shared per-face JSON geometry, baked only when resources reload.
 */
final class AuthoredSignMesh
{

    record Vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz)
    {
    }

    private final ResourceLocation source;
    private List<List<Vertex>> parts;
    private JsonObject plate;
    private float extraDepth;

    AuthoredSignMesh(String model)
    {
        source = ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "models/item/" + model + ".json");
    }

    void reload(ResourceManager resources)
    {
        try (var reader = resources.getResourceOrThrow(source).openAsReader())
        {
            var model = JsonParser.parseReader(reader).getAsJsonObject();
            var baked = new ArrayList<List<Vertex>>();
            for (var entry : model.getAsJsonArray("elements"))
            {
                var element = entry.getAsJsonObject();
                if (element.has("name") && element.get("name").getAsString().equals("hologram_scan"))
                {
                    continue;
                }
                if (baked.isEmpty())
                {
                    plate = element.deepCopy();
                }
                baked.add(bake(element));
            }
            if (baked.isEmpty())
            {
                throw new IllegalArgumentException(source + " must contain its plate first");
            }
            parts = List.copyOf(baked);
            var from = vector(plate.getAsJsonArray("from"));
            var to = vector(plate.getAsJsonArray("to"));
            extraDepth = (to.z - from.z) * .75F - 1;
        }
        catch (IOException exception)
        {
            throw new UncheckedIOException("Could not load " + source, exception);
        }
    }

    private void ensureLoaded()
    {
        if (parts == null)
        {
            reload(Minecraft.getInstance().getResourceManager());
        }
    }

    float extraDepth()
    {
        ensureLoaded();
        return extraDepth;
    }

    JsonObject plate()
    {
        ensureLoaded();
        return plate.deepCopy();
    }

    ModelPart bakeRoot()
    {
        ensureLoaded();
        var sign = new ModelPart(List.of(new MeshCube(parts.getFirst())), Map.of());
        var support = new ModelPart(
                parts.subList(1, parts.size()).stream().map(MeshCube::new).map(cube -> (ModelPart.Cube) cube).toList(),
                Map.of());
        return new ModelPart(List.of(), Map.of("sign", sign, "stick", support));
    }

    static List<Vertex> bake(JsonObject element)
    {
        var from = vector(element.getAsJsonArray("from"));
        var to = vector(element.getAsJsonArray("to"));
        float[] bounds = new float[6];
        bounds[FaceInfo.Constants.MIN_X] = from.x;
        bounds[FaceInfo.Constants.MAX_X] = to.x;
        bounds[FaceInfo.Constants.MIN_Y] = from.y;
        bounds[FaceInfo.Constants.MAX_Y] = to.y;
        bounds[FaceInfo.Constants.MIN_Z] = from.z;
        bounds[FaceInfo.Constants.MAX_Z] = to.z;
        var origin = new Vector3f();
        var rotation = new Quaternionf();
        var stretch = new Vector3f(1);
        if (element.has("rotation"))
        {
            var data = element.getAsJsonObject("rotation");
            origin = vector(data.getAsJsonArray("origin"));
            float angle = data.has("angle") ? data.get("angle").getAsFloat() : 0;
            String axis = data.has("axis") ? data.get("axis").getAsString() : "y";
            rotation.rotationAxis((float) Math.toRadians(angle), axis.equals("x") ? 1 : 0, axis.equals("y") ? 1 : 0,
                    axis.equals("z") ? 1 : 0);
            if (data.has("rescale") && data.get("rescale").getAsBoolean())
            {
                float factor = 1 / (float) Math.cos(Math.toRadians(angle));
                stretch.set(axis.equals("x") ? 1 : factor, axis.equals("y") ? 1 : factor,
                        axis.equals("z") ? 1 : factor);
            }
        }
        var vertices = new ArrayList<Vertex>();
        for (var entry : element.getAsJsonObject("faces").entrySet())
        {
            var direction = Direction.byName(entry.getKey());
            if (direction == null)
            {
                continue;
            }
            var face = entry.getValue().getAsJsonObject();
            var uv = face.getAsJsonArray("uv");
            int turn = face.has("rotation") ? face.get("rotation").getAsInt() / 90 : 0;
            var normal = new Vector3f(direction.getStepX(), direction.getStepY(), direction.getStepZ()).rotate(rotation)
                    .div(stretch).normalize();
            for (int index = 0; index < 4; index++)
            {
                var corner = FaceInfo.fromFacing(direction).getVertexInfo(index);
                var position = new Vector3f(bounds[corner.xFace], bounds[corner.yFace], bounds[corner.zFace]);
                position.sub(origin).rotate(rotation).mul(stretch).add(origin);
                int shifted = (index + turn) % 4;
                float u = uv.get(shifted == 0 || shifted == 1 ? 0 : 2).getAsFloat() / 16;
                float v = uv.get(shifted == 0 || shifted == 3 ? 1 : 3).getAsFloat() / 16;
                // Inverse of the native sign renderer's 2/3 scale, Y/Z flip and block-centre
                // offset.
                vertices.add(new Vertex((position.x - 8) * 1.5F / 16, (8 - position.y) * 1.5F / 16,
                        (8 - position.z) * 1.5F / 16, u, v, normal.x, -normal.y, -normal.z));
            }
        }
        return List.copyOf(vertices);
    }

    private static Vector3f vector(JsonArray values)
    {
        return new Vector3f(values.get(0).getAsFloat(), values.get(1).getAsFloat(), values.get(2).getAsFloat());
    }

    private static JsonArray array(float[] values)
    {
        var array = new JsonArray();
        for (float value : values)
        {
            array.add(value);
        }
        return array;
    }

    static void emit(List<Vertex> vertices, PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay,
            int color)
    {
        var position = new Vector3f();
        var normal = new Vector3f();
        for (var vertex : vertices)
        {
            pose.pose().transformPosition(vertex.x, vertex.y, vertex.z, position);
            pose.transformNormal(vertex.nx, vertex.ny, vertex.nz, normal);
            consumer.addVertex(position.x, position.y, position.z, color, vertex.u, vertex.v, overlay, light, normal.x,
                    normal.y, normal.z);
        }
    }

    private static final class MeshCube extends ModelPart.Cube
    {

        private final List<Vertex> vertices;

        MeshCube(List<Vertex> vertices)
        {
            super(0, 0, 0, 0, 0, 0, 0, 0, 0, 0, 0, false, 16, 16, Set.of());
            this.vertices = vertices;
        }

        @Override
        public void compile(PoseStack.Pose pose, VertexConsumer consumer, int light, int overlay, int color)
        {
            emit(vertices, pose, consumer, light, overlay, color);
        }
    }
}
