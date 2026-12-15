package dev.render4u.core.event.impl;

import dev.render4u.core.event.Event;
import net.minecraft.world.phys.Vec3;

public final class EventWorld3D extends Event {
    private static final EventWorld3D INSTANCE = new EventWorld3D();

    private Vec3 cameraPos = Vec3.ZERO;
    private float partialTick;

    private EventWorld3D() {
    }

    public static EventWorld3D get(Vec3 cameraPos, float partialTick) {
        INSTANCE.cameraPos = cameraPos != null ? cameraPos : Vec3.ZERO;
        INSTANCE.partialTick = partialTick;
        INSTANCE.setCancelled(false);
        return INSTANCE;
    }

    public Vec3 cameraPos() {
        return cameraPos;
    }

    public float partialTick() {
        return partialTick;
    }
}
