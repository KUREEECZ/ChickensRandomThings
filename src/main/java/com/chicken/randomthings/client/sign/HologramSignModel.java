package com.chicken.randomthings.client.sign;

import com.chicken.randomthings.ChickensRandomThings;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.Material;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;

/**
 * Authored hologram geometry with a separate atlas-animated plate sweep.
 */
public final class HologramSignModel
{

    private static final AuthoredSignMesh MESH = new AuthoredSignMesh("hologram_sign");
    private static final Material SCAN = new Material(ResourceLocation.withDefaultNamespace("textures/atlas/signs.png"),
            ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, "entity/signs/hologram_scan"));
    private static List<AuthoredSignMesh.Vertex> scan;

    private HologramSignModel()
    {
    }

    public static void reload(ResourceManager resources)
    {
        MESH.reload(resources);
        bakeScan();
    }

    public static float extraDepth()
    {
        return MESH.extraDepth();
    }

    public static Material scanMaterial()
    {
        return SCAN;
    }

    public static ModelPart bakeRoot()
    {
        return MESH.bakeRoot();
    }

    private static void bakeScan()
    {
        var overlay = MESH.plate();
        overlay.getAsJsonArray("from").set(2,
                new JsonPrimitive(overlay.getAsJsonArray("from").get(2).getAsFloat() - .01F));
        overlay.getAsJsonArray("to").set(2, new JsonPrimitive(overlay.getAsJsonArray("to").get(2).getAsFloat() + .01F));
        var faces = new JsonObject();
        for (String face : new String[] { "north", "south" })
        {
            var data = new JsonObject();
            var uv = new JsonArray();
            for (int coordinate : new int[] { 0, 0, 16, 16 })
            {
                uv.add(coordinate);
            }
            data.add("uv", uv);
            faces.add(face, data);
        }
        overlay.add("faces", faces);
        scan = AuthoredSignMesh.bake(overlay);
    }

    public static void renderScan(PoseStack poses, MultiBufferSource buffers)
    {
        if (scan == null)
        {
            bakeScan();
        }
        AuthoredSignMesh.emit(scan, poses.last(), SCAN.buffer(buffers, RenderType::entityTranslucent),
                LightTexture.FULL_BRIGHT, OverlayTexture.NO_OVERLAY, -1);
    }
}
