package com.chicken.randomthings.toybox;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import java.util.Objects;
import java.util.WeakHashMap;
import java.util.concurrent.ThreadLocalRandom;
import java.util.function.Consumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class ToyboxNetwork
{

    public static Consumer<Open> clientOpen = payload ->
    {
    };
    public static Consumer<Progress> clientProgress = payload ->
    {
    };
    private static final WeakHashMap<ServerPlayer, Long> SESSIONS = new WeakHashMap<>();

    private static ResourceLocation id(String key)
    {
        return ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, key);
    }

    public record Open(long token, int placed) implements CustomPacketPayload
    {

        public static final Type<Open> TYPE = new Type<>(id("toybox_open"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = new StreamCodec<>()
        {

            public Open decode(RegistryFriendlyByteBuf b)
            {
                return new Open(b.readLong(), b.readVarInt());
            }

            public void encode(RegistryFriendlyByteBuf b, Open p)
            {
                b.writeLong(p.token);
                b.writeVarInt(p.placed);
            }
        };

        @Override
        public Type<Open> type()
        {
            return TYPE;
        }
    }

    public record Progress(long token, int placed) implements CustomPacketPayload
    {

        public static final Type<Progress> TYPE = new Type<>(id("toybox_progress"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Progress> CODEC = new StreamCodec<>()
        {

            public Progress decode(RegistryFriendlyByteBuf b)
            {
                return new Progress(b.readLong(), b.readVarInt());
            }

            public void encode(RegistryFriendlyByteBuf b, Progress p)
            {
                b.writeLong(p.token);
                b.writeVarInt(p.placed);
            }
        };

        @Override
        public Type<Progress> type()
        {
            return TYPE;
        }
    }

    public record Place(long token, String section) implements CustomPacketPayload
    {

        public static final Type<Place> TYPE = new Type<>(id("toybox_place"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Place> CODEC = new StreamCodec<>()
        {

            public Place decode(RegistryFriendlyByteBuf b)
            {
                return new Place(b.readLong(), b.readUtf(64));
            }

            public void encode(RegistryFriendlyByteBuf b, Place p)
            {
                b.writeLong(p.token);
                b.writeUtf(p.section, 64);
            }
        };

        @Override
        public Type<Place> type()
        {
            return TYPE;
        }
    }

    public record Arrange(long token) implements CustomPacketPayload
    {

        public static final Type<Arrange> TYPE = new Type<>(id("toybox_arrange"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Arrange> CODEC = new StreamCodec<>()
        {

            public Arrange decode(RegistryFriendlyByteBuf b)
            {
                return new Arrange(b.readLong());
            }

            public void encode(RegistryFriendlyByteBuf b, Arrange p)
            {
                b.writeLong(p.token);
            }
        };

        @Override
        public Type<Arrange> type()
        {
            return TYPE;
        }
    }

    public static boolean holding(ServerPlayer player)
    {
        return Feature.TOYBOX.isEnabled() && (player.getMainHandItem().getItem() instanceof ToyboxItem
                || player.getOffhandItem().getItem() instanceof ToyboxItem);
    }

    public static long begin(ServerPlayer player)
    {
        long token = ThreadLocalRandom.current().nextLong();
        SESSIONS.put(player, token);
        return token;
    }

    public static void shuffle(ServerPlayer player)
    {
        ToyboxProgress.get(player.server).reset(player.getUUID());
        SESSIONS.remove(player);
        if (holding(player))
        {
            open(player);
        }
    }

    public static void open(ServerPlayer player)
    {
        if (!holding(player))
        {
            return;
        }
        PacketDistributor.sendToPlayer(player,
                new Open(begin(player), ToyboxProgress.get(player.server).mask(player.getUUID())));
    }

    public static boolean place(ServerPlayer player, long token, String id)
    {
        if (!holding(player) || !Objects.equals(SESSIONS.get(player), token) || ToyboxSection.byId(id) == null)
        {
            return false;
        }
        ToyboxProgress.get(player.server).place(player.getUUID(), id);
        return true;
    }

    public static boolean arrange(ServerPlayer player, long token)
    {
        if (!holding(player) || !Objects.equals(SESSIONS.get(player), token))
        {
            return false;
        }
        ToyboxProgress.get(player.server).arrange(player.getUUID());
        return true;
    }

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var r = event.registrar("1");
        r.playToClient(Open.TYPE, Open.CODEC, (p, c) -> c.enqueueWork(() -> clientOpen.accept(p)));
        r.playToClient(Progress.TYPE, Progress.CODEC, (p, c) -> c.enqueueWork(() -> clientProgress.accept(p)));
        r.playToServer(Place.TYPE, Place.CODEC, (p, c) -> c.enqueueWork(() ->
        {
            if (c.player() instanceof ServerPlayer player && place(player, p.token, p.section))
            {
                c.reply(new Progress(p.token, ToyboxProgress.get(player.server).mask(player.getUUID())));
            }
        }));
        r.playToServer(Arrange.TYPE, Arrange.CODEC, (p, c) -> c.enqueueWork(() ->
        {
            if (c.player() instanceof ServerPlayer player && arrange(player, p.token))
            {
                c.reply(new Progress(p.token, ToyboxProgress.get(player.server).mask(player.getUUID())));
            }
        }));
    }
}
