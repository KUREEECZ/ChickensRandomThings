package com.chicken.randomthings.gate;

import com.chicken.randomthings.config.Feature;
import com.chicken.randomthings.registry.ModBlockEntities;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * Only open hinged gates use these entities. Nothing ticks; snapshots belong to
 * one anchor.
 */
public final class GatePartBlockEntity extends BlockEntity
{

    public BlockPos anchor = BlockPos.ZERO;
    public UUID session = new UUID(0, 0);
    public boolean original;
    public boolean originalAlongX;
    public List<GatePanel> panels = List.of();
    public Map<BlockPos, BlockState> restore = Map.of();
    public int visualHeight;
    public int swingAway = 1;
    private VoxelShape collision = Shapes.empty();

    public GatePartBlockEntity(BlockPos pos, BlockState state)
    {
        super(ModBlockEntities.GATE_PART_ENTITY.get(), pos, state);
    }

    public VoxelShape collision()
    {
        return collision;
    }

    public void rebuildShape()
    {
        collision = Shapes.empty();
        for (var panel : panels)
        {
            collision = Shapes.or(collision, Shapes.create(panel.box()));
        }
        collision = collision.optimize();
    }

    private CompoundTag visualTag()
    {
        var tag = new CompoundTag();
        tag.putLong("Anchor", anchor.asLong());
        tag.putUUID("Session", session);
        tag.putBoolean("Original", original);
        tag.putBoolean("AlongX", originalAlongX);
        var pieces = new ListTag();
        panels.forEach(panel -> pieces.add(panel.save()));
        tag.put("Panels", pieces);
        return tag;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.saveAdditional(tag, registries);
        tag.merge(visualTag());
        tag.putInt("VisualHeight", visualHeight);
        tag.putInt("SwingAway", swingAway);
        var saved = new ListTag();
        restore.forEach((pos, state) ->
        {
            var cell = new CompoundTag();
            cell.putLong("Pos", pos.asLong());
            cell.put("State", NbtUtils.writeBlockState(state));
            saved.add(cell);
        });
        if (!saved.isEmpty())
        {
            tag.put("Restore", saved);
        }
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries)
    {
        super.loadAdditional(tag, registries);
        anchor = BlockPos.of(tag.getLong("Anchor"));
        visualHeight = Math.clamp(tag.getInt("VisualHeight"), 0, GateBlockEntity.MAX_HEIGHT);
        swingAway = tag.getInt("SwingAway") < 0 ? -1 : 1;
        session = tag.hasUUID("Session") ? tag.getUUID("Session") : new UUID(0, 0);
        original = tag.getBoolean("Original");
        originalAlongX = tag.getBoolean("AlongX");
        panels = tag.getList("Panels", Tag.TAG_COMPOUND).stream().map(cell -> GatePanel.load((CompoundTag) cell))
                .toList();
        var saved = new LinkedHashMap<BlockPos, BlockState>();
        for (var cell : tag.getList("Restore", Tag.TAG_COMPOUND))
        {
            var entry = (CompoundTag) cell;
            saved.put(BlockPos.of(entry.getLong("Pos")),
                    NbtUtils.readBlockState(registries.lookupOrThrow(Registries.BLOCK), entry.getCompound("State")));
        }
        restore = saved;
        rebuildShape();
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries)
    {
        return visualTag();
    }

    @Override
    public ClientboundBlockEntityDataPacket getUpdatePacket()
    {
        return ClientboundBlockEntityDataPacket.create(this);
    }

    @Override
    public void onLoad()
    {
        super.onLoad();
        if (level instanceof ServerLevel server && Feature.MODULAR_GATES.isEnabled())
        {
            server.scheduleTick(worldPosition, getBlockState().getBlock(), 1);
        }
    }
}
