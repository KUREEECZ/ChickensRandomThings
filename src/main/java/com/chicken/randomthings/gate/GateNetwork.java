package com.chicken.randomthings.gate;

import com.chicken.randomthings.ChickensRandomThings;
import com.chicken.randomthings.config.Feature;
import java.util.function.Consumer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;

public final class GateNetwork
{

    private GateNetwork()
    {
    }

    public static Consumer<Open> clientOpener = payload ->
    {
    };

    private static ResourceLocation id(String path)
    {
        return ResourceLocation.fromNamespaceAndPath(ChickensRandomThings.MOD_ID, path);
    }

    public record Open(BlockPos pos, GateOpening mode, boolean high, boolean alongX, int sections, int height)
            implements CustomPacketPayload
    {

        public static final Type<Open> TYPE = new Type<>(id("open_gate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Open> CODEC = new StreamCodec<>()
        {

            public Open decode(RegistryFriendlyByteBuf b)
            {
                return new Open(b.readBlockPos(), b.readEnum(GateOpening.class), b.readBoolean(), b.readBoolean(),
                        b.readVarInt(), b.readVarInt());
            }

            public void encode(RegistryFriendlyByteBuf b, Open p)
            {
                b.writeBlockPos(p.pos);
                b.writeEnum(p.mode);
                b.writeBoolean(p.high);
                b.writeBoolean(p.alongX);
                b.writeVarInt(p.sections);
                b.writeVarInt(p.height);
            }
        };

        @Override
        public Type<Open> type()
        {
            return TYPE;
        }
    }

    public record Apply(BlockPos pos, GateOpening mode, boolean high, int height) implements CustomPacketPayload
    {

        public static final Type<Apply> TYPE = new Type<>(id("apply_gate"));
        public static final StreamCodec<RegistryFriendlyByteBuf, Apply> CODEC = new StreamCodec<>()
        {

            public Apply decode(RegistryFriendlyByteBuf b)
            {
                return new Apply(b.readBlockPos(), b.readEnum(GateOpening.class), b.readBoolean(), b.readVarInt());
            }

            public void encode(RegistryFriendlyByteBuf b, Apply p)
            {
                b.writeBlockPos(p.pos);
                b.writeEnum(p.mode);
                b.writeBoolean(p.high);
                b.writeVarInt(p.height);
            }
        };

        @Override
        public Type<Apply> type()
        {
            return TYPE;
        }
    }

    public static boolean canEdit(Player player, BlockPos pos)
    {
        return Feature.MODULAR_GATES.isEnabled() && !player.isSpectator() && player.getAbilities().mayBuild
                && (player.getMainHandItem().getItem() instanceof GateToolItem
                        || player.getOffhandItem().getItem() instanceof GateToolItem)
                && player.distanceToSqr(pos.getX() + .5, pos.getY() + .5, pos.getZ() + .5) <= 64
                && player.level().hasChunkAt(pos) && player.level().mayInteract(player, pos)
                && (player.level().getBlockState(pos).getBlock() instanceof ModularGateBlock
                        || player.level().getBlockState(pos).getBlock() instanceof GatePartBlock);
    }

    public static void open(ServerPlayer player, BlockPos clicked)
    {
        if (!canEdit(player, clicked))
        {
            return;
        }
        var level = player.serverLevel();
        BlockState state;
        int count;
        int height;
        if (level.getBlockEntity(clicked) instanceof GatePartBlockEntity)
        {
            var master = GateSwing.anchor(level, clicked);
            if (master == null)
            {
                return;
            }
            state = master.restore.get(master.getBlockPos());
            height = master.visualHeight;
            count = (int) master.restore.values().stream().filter(s -> s.getBlock() instanceof ModularGateBlock)
                    .count();
        }
        else
        {
            var group = GateController.collect(level, clicked);
            if (!GateController.editable(level, group, player))
            {
                return;
            }
            state = level.getBlockState(clicked);
            count = group.blocks().size();
            height = GateBlockEntity.at(level, clicked).visualHeight();
        }
        PacketDistributor.sendToPlayer(player,
                new Open(clicked, state.getValue(ModularGateBlock.OPENING), state.getValue(ModularGateBlock.HIGH_HINGE),
                        state.getValue(ModularGateBlock.AXIS) == Direction.Axis.X, count, height));
    }

    public static void register(RegisterPayloadHandlersEvent event)
    {
        var registrar = event.registrar("1");
        registrar.playToClient(Open.TYPE, Open.CODEC,
                (p, context) -> context.enqueueWork(() -> clientOpener.accept(p)));
        registrar.playToServer(Apply.TYPE, Apply.CODEC, (p, context) -> context.enqueueWork(() ->
        {
            if (context.player() instanceof ServerPlayer player
                    && !GateController.configure(player.serverLevel(), p.pos, player, p.mode, p.high, p.height))
            {
                GateController.message(player, "settings_failed");
            }
        }));
    }
}
