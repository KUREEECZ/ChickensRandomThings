package com.chicken.randomthings.gate;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/**
 * Render-only cuboids; the selectable/collision plane remains continuous for
 * gate interaction.
 */
public final class GateGeometry
{

    private GateGeometry()
    {
    }

    public static boolean wooden(ResourceLocation texture)
    {
        return texture.getPath().equals("block/wooden_gate");
    }

    public static ResourceLocation currentTexture(ResourceLocation texture)
    {
        return texture.getNamespace().equals("chickensrandomthings")
                && texture.getPath().equals("block/framed_iron_gate") ? texture.withPath("block/iron_gate") : texture;
    }

    public static List<GatePanel> renderPanels(List<GatePanel> logical)
    {
        var result = new ArrayList<GatePanel>();
        for (var panel : logical)
        {
            var texture = currentTexture(panel.texture());
            if (!texture.getNamespace().equals("chickensrandomthings") || !texture.getPath().equals("block/iron_gate"))
            {
                result.add(panel);
                continue;
            }
            // Same cuboids as build-gate-textures.py: three two-pixel bars and stepped
            // bottom tips.
            boolean bottom = panel.v0() >= 8;
            for (int column : new int[] { 2, 7, 12 })
            {
                clip(result, panel, texture, column, column + 2, bottom ? 8 : 0, bottom ? 21 : 16);
                if (bottom)
                {
                    clip(result, panel, texture, column + 1, column + 2, 21, 22);
                }
            }
        }
        return List.copyOf(result);
    }

    private static void clip(List<GatePanel> result, GatePanel source, ResourceLocation texture, float u0, float u1,
            float v0, float v1)
    {
        u0 = Math.max(u0, Math.min(source.u0(), source.u1()));
        u1 = Math.min(u1, Math.max(source.u0(), source.u1()));
        v0 = Math.max(v0, source.v0());
        v1 = Math.min(v1, source.v1());
        if (u1 - u0 < 1E-7 || v1 - v0 < 1E-7)
        {
            return;
        }
        var b = source.box();
        double lo = source.alongX() ? b.minX : b.minZ;
        double hi = source.alongX() ? b.maxX : b.maxZ;
        double a = map(u0, source.u0(), source.u1(), lo, hi);
        double z = map(u1, source.u0(), source.u1(), lo, hi);
        double bottom = map(v1, source.v0(), source.v1(), b.maxY, b.minY);
        double top = map(v0, source.v0(), source.v1(), b.maxY, b.minY);
        var box = source.alongX() ? new AABB(Math.min(a, z), bottom, b.minZ, Math.max(a, z), top, b.maxZ)
                : new AABB(b.minX, bottom, Math.min(a, z), b.maxX, top, Math.max(a, z));
        result.add(new GatePanel(box, source.alongX(), a < z ? u0 : u1, a < z ? u1 : u0, texture, v0, v1));
    }

    private static double map(double n, double a, double b, double from, double to)
    {
        return from + (to - from) * (n - a) / (b - a);
    }
}
