package com.mallmotion.door;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;

/** The three door layouts. All geometry is expressed in "door space": x along the door (0..width), y up, z depth (0..1). */
public enum DoorType implements StringRepresentable {
    SINGLE("single", 1, 1, 2),
    DOUBLE("double", 2, 2, 3),
    FOUR("four", 4, 4, 3);

    public static final Codec<DoorType> CODEC = StringRepresentable.fromEnum(DoorType::values);
    public static final int MAX_WIDTH = 12;
    public static final int MAX_HEIGHT = 5;

    public final String id;
    public final int minWidth;
    public final int defaultWidth;
    public final int defaultHeight;

    DoorType(String id, int minWidth, int defaultWidth, int defaultHeight) {
        this.id = id;
        this.minWidth = minWidth;
        this.defaultWidth = defaultWidth;
        this.defaultHeight = defaultHeight;
    }

    @Override
    public String getSerializedName() {
        return id;
    }

    @FunctionalInterface
    public interface PanelSink {
        /** @param x0 left edge, x1 right edge (door space), track 0 = outer rail, 1 = inner rail */
        void accept(double x0, double x1, int track);
    }

    /** Depth centre of the rail a panel rides on. */
    public double railZ(int track) {
        if (this == FOUR) {
            return track == 0 ? 0.43 : 0.57;
        }
        return 0.5;
    }

    /**
     * Emits every moving panel for the given eased opening (0 = closed, 1 = fully open).
     * Panels slide into the wall pocket beside the opening, so they may extend outside 0..width.
     */
    public void layout(int width, boolean mirrored, double e, PanelSink sink) {
        double w = width;
        switch (this) {
            case SINGLE -> {
                double shift = w * e * (mirrored ? -1 : 1);
                sink.accept(shift, w + shift, 0);
            }
            case DOUBLE -> {
                double h = w / 2.0;
                sink.accept(-h * e, h - h * e, 0);
                sink.accept(h + h * e, w + h * e, 0);
            }
            case FOUR -> {
                double q = w / 4.0;
                // outer panels slide one panel-width, inner panels telescope two panel-widths on the second rail
                sink.accept(-q * e, q - q * e, 0);
                sink.accept(q - 2 * q * e, 2 * q - 2 * q * e, 1);
                sink.accept(2 * q + 2 * q * e, 3 * q + 2 * q * e, 1);
                sink.accept(3 * q + q * e, w + q * e, 0);
            }
        }
    }
}
