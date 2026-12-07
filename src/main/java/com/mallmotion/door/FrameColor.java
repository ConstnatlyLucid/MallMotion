package com.mallmotion.door;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

public enum FrameColor implements StringRepresentable {
    SILVER("silver"), BLACK("black"), WHITE("white"), BRONZE("bronze");

    public static final Codec<FrameColor> CODEC = StringRepresentable.fromEnum(FrameColor::values);
    public final String id;

    FrameColor(String id) {
        this.id = id;
    }

    @Override
    public String getSerializedName() {
        return id;
    }
}
