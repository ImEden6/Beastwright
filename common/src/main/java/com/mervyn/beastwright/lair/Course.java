package com.mervyn.beastwright.lair;

import net.minecraft.util.StringRepresentable;

public enum Course implements StringRepresentable {
    STILL("still"),
    WANDER("wander"),
    WALK("walk");

    public static final EnumCodec<Course> CODEC = StringRepresentable.fromEnum(Course::values);

    private final String name;

    Course(String name) {
        this.name = name;
    }

    public Course next() {
        return values()[(ordinal() + 1) % values().length];
    }

    @Override
    public String getSerializedName() {
        return name;
    }
}
