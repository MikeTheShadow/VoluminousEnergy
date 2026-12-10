package com.veteam.voluminousenergy.client.renderers.fluid;

import net.minecraft.client.Minecraft;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.FluidModel;
import net.minecraft.client.renderer.block.FluidRenderer;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.LightCoordsUtil;
import net.minecraft.util.Mth;
import net.minecraft.world.level.CardinalLighting;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;
import net.neoforged.neoforge.client.fluid.CustomFluidRenderer;
import org.joml.Vector3f;

/**
 * A vertical mirror of vanilla's {@link FluidRenderer#tesselate}, for fluids that pool
 * upward against a ceiling instead of downward on a floor. The cap and the free surface swap
 * ends of the block: heights go through {@link #flipY} and quad winding is reversed.
 */
public class GaseousFluidRenderer implements CustomFluidRenderer {

    private static float flipY(float height) {
        return 1.0F - height;
    }

    @Override
    public boolean renderFluid(FluidRenderer fluidRenderer, FluidState fluidState, BlockAndTintGetter level, BlockPos pos, FluidRenderer.Output output, BlockState blockState) {
        FluidModel model = Minecraft.getInstance().getModelManager().getFluidStateModelSet().get(fluidState);
        TextureAtlasSprite stillSprite = model.stillMaterial().sprite();
        TextureAtlasSprite flowingSprite = model.flowingMaterial().sprite();
        TextureAtlasSprite overlaySprite = model.overlayMaterial() != null ? model.overlayMaterial().sprite() : null;
        int tint = model.fluidTintSource() != null ? model.fluidTintSource().colorInWorld(fluidState, blockState, level, pos) : -1;

        BlockState aboveState = level.getBlockState(pos.above());
        BlockState belowState = level.getBlockState(pos.below());
        BlockState northState = level.getBlockState(pos.north());
        FluidState northFluid = northState.getFluidState();
        BlockState southState = level.getBlockState(pos.south());
        FluidState southFluid = southState.getFluidState();
        BlockState westState = level.getBlockState(pos.west());
        FluidState westFluid = westState.getFluidState();
        BlockState eastState = level.getBlockState(pos.east());
        FluidState eastFluid = eastState.getFluidState();

        boolean renderSurfaceFace = !isNeighborStateHidingOverlay(fluidState, belowState, Direction.UP);
        boolean renderCapFace = FluidRenderer.shouldRenderFace(fluidState, blockState, Direction.UP, aboveState);
        boolean renderNorth = FluidRenderer.shouldRenderFace(fluidState, blockState, Direction.NORTH, northState);
        boolean renderSouth = FluidRenderer.shouldRenderFace(fluidState, blockState, Direction.SOUTH, southState);
        boolean renderWest = FluidRenderer.shouldRenderFace(fluidState, blockState, Direction.WEST, westState);
        boolean renderEast = FluidRenderer.shouldRenderFace(fluidState, blockState, Direction.EAST, eastState);

        if (!(renderSurfaceFace || renderCapFace || renderEast || renderWest || renderNorth || renderSouth)) {
            renderCapFace = true;
        }

        CardinalLighting cardinalLighting = level.cardinalLighting();

        Fluid fluid = fluidState.getType();
        float ownHeight = getHeight(level, fluid, pos, blockState, fluidState);
        float heightNE;
        float heightNW;
        float heightSE;
        float heightSW;
        if (ownHeight >= 1.0F) {
            heightNE = 1.0F;
            heightNW = 1.0F;
            heightSE = 1.0F;
            heightSW = 1.0F;
        } else {
            float northHeight = getHeight(level, fluid, pos.north(), northState, northFluid);
            float southHeight = getHeight(level, fluid, pos.south(), southState, southFluid);
            float eastHeight = getHeight(level, fluid, pos.east(), eastState, eastFluid);
            float westHeight = getHeight(level, fluid, pos.west(), westState, westFluid);
            heightNE = calculateAverageHeight(level, fluid, ownHeight, northHeight, eastHeight, pos.north().east());
            heightNW = calculateAverageHeight(level, fluid, ownHeight, northHeight, westHeight, pos.north().west());
            heightSE = calculateAverageHeight(level, fluid, ownHeight, southHeight, eastHeight, pos.south().east());
            heightSW = calculateAverageHeight(level, fluid, ownHeight, southHeight, westHeight, pos.south().west());
        }

        QuadSink quads = new QuadSink(output, model.layer(), pos.getX() & 15, pos.getY() & 15, pos.getZ() & 15, tint);
        float capEdge = renderCapFace ? 0.001F : 0.0F;

        if (renderSurfaceFace && !isFaceOccludedByNeighbor(Direction.DOWN, Math.min(Math.min(heightNW, heightSW), Math.min(heightSE, heightNE)), belowState)) {
            Vec3 flow = fluidState.getFlow(level, pos);
            float u0;
            float u1;
            float u2;
            float u3;
            float v0;
            float v1;
            float v2;
            float v3;
            if (flow.x == 0.0 && flow.z == 0.0) {
                u0 = stillSprite.getU0();
                v0 = stillSprite.getV0();
                u1 = u0;
                v1 = stillSprite.getV1();
                u2 = stillSprite.getU1();
                v2 = v1;
                u3 = u2;
                v3 = v0;
            } else {
                float angle = (float) Mth.atan2(flow.z, flow.x) - (float) (Math.PI / 2);
                float sin = Mth.sin(angle) * 0.25F;
                float cos = Mth.cos(angle) * 0.25F;
                u0 = flowingSprite.getU(0.5F - cos - sin);
                v0 = flowingSprite.getV(0.5F - cos + sin);
                u1 = flowingSprite.getU(0.5F - cos + sin);
                v1 = flowingSprite.getV(0.5F + cos + sin);
                u2 = flowingSprite.getU(0.5F + cos + sin);
                v2 = flowingSprite.getV(0.5F + cos - sin);
                u3 = flowingSprite.getU(0.5F + cos - sin);
                v3 = flowingSprite.getV(0.5F - cos - sin);
            }

            int light = getLightCoords(level, pos.below());
            float shade = cardinalLighting.down();
            Corner northWest = new Corner(0.0F, flipY(heightNW), 0.0F, u0, v0);
            Corner northEast = new Corner(1.0F, flipY(heightNE), 0.0F, u3, v3);
            Corner southEast = new Corner(1.0F, flipY(heightSE), 1.0F, u2, v2);
            Corner southWest = new Corner(0.0F, flipY(heightSW), 1.0F, u1, v1);

            quads.put(Direction.DOWN, shade, light, northWest, northEast, southEast, southWest);
            if (fluidState.shouldRenderBackwardUpFace(level, pos.below())) {
                quads.put(Direction.UP, shade, light, northWest, southWest, southEast, northEast);
            }
        }

        if (renderCapFace) {
            float u0 = stillSprite.getU0();
            float u1 = stillSprite.getU1();
            float v0 = stillSprite.getV0();
            float v1 = stillSprite.getV1();
            int light = getLightCoords(level, pos);
            quads.put(Direction.UP, cardinalLighting.up(), light,
                    new Corner(1.0F, flipY(capEdge), 1.0F, u1, v1),
                    new Corner(1.0F, flipY(capEdge), 0.0F, u1, v0),
                    new Corner(0.0F, flipY(capEdge), 0.0F, u0, v0),
                    new Corner(0.0F, flipY(capEdge), 1.0F, u0, v1));
        }

        int sideLight = getLightCoords(level, pos);

        for (Direction direction : Direction.Plane.HORIZONTAL) {
            float surfaceNear;
            float surfaceFar;
            float xNear;
            float xFar;
            float zNear;
            float zFar;
            boolean renderSide;
            BlockState neighborState;
            switch (direction) {
                case NORTH -> {
                    surfaceNear = heightNW;
                    surfaceFar = heightNE;
                    xNear = 0.0F;
                    xFar = 1.0F;
                    zNear = 0.001F;
                    zFar = 0.001F;
                    renderSide = renderNorth;
                    neighborState = northState;
                }
                case SOUTH -> {
                    surfaceNear = heightSE;
                    surfaceFar = heightSW;
                    xNear = 1.0F;
                    xFar = 0.0F;
                    zNear = 1.0F - 0.001F;
                    zFar = 1.0F - 0.001F;
                    renderSide = renderSouth;
                    neighborState = southState;
                }
                case WEST -> {
                    surfaceNear = heightSW;
                    surfaceFar = heightNW;
                    xNear = 0.001F;
                    xFar = 0.001F;
                    zNear = 1.0F;
                    zFar = 0.0F;
                    renderSide = renderWest;
                    neighborState = westState;
                }
                default -> {
                    surfaceNear = heightNE;
                    surfaceFar = heightSE;
                    xNear = 1.0F - 0.001F;
                    xFar = 1.0F - 0.001F;
                    zNear = 0.0F;
                    zFar = 1.0F;
                    renderSide = renderEast;
                    neighborState = eastState;
                }
            }

            if (renderSide && !isFaceOccludedByNeighbor(direction, Math.max(surfaceNear, surfaceFar), neighborState)) {
                BlockPos neighborPos = pos.relative(direction);
                boolean isOverlay = overlaySprite != null && neighborState.shouldDisplayFluidOverlay(level, neighborPos, fluidState);
                TextureAtlasSprite sideSprite = isOverlay ? overlaySprite : flowingSprite;

                float u0 = sideSprite.getU(0.0F);
                float u1 = sideSprite.getU(0.5F);
                float vNear = sideSprite.getV((1.0F - surfaceNear) * 0.5F);
                float vFar = sideSprite.getV((1.0F - surfaceFar) * 0.5F);
                float vCap = sideSprite.getV(0.5F);
                float axisShade = direction.getAxis() == Direction.Axis.Z ? cardinalLighting.north() : cardinalLighting.west();
                float shade = cardinalLighting.up() * axisShade;
                Corner capNear = new Corner(xNear, 1.0F, zNear, u0, vCap);
                Corner capFar = new Corner(xFar, 1.0F, zFar, u1, vCap);
                Corner surfaceCornerFar = new Corner(xFar, flipY(surfaceFar), zFar, u1, vFar);
                Corner surfaceCornerNear = new Corner(xNear, flipY(surfaceNear), zNear, u0, vNear);

                quads.put(direction, shade, sideLight, capNear, capFar, surfaceCornerFar, surfaceCornerNear);
                if (!isOverlay) {
                    quads.put(direction.getOpposite(), shade, sideLight, surfaceCornerNear, surfaceCornerFar, capFar, capNear);
                }
            }
        }
        return true;
    }

    private static float calculateAverageHeight(BlockAndTintGetter level, Fluid fluid, float ownHeight, float northSouthHeight, float eastWestHeight, BlockPos diagonalPos) {
        float diagonalHeight = getHeight(level, fluid, diagonalPos);
        if (ownHeight >= 1.0F || northSouthHeight >= 1.0F || eastWestHeight >= 1.0F || diagonalHeight >= 1.0F) {
            return 1.0F;
        }

        float[] weighted = new float[2];
        if (eastWestHeight > 0.0F || northSouthHeight > 0.0F || diagonalHeight > 0.0F) {
            addWeightedHeight(weighted, diagonalHeight);
        }

        addWeightedHeight(weighted, ownHeight);
        addWeightedHeight(weighted, eastWestHeight);
        addWeightedHeight(weighted, northSouthHeight);
        return weighted[0] / weighted[1];
    }

    private static void addWeightedHeight(float[] output, float height) {
        if (height >= 0.8F) {
            output[0] += height * 10.0F;
            output[1] += 10.0F;
        } else if (height >= 0.0F) {
            output[0] += height;
            output[1]++;
        }
    }

    private static float getHeight(BlockAndTintGetter level, Fluid fluid, BlockPos pos) {
        BlockState blockState = level.getBlockState(pos);
        return getHeight(level, fluid, pos, blockState, blockState.getFluidState());
    }

    private static float getHeight(BlockAndTintGetter level, Fluid fluid, BlockPos pos, BlockState blockState, FluidState fluidState) {
        if (!fluidState.is(fluid)) {
            return blockState.isSolid() ? -1.0F : 0.0F;
        }
        BlockState belowState = level.getBlockState(pos.below());
        return belowState.getFluidState().is(fluid) ? 1.0F : fluidState.getOwnHeight();
    }

    private static boolean isNeighborStateHidingOverlay(FluidState selfState, BlockState otherState, Direction neighborFace) {
        return otherState.shouldHideAdjacentFluidFace(neighborFace, selfState);
    }

    private static boolean isFaceOccludedByNeighbor(Direction face, float height, BlockState neighborState) {
        VoxelShape occluder = neighborState.getFaceOcclusionShape(face.getOpposite());
        if (occluder == Shapes.empty()) {
            return false;
        }
        if (occluder == Shapes.block()) {
            return face != Direction.DOWN || height == 1.0F;
        }
        VoxelShape shape = Shapes.box(0.0, flipY(height), 0.0, 1.0, 1.0, 1.0);
        return Shapes.blockOccludes(shape, occluder, face);
    }

    private static int getLightCoords(BlockAndTintGetter level, BlockPos pos) {
        return LightCoordsUtil.max(LightCoordsUtil.getLightCoords(level, pos), LightCoordsUtil.getLightCoords(level, pos.above()));
    }

    private record Corner(float x, float y, float z, float u, float v) {
        private Vector3f position() {
            return new Vector3f(x, y, z);
        }

        private long uv() {
            return UVPair.pack(u, v);
        }
    }

    /**
     * Where one block's quads go. Corners are relative to the block, and the shade of a face is its
     * brightness while the tint stays the same for every face.
     */
    private record QuadSink(FluidRenderer.Output output, ChunkSectionLayer layer, float x, float y, float z, int tint) {
        private void put(Direction face, float shade, int light, Corner first, Corner second, Corner third, Corner fourth) {
            BakedQuad quad = new BakedQuad(first.position(), second.position(), third.position(), fourth.position(),
                    first.uv(), second.uv(), third.uv(), fourth.uv(), face, null);
            output.put(layer, x, y, z, quad, tint, Math.round(shade * 255.0F) & 0xFF, light);
        }
    }
}
