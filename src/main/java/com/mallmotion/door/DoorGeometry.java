package com.mallmotion.door;

import net.minecraft.core.Direction;
import net.minecraft.world.phys.AABB;

/** Converts door space (x along the door, y up, z depth toward the front) into world-axis boxes. */
public final class DoorGeometry {
    private DoorGeometry() {
    }

    /** Direction in which door-space x increases. */
    public static Direction right(Direction facing) {
        return facing.getClockWise();
    }

    /** Box in door space -> AABB relative to the controller block's minimum corner. */
    public static AABB box(Direction facing, double x0, double y0, double z0, double x1, double y1, double z1) {
        Direction r = right(facing);
        boolean rPos = r.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        boolean fPos = facing.getAxisDirection() == Direction.AxisDirection.POSITIVE;
        double a0 = rPos ? x0 : 1 - x1;
        double a1 = rPos ? x1 : 1 - x0;
        double d0 = fPos ? z0 : 1 - z1;
        double d1 = fPos ? z1 : 1 - z0;
        if (r.getAxis() == Direction.Axis.X) {
            return new AABB(a0, y0, d0, a1, y1, d1);
        }
        return new AABB(d0, y0, a0, d1, y1, a1);
    }
}
