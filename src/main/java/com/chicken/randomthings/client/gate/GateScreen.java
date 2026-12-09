package com.chicken.randomthings.client.gate;

import com.chicken.randomthings.gate.GateBlockEntity;
import com.chicken.randomthings.gate.GateNetwork;
import com.chicken.randomthings.gate.GateOpening;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.neoforged.neoforge.network.PacketDistributor;

public final class GateScreen extends Screen
{

    private final GateNetwork.Open gate;
    private GateOpening mode;
    private boolean high;
    private String heightText;
    private Button save;
    private int left;
    private int top;

    public GateScreen(GateNetwork.Open gate)
    {
        super(Component.translatable("screen.chickensrandomthings.gate"));
        this.gate = gate;
        mode = gate.mode();
        high = gate.high();
        heightText = gate.height() == 0 ? "" : Integer.toString(gate.height());
    }

    public static void open(GateNetwork.Open gate)
    {
        Minecraft.getInstance().setScreen(new GateScreen(gate));
    }

    @Override
    public boolean isPauseScreen()
    {
        return false;
    }

    @Override
    protected void init()
    {
        left = (width - 300) / 2;
        top = (height - 220) / 2;
        clearWidgets();
        addRenderableWidget(
                Button.builder(Component.translatable("screen.chickensrandomthings.gate.opening", modeName()), button ->
                {
                    mode = GateOpening.values()[(mode.ordinal() + 1) % GateOpening.values().length];
                    init();
                }).bounds(left + 16, top + 45, 268, 20).build());
        if (mode == GateOpening.DOOR)
        {
            var side = gate.alongX() ? high ? "east" : "west" : high ? "south" : "north";
            addRenderableWidget(Button.builder(Component.translatable("screen.chickensrandomthings.gate.hinge",
                    Component.translatable("direction.chickensrandomthings." + side)), button ->
                    {
                        high = !high;
                        init();
                    }).bounds(left + 16, top + 74, 268, 20).build());
        }
        if (mode == GateOpening.UP)
        {
            var input = new EditBox(font, left + 174, top + 74, 110, 20,
                    Component.translatable("screen.chickensrandomthings.gate.height"));
            input.setMaxLength(4);
            input.setFilter(value -> value.isEmpty() || value.chars().allMatch(Character::isDigit));
            input.setHint(Component.translatable("screen.chickensrandomthings.gate.full"));
            input.setValue(heightText);
            input.setResponder(value ->
            {
                heightText = value;
                if (save != null)
                {
                    save.active = validHeight();
                }
            });
            addRenderableWidget(input);
        }
        addRenderableWidget(Button.builder(Component.translatable("gui.cancel"), button -> onClose())
                .bounds(left + 16, top + 184, 130, 20).build());
        save = addRenderableWidget(Button.builder(Component.translatable("gui.done"), button ->
        {
            PacketDistributor.sendToServer(new GateNetwork.Apply(gate.pos(), mode, high,
                    heightText.isEmpty() ? 0 : Integer.parseInt(heightText)));
            onClose();
        }).bounds(left + 154, top + 184, 130, 20).build());
        save.active = validHeight();
    }

    private boolean validHeight()
    {
        try
        {
            return heightText.isEmpty() || Integer.parseInt(heightText) <= GateBlockEntity.MAX_HEIGHT;
        }
        catch (NumberFormatException exception)
        {
            return false;
        }
    }

    private Component modeName()
    {
        return Component.translatable("gate.chickensrandomthings." + mode.getSerializedName());
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
    {
        renderBackground(graphics, mouseX, mouseY, partialTick);
        graphics.fill(left, top, left + 300, top + 220, 0xF022252D);
        graphics.drawCenteredString(font, title, left + 150, top + 12, 0xFFFFFF);
        graphics.drawCenteredString(font,
                Component.translatable("screen.chickensrandomthings.gate.sections", gate.sections()), left + 150,
                top + 28, 0xB6BEC9);
        if (mode == GateOpening.UP)
        {
            graphics.drawString(font, Component.translatable("screen.chickensrandomthings.gate.height"), left + 16,
                    top + 80, 0xD4DAE4);
        }
        graphics.drawWordWrap(font,
                Component.translatable("screen.chickensrandomthings.gate." + mode.getSerializedName()), left + 16,
                top + 105, 268, 0xD4DAE4);
        graphics.drawWordWrap(font, Component.translatable("screen.chickensrandomthings.gate.closes"), left + 16,
                top + 154, 268, 0xA8B1BE);
        for (var widget : renderables)
        {
            widget.render(graphics, mouseX, mouseY, partialTick);
        }
    }
}
