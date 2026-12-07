package com.mallmotion.block;

import com.mallmotion.ModRegistry;
import com.mallmotion.door.DoorGeometry;
import com.mallmotion.door.DoorMode;
import com.mallmotion.door.DoorType;
import com.mallmotion.door.GlassType;
import com.mallmotion.item.WrenchItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

import java.util.List;

/**
 * One block entity per door, living in the controller cell (col 0, row 0).
 * The server decides {@code target} (open/closed); client and server then advance {@code progress}
 * with the same deterministic per-tick step so the animation is smooth without per-tick packets.
 */
public class DoorBlockEntity extends BlockEntity {
    /** Height of the header housing at the top of the door. */
    public static final double HEADER = 0.28;
    /** Collision/selection slab depth (door space z). */
    public static final double COLL_Z0 = 0.375;
    public static final double COLL_Z1 = 0.625;

    private static final int[] OPEN_TICKS = {50, 36, 26, 18, 10};
    private static final int[] CLOSE_TICKS = {60, 44, 32, 22, 12};
    public static final int[] DELAYS = {20, 40, 60, 100, 160, 240};

    // ---- persisted configuration ----
    private int width = 2;
    private int height = 3;
    private int glass = 0;
    private boolean mirrored = false;
    private boolean sensorLights = true;
    private int range = 3;
    private int closeDelay = 60;
    private int openSpeed = 3;
    private int closeSpeed = 3;
    private DoorMode mode = DoorMode.AUTO;

    // ---- animation / runtime state ----
    private boolean target = false;
    public float progress = 0f;
    public float prevProgress = 0f;
    private int holdTicks = 0;
    private boolean detected = false;
    private boolean obstructed = false;

    public DoorBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistry.DOOR_BE.get(), pos, state);
        if (state.getBlock() instanceof DoorBlock door) {
            this.width = door.type().defaultWidth;
            this.height = door.type().defaultHeight;
        }
    }

    // ------------------------------------------------------------------ accessors
    public int width() { return width; }
    public int height() { return height; }
    public int glassIndex() { return glass; }
    public GlassType glassType() { return GlassType.byIndex(glass); }
    public boolean mirrored() { return mirrored; }
    public boolean sensorLights() { return sensorLights; }
    public int range() { return range; }
    public int closeDelay() { return closeDelay; }
    public int openSpeed() { return openSpeed; }
    public int closeSpeed() { return closeSpeed; }
    public DoorMode mode() { return mode; }
    public boolean targetOpen() { return target; }

    public DoorType type() {
        return getBlockState().getBlock() instanceof DoorBlock d ? d.type() : DoorType.DOUBLE;
    }

    public Direction facing() {
        return getBlockState().getValue(DoorBlock.FACING);
    }

    public static float ease(float p) {
        return p * p * (3f - 2f * p);
    }

    public void init(int w, int h, int glassIndex) {
        this.width = w;
        this.height = h;
        this.glass = glassIndex;
        sync();
    }

    public void setSize(int w, int h) {
        this.width = w;
        this.height = h;
        sync();
    }

    public void setGlass(int g) {
        this.glass = Math.floorMod(g, GlassType.values().length);
        sync();
    }

    // ------------------------------------------------------------------ collision
    /** Dynamic collision for one cell of the door; follows the animated panel positions. */
    public VoxelShape collision(int col, int row, Direction facing) {
        Direction r = DoorGeometry.right(facing);
        double e = ease(progress);
        VoxelShape[] out = {Shapes.empty()};
        double panelTop = height - HEADER;
        type().layout(width, mirrored, e, (x0, x1, track) -> {
            double cx0 = Math.max(x0, col);
            double cx1 = Math.min(x1, col + 1.0);
            double cy0 = Math.max(0.0, row);
            double cy1 = Math.min(panelTop, row + 1.0);
            if (cx1 - cx0 > 1.0E-4 && cy1 - cy0 > 1.0E-4) {
                out[0] = Shapes.or(out[0], cellBox(facing, r, col, row, cx0, cy0, COLL_Z0, cx1, cy1, COLL_Z1));
            }
        });
        // header housing is always solid
        double hy0 = Math.max(height - HEADER, row);
        double hy1 = Math.min(height, row + 1.0);
        if (hy1 - hy0 > 1.0E-4) {
            out[0] = Shapes.or(out[0], cellBox(facing, r, col, row, col, hy0, 0.30, col + 1.0, hy1, 0.70));
        }
        return out[0];
    }

    private static VoxelShape cellBox(Direction facing, Direction r, int col, int row,
                                      double x0, double y0, double z0, double x1, double y1, double z1) {
        AABB box = DoorGeometry.box(facing, x0, y0, z0, x1, y1, z1).move(-r.getStepX() * col, -row, -r.getStepZ() * col);
        double ax0 = Math.max(0, box.minX), ay0 = Math.max(0, box.minY), az0 = Math.max(0, box.minZ);
        double ax1 = Math.min(1, box.maxX), ay1 = Math.min(1, box.maxY), az1 = Math.min(1, box.maxZ);
        if (ax1 <= ax0 || ay1 <= ay0 || az1 <= az0) {
            return Shapes.empty();
        }
        return Shapes.create(ax0, ay0, az0, ax1, ay1, az1);
    }


    public AABB getRenderBoundingBox() {
        Direction f = getBlockState().getValue(DoorBlock.FACING);
        return DoorGeometry.box(f, -width, -0.5, -0.5, width * 2.0, height + 1.0, 1.5)
                .inflate(width + 1.0).move(worldPosition);
    }

    // ------------------------------------------------------------------ ticking
    public static void tick(Level level, BlockPos pos, BlockState state, DoorBlockEntity be) {
        if (level.isClientSide()) {
            be.advance();
            return;
        }
        be.serverTick(level, pos, state);
    }

    private void advance() {
        prevProgress = progress;
        if (target) {
            if (progress < 1f) {
                progress = Math.min(1f, progress + 1f / OPEN_TICKS[clampSpeed(openSpeed) - 1]);
            }
        } else if (progress > 0f) {
            progress = Math.max(0f, progress - 1f / CLOSE_TICKS[clampSpeed(closeSpeed) - 1]);
        }
    }

    private static int clampSpeed(int v) {
        return Math.max(1, Math.min(5, v));
    }

    private void serverTick(Level level, BlockPos pos, BlockState state) {
        float before = progress;
        boolean desired = decide(level, pos, state);
        if (desired != target) {
            target = desired;
            if (target) {
                if (progress < 1f) playSound(level, ModRegistry.DOOR_OPEN.get(), 0.9f);
            } else {
                playSound(level, ModRegistry.DOOR_CLOSE.get(), 0.9f);
            }
            sync();
        }
        advance();
        if (before > 0f && progress == 0f && !target) {
            playSound(level, ModRegistry.DOOR_LATCH.get(), 0.7f);
        }
        if (before != progress && (progress == 0f || progress == 1f)) {
            setChanged();
        }
    }

    private boolean decide(Level level, BlockPos pos, BlockState state) {
        boolean needScan = mode == DoorMode.AUTO || progress > 0f;
        if (needScan) {
            int interval = (progress > 0f || target) ? 2 : 5;
            if ((level.getGameTime() + (pos.asLong() & 3L)) % interval == 0L) {
                scan(level, pos, state);
            }
        } else {
            detected = false;
            obstructed = false;
        }
        boolean want;
        switch (mode) {
            case HOLD_OPEN -> want = true;
            case AUTO -> {
                if (detected) {
                    holdTicks = closeDelay;
                    want = true;
                } else if (holdTicks > 0) {
                    holdTicks--;
                    want = true;
                } else {
                    want = false;
                }
            }
            default -> {
                holdTicks = 0;
                want = false;
            }
        }
        // never close on somebody standing in the doorway (any mode, any living entity)
        if (!want && obstructed) {
            want = true;
        }
        return want;
    }

    private void scan(Level level, BlockPos pos, BlockState state) {
        Direction f = state.getValue(DoorBlock.FACING);
        AABB sensor = DoorGeometry.box(f, 0, 0, 0, width, height, 1).move(pos);
        sensor = f.getAxis() == Direction.Axis.Z ? sensor.inflate(0.5, 0, range) : sensor.inflate(range, 0, 0.5);
        AABB slab = DoorGeometry.box(f, 0, 0, 0.15, width, Math.max(1.0, height - HEADER), 0.85).move(pos);
        List<LivingEntity> list = level.getEntitiesOfClass(LivingEntity.class, sensor, e -> e.isAlive() && !e.isSpectator());
        boolean det = false;
        boolean obs = false;
        for (LivingEntity e : list) {
            if (!det && eligible(e)) det = true;
            if (!obs && e.getBoundingBox().intersects(slab)) obs = true;
            if (det && obs) break;
        }
        detected = det;
        obstructed = obs;
    }

    private static boolean eligible(LivingEntity e) {
        if (e instanceof Player) return true;
        return !(e instanceof Enemy) && !(e instanceof ArmorStand);
    }

    private void playSound(Level level, SoundEvent event, float volume) {
        AABB box = DoorGeometry.box(facing(), 0, 0, 0, width, height, 1).move(worldPosition);
        level.playSound(null, box.getCenter().x, box.getCenter().y, box.getCenter().z, event, SoundSource.BLOCKS, volume, 1.0f);
    }

    // ------------------------------------------------------------------ commands
    /** Control panel command. Returns false when the door is locked and refuses it. */
    public boolean panelCommand(DoorMode requested) {
        if (mode == DoorMode.LOCKED && (requested == DoorMode.HOLD_OPEN || requested == DoorMode.HOLD_CLOSED)) {
            return false;
        }
        mode = requested;
        holdTicks = 0;
        sync();
        return true;
    }

    /** Adjuster tool: change one property. Returns the feedback text. */
    public Component applyWrench(Level level, BlockPos pos, WrenchItem.Mode m) {
        String value;
        switch (m) {
            case WIDTH -> {
                DoorType t = type();
                int nw = width + 1 > DoorType.MAX_WIDTH ? t.minWidth : width + 1;
                if (!DoorStructure.resize(level, pos, this, nw, height)) {
                    return Component.translatable("message.mallmotion.resize_failed");
                }
                value = String.valueOf(width);
            }
            case HEIGHT -> {
                int nh = height + 1 > DoorType.MAX_HEIGHT ? 1 : height + 1;
                if (!DoorStructure.resize(level, pos, this, width, nh)) {
                    return Component.translatable("message.mallmotion.resize_failed");
                }
                value = String.valueOf(height);
            }
            case RANGE -> {
                range = range % 8 + 1;
                value = range + " m";
                sync();
            }
            case CLOSE_DELAY -> {
                int next = DELAYS[0];
                for (int d : DELAYS) {
                    if (d > closeDelay) { next = d; break; }
                }
                closeDelay = next;
                value = String.format("%.1f s", closeDelay / 20.0);
                sync();
            }
            case OPEN_SPEED -> {
                openSpeed = openSpeed % 5 + 1;
                value = openSpeed + " / 5";
                sync();
            }
            case CLOSE_SPEED -> {
                closeSpeed = closeSpeed % 5 + 1;
                value = closeSpeed + " / 5";
                sync();
            }
            case SENSOR_LIGHTS -> {
                sensorLights = !sensorLights;
                value = Component.translatable(sensorLights ? "wrench.mallmotion.on" : "wrench.mallmotion.off").getString();
                sync();
            }
            default -> {
                if (type() != DoorType.SINGLE) {
                    return Component.translatable("message.mallmotion.single_only");
                }
                mirrored = !mirrored;
                value = Component.translatable(mirrored ? "wrench.mallmotion.left" : "wrench.mallmotion.right").getString();
                sync();
            }
        }
        return Component.translatable("message.mallmotion.set", Component.translatable("wrench.mallmotion." + m.name().toLowerCase(java.util.Locale.ROOT)), value);
    }

    // ------------------------------------------------------------------ sync & persistence
    private void sync() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(ValueOutput out) {
        super.saveAdditional(out);
        out.putInt("width", width);
        out.putInt("height", height);
        out.putInt("glass", glass);
        out.putBoolean("mirrored", mirrored);
        out.putBoolean("sensor_lights", sensorLights);
        out.putInt("range", range);
        out.putInt("close_delay", closeDelay);
        out.putInt("open_speed", openSpeed);
        out.putInt("close_speed", closeSpeed);
        out.putInt("mode", mode.ordinal());
        out.putBoolean("target", target);
        out.putFloat("progress", progress);
        out.putInt("hold", holdTicks);
    }

    @Override
    protected void loadAdditional(ValueInput in) {
        super.loadAdditional(in);
        width = in.getIntOr("width", width);
        height = in.getIntOr("height", height);
        glass = in.getIntOr("glass", 0);
        mirrored = in.getBooleanOr("mirrored", false);
        sensorLights = in.getBooleanOr("sensor_lights", true);
        range = in.getIntOr("range", 3);
        closeDelay = in.getIntOr("close_delay", 60);
        openSpeed = in.getIntOr("open_speed", 3);
        closeSpeed = in.getIntOr("close_speed", 3);
        mode = DoorMode.byIndex(in.getIntOr("mode", 0));
        target = in.getBooleanOr("target", false);
        progress = in.getFloatOr("progress", target ? 1f : 0f);
        prevProgress = progress;
        holdTicks = in.getIntOr("hold", 0);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveWithoutMetadata(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
