package com.chicken.randomthings.gate;

import net.minecraft.util.StringRepresentable;

public enum GateOpening implements StringRepresentable
{

    UP("up"), DOOR("door"), DOUBLE_DOOR("double_door");

    private final String name;

    GateOpening(String name)
    {
        this.name = name;
    }

    @Override
    public String getSerializedName()
    {
        return name;
    }
}
