package com.chicken.randomthings.gate;

import net.minecraft.util.StringRepresentable;

public enum GateState implements StringRepresentable
{

    CLOSED("closed"), OPEN("open"), OPEN_TOP("open_top"), OPEN_PANEL("open_panel");

    private final String name;

    GateState(String name)
    {
        this.name = name;
    }

    @Override
    public String getSerializedName()
    {
        return name;
    }

    public boolean isOpen()
    {
        return this != CLOSED;
    }
}
