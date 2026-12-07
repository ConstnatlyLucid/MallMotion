package com.mallmotion.door;

public enum DoorMode {
    AUTO("auto"), HOLD_OPEN("hold_open"), HOLD_CLOSED("hold_closed"), LOCKED("locked");

    public final String id;

    DoorMode(String id) {
        this.id = id;
    }

    public static DoorMode byIndex(int i) {
        DoorMode[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
