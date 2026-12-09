package com.chicken.randomthings.emitter;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.TagParser;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class EmitterNetwork
{

    public static Consumer<Open> clientOpener = payload ->
    {
    };
    public static Consumer<Result> clientResult = payload ->
    {
    };

    private EmitterNetwork()
    {
    }

    private static ResourceLocation id(String name)
    {
        return ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, name);
    }

    public record Open(BlockPos pos, String settings) implements CustomPacketPayload
    {

        public static final Type<Open> TYPE = new Type<>(id("open_emitter"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = new StreamCodec<>()
        {

            public Open decode(RegistryFriendlyByteBuf buffer)
            {
                return new Open(buffer.readBlockPos(), buffer.readUtf(16384));
            }

            public void encode(RegistryFriendlyByteBuf buffer, Open value)
            {
                buffer.writeBlockPos(value.pos);
                buffer.writeUtf(value.settings, 16384);
            }
        };

        @Override
        public Type<Open> type()
        {
            return TYPE;
        }
    }

    public record Apply(BlockPos pos, String settings) implements CustomPacketPayload
    {

        public static final Type<Apply> TYPE = new Type<>(id("apply_emitter"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Apply> CODEC = new StreamCodec<>()
        {

            public Apply decode(RegistryFriendlyByteBuf buffer)
            {
                return new Apply(buffer.readBlockPos(), buffer.readUtf(16384));
            }

            public void encode(RegistryFriendlyByteBuf buffer, Apply value)
            {
                buffer.writeBlockPos(value.pos);
                buffer.writeUtf(value.settings, 16384);
            }
        };

        @Override
        public Type<Apply> type()
        {
            return TYPE;
        }
    }

    public record Result(BlockPos pos, String message) implements CustomPacketPayload
    {

        public static final Type<Result> TYPE = new Type<>(id("emitter_result"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Result> CODEC = new StreamCodec<>()
        {

            public Result decode(RegistryFriendlyByteBuf buffer)
            {
                return new Result(buffer.readBlockPos(), buffer.readUtf(256));
            }

            public void encode(RegistryFriendlyByteBuf buffer, Result value)
            {
                buffer.writeBlockPos(value.pos);
                buffer.writeUtf(value.message, 256);
            }
        };

        @Override
        public Type<Result> type()
        {
            return TYPE;
        }
    }

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var registrar = event.registrar("1");
        registrar.playToClient(Open.TYPE, Open.CODEC,
                (payload, context) -> context.enqueueWork(() -> clientOpener.accept(payload)));
        registrar.playToClient(Result.TYPE, Result.CODEC,
                (payload, context) -> context.enqueueWork(() -> clientResult.accept(payload)));
        registrar.playToServer(Apply.TYPE, Apply.CODEC, (payload, context) -> context.enqueueWork(() ->
        {
            if (!(context.player() instanceof ServerPlayer player))
            {
                return;
            }
            if (!canEdit(player, payload.pos))
            {
                context.reply(new Result(payload.pos,
                        "Cannot edit: emitter unavailable, protected, or more than 8 blocks away."));
                return;
            }
            try
            {
                EmitterSettings settings = new EmitterSettings(TagParser.parseTag(payload.settings));
                settings.particle(player.registryAccess());
                ((EmitterBlockEntity) player.serverLevel().getBlockEntity(payload.pos)).configure(settings);
                context.reply(
                        new Result(payload.pos, "Saved. Particle limits and video particle settings still apply."));
            }
            catch (RuntimeException | CommandSyntaxException exception)
            {
                player.displayClientMessage(Component.literal("Emitter settings rejected: invalid particle options."),
                        true);
                context.reply(new Result(payload.pos, "Server rejected particle options. Check the Block tab's JSON."));
            }
        }));
    }

    public static boolean canEdit(ServerPlayer player, BlockPos pos)
    {
        return Feature.PARTICLE_EMITTER.isEnabled() && !player.isSpectator() && player.getAbilities().mayBuild
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64
                && player.serverLevel().hasChunkAt(pos) && player.serverLevel().mayInteract(player, pos)
                && player.serverLevel().getBlockEntity(pos) instanceof EmitterBlockEntity;
    }
}
