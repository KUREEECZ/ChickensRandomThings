package com.chicken.randomthings;

import com.chicken.randomthings.gate.*;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

@GameTestHolder(ChickensRandomThings.MODID)
@PrefixGameTestTemplate(false)
public final class GateStyleGameTests {
    static ModularGateBlock style(int index) {
        return switch (Math.floorMod(index,3)) {
            case 0 -> ChickensRandomThings.IRON_GATE.get();
            case 1 -> ChickensRandomThings.FRAMED_IRON_GATE.get();
            default -> ChickensRandomThings.WOODEN_GATE.get();
        };
    }
    @GameTest(template="empty")
    public static void mixedStylesShareAllOpeningModesAndRestoreEachOriginalStyle(GameTestHelper h) {
        var level=h.getLevel(); var player=EnchantmentGameTests.player(h);
        player.setItemInHand(InteractionHand.MAIN_HAND,new ItemStack(ChickensRandomThings.GATE_TOOL.get()));
        for (var axis:new Direction.Axis[]{Direction.Axis.X,Direction.Axis.Z}) for (var mode:GateOpening.values()) {
            var cells=new ArrayList<BlockPos>();
            for (int s=0;s<3;s++) for (int y=1;y<=2;y++) {
                var local=axis==Direction.Axis.X?new BlockPos(2+s,y,3):new BlockPos(3,y,2+s);
                var block=style(s+y);
                h.setBlock(local,block.defaultBlockState().setValue(ModularGateBlock.AXIS,axis)); cells.add(h.absolutePos(local));
            }
            var origin=cells.getFirst(); player.setPos(origin.getX()+(axis==Direction.Axis.Z?-2:.5),origin.getY(),origin.getZ()+(axis==Direction.Axis.X?-2:.5));
            h.assertTrue(GateController.collect(level,origin).blocks().size()==6,"Mixed styles did not form one gate");
            h.assertTrue(GateController.configure(level,origin,player,mode,false),"Cannot configure mixed gate");
            var saved=new LinkedHashMap<BlockPos,BlockState>(); cells.forEach(pos -> saved.put(pos,level.getBlockState(pos)));
            h.assertTrue(GateController.toggle(level,origin,player),"Mixed gate failed to open: "+mode);
            if (mode==GateOpening.UP) {
                for (var pos:cells) h.assertTrue(level.getBlockState(pos).getValue(ModularGateBlock.STATE)==(pos.getY()==origin.getY()+1?GateState.OPEN_TOP:GateState.OPEN),"Mixed top caps wrong");
                h.assertTrue(GateController.toggle(level,cells.getLast(),player),"Mixed gate did not close from other style");
            } else h.assertTrue(GateSwing.close(level,cells.getLast(),player),"Mixed door did not close from other style");
            saved.forEach((pos,state) -> {
                h.assertTrue(level.getBlockState(pos)==state,"Opening changed source style or settings at "+pos);
                var drops=Block.getDrops(state,level,pos,null,null,new ItemStack(Items.IRON_PICKAXE));
                h.assertTrue(drops.size()==1 && drops.getFirst().is(state.getBlock().asItem()),"Mixed section dropped the wrong style");
            });
            for (var pos:cells) level.setBlock(pos,Blocks.AIR.defaultBlockState(),3);
        }
        h.succeed();
    }
    @GameTest(template="empty")
    public static void bottomTextureTracksAlignedGateBelowIncludingOtherStylesAndGaps(GameTestHelper h) {
        var top=new BlockPos(3,3,3); var below=top.below();
        h.setBlock(top,ChickensRandomThings.IRON_GATE.get());
        h.assertTrue(h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Unsupported section is not bottom");
        h.setBlock(below,ChickensRandomThings.FRAMED_IRON_GATE.get());
        h.assertTrue(!h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Different style below did not choose filler");
        h.setBlock(below,h.getBlockState(below).setValue(ModularGateBlock.AXIS,Direction.Axis.Z));
        h.assertTrue(h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Perpendicular section counted as support");
        h.setBlock(below,ChickensRandomThings.IRON_GATE.get());
        h.assertTrue(!h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Aligned section did not choose filler");
        var absolute=h.absolutePos(top);
        h.getLevel().setBlock(absolute,h.getBlockState(top).setValue(ModularGateBlock.BOTTOM,true),Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        GateTextureMaintenance.repair(h.getLevel().getChunkAt(absolute));
        h.assertTrue(!h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Old saved filler sections were not repaired on load");
        h.setBlock(below,Blocks.AIR);
        h.assertTrue(h.getBlockState(top).getValue(ModularGateBlock.BOTTOM),"Removing support did not restore bottom texture");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void turnedPanelsKeepEachStyleAndTextureRowsAcrossSaveRoundTrip(GameTestHelper h) {
        var cells=new ArrayList<BlockPos>();
        for (int x=2;x<=4;x++) for (int y=1;y<=2;y++) {
            var local=new BlockPos(x,y,3); var block=style(x+y);
            h.setBlock(local,block.defaultBlockState().setValue(ModularGateBlock.OPENING,GateOpening.DOUBLE_DOOR)); cells.add(h.absolutePos(local));
        }
        var origin=cells.getFirst(); var player=EnchantmentGameTests.player(h); player.setPos(origin.getX()+.5,origin.getY(),origin.getZ()-2);
        h.assertTrue(GateController.toggle(h.getLevel(),origin,player),"Mixed double door failed to open");
        var master=GateSwing.anchor(h.getLevel(),origin); var textures=new java.util.HashSet<net.minecraft.resources.ResourceLocation>();
        for (var pos:master.restore.keySet()) for (var panel:((GatePartBlockEntity)h.getLevel().getBlockEntity(pos)).panels) {
            textures.add(panel.texture()); float expected=pos.getY()==origin.getY()?8:0;
            h.assertTrue(panel.v0()==expected && panel.v1()==expected+16,"Turned panel used wrong vertical texture window");
            h.assertTrue(GatePanel.load(panel.save()).equals(panel),"Panel material or UVs lost during saving");
        }
        h.assertTrue(textures.equals(java.util.Set.of(ChickensRandomThings.IRON_GATE.get().texture(),ChickensRandomThings.WOODEN_GATE.get().texture())),"Mixed panels lost a style");
        var old=new GatePanel(new net.minecraft.world.phys.AABB(0,0,0,1,1,.125),true,0,16); var tag=old.save();
        tag.remove("Texture"); tag.remove("v0"); tag.remove("v1");
        h.assertTrue(GatePanel.load(tag).equals(old),"Older open-gate saves no longer load");
        h.assertTrue(GateSwing.close(h.getLevel(),origin,player),"Mixed saved gate did not close"); h.succeed();
    }
    @GameTest(template="empty")
    public static void retiredStyleConvertsToIronAndCannotBeNewlyCrafted(GameTestHelper h) {
        var input=CraftingInput.of(1,1,List.of(new ItemStack(ChickensRandomThings.FRAMED_IRON_GATE.get())));
        var output=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow().value().assemble(input,h.getLevel().registryAccess());
        h.assertTrue(output.is(ChickensRandomThings.IRON_GATE.get().asItem()) && output.getCount()==1,"Legacy style cannot be recovered as iron");
        h.assertTrue(h.getLevel().getRecipeManager().getRecipes().stream().noneMatch(r -> r.value().getResultItem(h.getLevel().registryAccess()).is(ChickensRandomThings.FRAMED_IRON_GATE.get().asItem())),"Retired style is still craftable");
        net.minecraft.world.item.CreativeModeTabs.tryRebuildTabContents(h.getLevel().enabledFeatures(),true,h.getLevel().registryAccess());
        for (var tab:net.minecraft.world.item.CreativeModeTabs.tabs()) h.assertTrue(tab.getSearchTabDisplayItems().stream().noneMatch(s -> s.is(ChickensRandomThings.FRAMED_IRON_GATE.get().asItem())),"Retired style is still advertised in creative");
        h.succeed();
    }
    @GameTest(template="empty")
    public static void woodenRecipeAcceptsMixedPlanksAndWoodUsesAnAxe(GameTestHelper h) {
        var oak=new ItemStack(Items.OAK_PLANKS); var birch=new ItemStack(Items.BIRCH_PLANKS);
        var input=CraftingInput.of(3,3,List.of(oak,birch,oak,birch,new ItemStack(Items.REDSTONE_TORCH),oak,birch,oak,birch));
        var output=h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,input,h.getLevel()).orElseThrow().value().assemble(input,h.getLevel().registryAccess());
        h.assertTrue(output.is(ChickensRandomThings.WOODEN_GATE.get().asItem()) && output.getCount()==8,"Wooden recipe does not accept mixed planks or has wrong yield");
        var noteInput=CraftingInput.of(3,3,List.of(oak,birch,oak,birch,new ItemStack(Items.REDSTONE),oak,birch,oak,birch));
        var matches=h.getLevel().getRecipeManager().getAllRecipesFor(RecipeType.CRAFTING).stream().filter(r -> r.value().matches(noteInput,h.getLevel())).toList();
        h.assertTrue(matches.size()==1 && matches.getFirst().value().assemble(noteInput,h.getLevel().registryAccess()).is(Items.NOTE_BLOCK),"Gate crafting still conflicts with the vanilla note block");
        var state=ChickensRandomThings.WOODEN_GATE.get().defaultBlockState();
        h.assertTrue(state.is(net.minecraft.tags.BlockTags.MINEABLE_WITH_AXE) && !state.requiresCorrectToolForDrops(),"Wooden gate has incorrect harvesting rules");
        h.assertTrue(h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING,CraftingInput.of(1,1,List.of(new ItemStack(ChickensRandomThings.WOODEN_GATE.get()))),h.getLevel()).isEmpty(),
                "Wooden sections can be converted into free iron sections");
        h.succeed();
    }
}
