package me.simplyran.simplymines.canvas.node;

import me.chubbyduck.canvas.asset.AssetRegistrar;
import me.chubbyduck.canvas.layout.LayoutContext;
import me.chubbyduck.canvas.layout.Rect;
import me.chubbyduck.canvas.layout.Size;
import me.chubbyduck.canvas.node.Node;
import me.chubbyduck.canvas.paint.PaintContext;
import me.chubbyduck.canvas.paint.PlainContext;
import me.simplyran.simplymines.canvas.render.BlockPalette;
import me.simplyran.simplymines.canvas.render.IsoCube;
import me.simplyran.simplymines.canvas.render.VoxelGrid;
import net.kyori.adventure.text.Component;

public final class MineView extends Node {

    private final VoxelGrid grid;
    private final int rotation;
    private final int visibleHeight;

    private MineView() {
        this(new VoxelGrid(1, 1, 1), 0, 0);
    }

    private MineView(VoxelGrid grid, int rotation, int sliced) {
        this.grid = grid;
        this.rotation = rotation & 3;
        this.visibleHeight = Math.max(1, grid.height() - Math.max(0, sliced));
    }

    public static MineView of(VoxelGrid grid, int rotation, int slicedLayers) {
        return new MineView(grid, rotation, slicedLayers);
    }

    @Override
    protected void register(AssetRegistrar assets) {
        BlockPalette palette = BlockPalette.get();
        for (int i = 0; i < palette.size(); i++) {
            int rgb = palette.color(i);
            assets.registerImage(IsoCube.key(i), IsoCube.paint(rgb));
        }
    }

    @Override
    protected Size measure(LayoutContext context) {
        return Size.of(IsoCube.screenWidth(grid.width(), grid.depth()),
                IsoCube.screenHeight(grid.width(), grid.depth(), grid.height()));
    }

    @Override
    protected void paint(PaintContext context) {
        Rect rect = context.rect();
        int width = grid.rotatedWidth(rotation);
        int depth = grid.rotatedDepth(rotation);
        int baseY = rect.y() + (grid.height() - visibleHeight) * IsoCube.LAYER;
        int maxSum = width + depth + visibleHeight - 3;
        for (int sum = 0; sum <= maxSum; sum++) {
            for (int y = 0; y < visibleHeight && y <= sum; y++) {
                for (int x = Math.max(0, sum - y - depth + 1); x < width && x <= sum - y; x++) {
                    int z = sum - y - x;
                    int cell = cell(x, y, z);
                    if (cell == VoxelGrid.EMPTY || hidden(x, y, z, width, depth)) continue;
                    context.sprite(IsoCube.sprite(cell - 1),
                            rect.x() + IsoCube.screenX(x, z, depth),
                            baseY + IsoCube.screenY(x, y, z, visibleHeight));
                }
            }
        }
    }

    @Override
    protected void plain(PlainContext context) {
        context.text(Component.text(grid.width() + "x" + grid.height() + "x" + grid.depth()
                + " - " + grid.solidCount() + " solid"));
    }

    private int cell(int x, int y, int z) {
        return y >= visibleHeight ? VoxelGrid.EMPTY : grid.getRotated(rotation, x, y, z);
    }

    private boolean hidden(int x, int y, int z, int width, int depth) {
        return x + 1 < width && z + 1 < depth
                && cell(x + 1, y, z) != VoxelGrid.EMPTY
                && cell(x, y, z + 1) != VoxelGrid.EMPTY
                && cell(x, y + 1, z) != VoxelGrid.EMPTY;
    }
}
