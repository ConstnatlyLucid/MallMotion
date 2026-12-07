package com.mallmotion.client;

import com.mallmotion.door.DoorType;
import com.mallmotion.door.FrameColor;
import com.mallmotion.door.GlassType;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.core.Direction;

public class DoorRenderState extends BlockEntityRenderState {
    public DoorType type = DoorType.DOUBLE;
    public FrameColor frame = FrameColor.SILVER;
    public GlassType glass = GlassType.CLEAR;
    public Direction facing = Direction.NORTH;
    public int width = 2;
    public int height = 3;
    public boolean mirrored;
    public boolean lights = true;
    /** 0 = green (idle), 1 = amber (active / held open), 2 = red (locked / held closed) */
    public int status;
    public float eased;
}
