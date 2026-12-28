package com.mervyn.beastwright.entity;

import net.minecraft.world.phys.AABB;

public interface Beam {

    int ownerId();

    float beamYaw();

    float beamPitch();

    float length();

    AABB getBoundingBoxForCulling();
}
