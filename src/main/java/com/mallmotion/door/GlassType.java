package com.mallmotion.door;

public enum GlassType {
    CLEAR("clear"), LIGHT_BLUE("light_blue"), DARK("dark"), FROSTED("frosted");

    public final String id;

    GlassType(String id) {
        this.id = id;
    }

    public static GlassType byIndex(int i) {
        GlassType[] v = values();
        return v[Math.floorMod(i, v.length)];
    }
}
