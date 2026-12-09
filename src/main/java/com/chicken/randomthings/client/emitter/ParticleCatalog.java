package com.chicken.randomthings.client.emitter;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;

public final class ParticleCatalog
{

    private ParticleCatalog()
    {
    }

    public static List<ResourceLocation> all()
    {
        return BuiltInRegistries.PARTICLE_TYPE.keySet().stream().sorted().toList();
    }

    public static Component name(ResourceLocation id)
    {
        String key = "particle." + id.getNamespace() + "." + id.getPath().replace('/', '.');
        if (I18n.exists(key))
        {
            return Component.translatable(key);
        }
        var words = id.getPath().replace('_', ' ').replace('/', ' ').split(" +");
        for (int i = 0; i < words.length; i++)
        {
            if (!words[i].isEmpty())
            {
                words[i] = Character.toUpperCase(words[i].charAt(0)) + words[i].substring(1);
            }
        }
        return Component.literal(String.join(" ", words));
    }

    public static boolean matches(ResourceLocation id, String query)
    {
        String needle = query.toLowerCase(Locale.ROOT);
        return id.toString().contains(needle) || name(id).getString().toLowerCase(Locale.ROOT).contains(needle);
    }

    public static String defaults(ResourceLocation id)
    {
        JsonObject json = new JsonObject();
        json.addProperty("type", id.toString());
        if (id.getNamespace().equals("minecraft"))
        {
            switch (id.getPath())
            {
                case "block", "block_marker", "falling_dust", "dust_pillar", "block_crumble" ->
                    json.addProperty("block_state", "minecraft:stone");
                case "dust" ->
                {
                    json.add("color", JsonParser.parseString("[1.0,0.2,0.1]"));
                    json.addProperty("scale", 1);
                }
                case "dust_color_transition" ->
                {
                    json.add("from_color", JsonParser.parseString("[1.0,0.2,0.1]"));
                    json.add("to_color", JsonParser.parseString("[0.2,0.4,1.0]"));
                    json.addProperty("scale", 1);
                }
                case "entity_effect" -> json.addProperty("color", -1);
                case "item" -> json.add("item", JsonParser.parseString("{\"id\":\"minecraft:snowball\",\"count\":1}"));
                case "sculk_charge" -> json.addProperty("roll", 0);
                case "shriek" -> json.addProperty("delay", 0);
                case "vibration" ->
                {
                    var player = Minecraft.getInstance().player;
                    var pos = player == null ? BlockPos.ZERO : player.blockPosition().above();
                    json.add("destination", JsonParser.parseString("{\"type\":\"minecraft:block\",\"pos\":["
                            + pos.getX() + "," + pos.getY() + "," + pos.getZ() + "]}"));
                    json.addProperty("arrival_in_ticks", 20);
                }
                default ->
                    {
                    }
            }
        }
        return json.toString();
    }

    public static ResourceLocation type(String json)
    {
        try
        {
            return ResourceLocation.parse(JsonParser.parseString(json).getAsJsonObject().get("type").getAsString());
        }
        catch (RuntimeException exception)
        {
            return ResourceLocation.withDefaultNamespace("flame");
        }
    }
}
