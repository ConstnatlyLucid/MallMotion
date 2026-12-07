package com.mallmotion.client;

import com.mallmotion.MallMotion;
import com.mallmotion.block.DoorBlock;
import com.mallmotion.block.DoorBlockEntity;
import com.mallmotion.door.DoorGeometry;
import com.mallmotion.door.DoorMode;
import com.mallmotion.door.DoorType;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Draws the complete door (header, jambs, sliding panels, glass, sensor lights) from the controller block entity.
 * Panel positions come from {@link DoorType#layout} so rendering and collision always agree.
 */
public class DoorRenderer implements BlockEntityRenderer<DoorBlockEntity, DoorRenderState> {
    private static final double HEADER = DoorBlockEntity.HEADER;
    private static final double PANEL_T = 0.04;      // half thickness of a panel frame
    private static final double GLASS_T = 0.022;     // half thickness of the glass
    private static final double STILE = 0.06;
    private static final double RAIL_TOP = 0.07;
    private static final double RAIL_BOTTOM = 0.12;

    private static Identifier tex(String path) {
        return Identifier.fromNamespaceAndPath(MallMotion.MOD_ID, "textures/block/" + path + ".png");
    }

    private static final Identifier[] FRAME = {tex("frame_silver"), tex("frame_black"), tex("frame_white"), tex("frame_bronze")};
    private static final Identifier[] GLASS = {tex("glass_clear"), tex("glass_light_blue"), tex("glass_dark"), tex("glass_frosted")};
    private static final Identifier HOUSING = tex("sensor_housing");
    private static final Identifier[] LIGHT = {tex("light_green"), tex("light_amber"), tex("light_red")};

    public DoorRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public DoorRenderState createRenderState() {
        return new DoorRenderState();
    }

    @Override
    public void extractRenderState(DoorBlockEntity be, DoorRenderState s, float partialTick, Vec3 cameraPos,
                                   ModelFeatureRenderer.@Nullable CrumblingOverlay crumbling) {
        BlockEntityRenderState.extractBase(be, s, crumbling);
        s.type = be.type();
        s.frame = ((DoorBlock) be.getBlockState().getBlock()).frame();
        s.glass = be.glassType();
        s.facing = be.facing();
        s.width = be.width();
        s.height = be.height();
        s.mirrored = be.mirrored();
        s.lights = be.sensorLights();
        float p = Mth.lerp(partialTick, be.prevProgress, be.progress);
        s.eased = DoorBlockEntity.ease(Mth.clamp(p, 0f, 1f));
        DoorMode m = be.mode();
        if (m == DoorMode.LOCKED || m == DoorMode.HOLD_CLOSED) {
            s.status = 2;
        } else if (m == DoorMode.HOLD_OPEN || be.targetOpen() || p > 0f) {
            s.status = 1;
        } else {
            s.status = 0;
        }
    }

    @Override
    public void submit(DoorRenderState s, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        final int light = s.lightCoords;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(FRAME[s.frame.ordinal()]), (pose, vc) -> {
            Box b = new Box(pose, vc, light, s.facing);
            drawFixed(b, s);
            drawPanelFrames(b, s);
        });
        collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(HOUSING), (pose, vc) -> {
            Box b = new Box(pose, vc, light, s.facing);
            drawSensorHousings(b, s);
        });
        if (s.lights) {
            collector.submitCustomGeometry(poseStack, RenderTypes.entityCutout(LIGHT[s.status]), (pose, vc) -> {
                Box b = new Box(pose, vc, 0x00F000F0, s.facing);
                drawSensorLights(b, s);
            });
        }
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(GLASS[s.glass.ordinal()]), (pose, vc) -> {
            Box b = new Box(pose, vc, light, s.facing);
            drawGlass(b, s);
        });
    }

    // ------------------------------------------------------------------ parts (door space)
    private static void drawFixed(Box b, DoorRenderState s) {
        double w = s.width, h = s.height;
        b.box(0, h - HEADER, 0.30, w, h, 0.70);                 // header housing
        b.box(0, h - HEADER - 0.03, 0.34, w, h - HEADER, 0.66); // drip lip under the housing
        b.box(0, 0, 0.32, 0.07, h - HEADER, 0.68);              // left jamb
        b.box(w - 0.07, 0, 0.32, w, h - HEADER, 0.68);          // right jamb
        b.box(0.07, 0, 0.38, w - 0.07, 0.02, 0.62);             // floor guide
    }

    private static void drawPanelFrames(Box b, DoorRenderState s) {
        double y0 = 0.02;
        double y1 = s.height - HEADER;
        s.type.layout(s.width, s.mirrored, s.eased, (x0, x1, track) -> {
            double zc = s.type.railZ(track);
            double z0 = zc - PANEL_T, z1 = zc + PANEL_T;
            double st = Math.min(STILE, (x1 - x0) / 3.0);
            b.box(x0, y0, z0, x0 + st, y1, z1);
            b.box(x1 - st, y0, z0, x1, y1, z1);
            b.box(x0 + st, y1 - RAIL_TOP, z0, x1 - st, y1, z1);
            b.box(x0 + st, y0, z0, x1 - st, y0 + RAIL_BOTTOM, z1);
        });
    }

    private static void drawGlass(Box b, DoorRenderState s) {
        double y0 = 0.02 + RAIL_BOTTOM;
        double y1 = s.height - HEADER - RAIL_TOP;
        s.type.layout(s.width, s.mirrored, s.eased, (x0, x1, track) -> {
            double zc = s.type.railZ(track);
            double st = Math.min(STILE, (x1 - x0) / 3.0);
            b.box(x0 + st, y0, zc - GLASS_T, x1 - st, y1, zc + GLASS_T);
        });
    }

    private static void drawSensorHousings(Box b, DoorRenderState s) {
        double cx = s.width / 2.0;
        double hw = Math.min(0.22, s.width * 0.4);
        double top = s.height - 0.06;
        b.box(cx - hw, top - 0.15, 0.70, cx + hw, top, 0.77);  // front
        b.box(cx - hw, top - 0.15, 0.23, cx + hw, top, 0.30);  // back
    }

    private static void drawSensorLights(Box b, DoorRenderState s) {
        double cx = s.width / 2.0;
        double top = s.height - 0.06;
        double lw = 0.045;
        b.box(cx - lw, top - 0.11, 0.77, cx + lw, top - 0.06, 0.775);
        b.box(cx - lw, top - 0.11, 0.225, cx + lw, top - 0.06, 0.23);
    }

    // ------------------------------------------------------------------ box emitter
    /** Emits a door-space box as six world-axis quads using the full texture on every face. */
    private static final class Box {
        private final PoseStack.Pose pose;
        private final VertexConsumer vc;
        private final int light;
        private final Direction facing;

        Box(PoseStack.Pose pose, VertexConsumer vc, int light, Direction facing) {
            this.pose = pose;
            this.vc = vc;
            this.light = light;
            this.facing = facing;
        }

        void box(double x0, double y0, double z0, double x1, double y1, double z1) {
            if (x1 <= x0 || y1 <= y0 || z1 <= z0) {
                return;
            }
            AABB a = DoorGeometry.box(facing, x0, y0, z0, x1, y1, z1);
            float ax = (float) a.minX, ay = (float) a.minY, az = (float) a.minZ;
            float bx = (float) a.maxX, by = (float) a.maxY, bz = (float) a.maxZ;
            quad(ax, by, az, ax, by, bz, bx, by, bz, bx, by, az, 0, 1, 0);   // up
            quad(ax, ay, bz, ax, ay, az, bx, ay, az, bx, ay, bz, 0, -1, 0);  // down
            quad(ax, ay, az, ax, by, az, bx, by, az, bx, ay, az, 0, 0, -1);  // north
            quad(bx, ay, bz, bx, by, bz, ax, by, bz, ax, ay, bz, 0, 0, 1);   // south
            quad(ax, ay, bz, ax, by, bz, ax, by, az, ax, ay, az, -1, 0, 0);  // west
            quad(bx, ay, az, bx, by, az, bx, by, bz, bx, ay, bz, 1, 0, 0);   // east
        }

        private void quad(float x1, float y1, float z1, float x2, float y2, float z2,
                          float x3, float y3, float z3, float x4, float y4, float z4,
                          float nx, float ny, float nz) {
            vertex(x1, y1, z1, 0, 1, nx, ny, nz);
            vertex(x2, y2, z2, 0, 0, nx, ny, nz);
            vertex(x3, y3, z3, 1, 0, nx, ny, nz);
            vertex(x4, y4, z4, 1, 1, nx, ny, nz);
        }

        private void vertex(float x, float y, float z, float u, float v, float nx, float ny, float nz) {
            vc.addVertex(pose, x, y, z)
                    .setColor(255, 255, 255, 255)
                    .setUv(u, v)
                    .setOverlay(OverlayTexture.NO_OVERLAY)
                    .setLight(light)
                    .setNormal(pose, nx, ny, nz);
        }
    }
}
