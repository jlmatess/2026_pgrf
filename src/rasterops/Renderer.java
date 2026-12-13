package rasterops;

import objectdata.Scene;
import objectdata.SceneObject;
import rasterdata.Raster;
import transforms.Camera;
import transforms.Mat4;
import transforms.Point3D;
import transforms.Vec2D;

import java.util.List;

/**
 * Renderer of a 3D scene.
 */
public class Renderer {

    public void render(
            final Raster raster,
            final Scene scene,
            final Camera camera,
            final Mat4 projectionMatrix,
            final LineRasterizer lineRasterizer
    ) {
        final Mat4 viewProjection = camera.getViewMatrix().mul(projectionMatrix); // (view * projection)
        for (SceneObject sceneObject : scene.getSceneObjects()) {
            renderObject(
                    raster,
                    sceneObject.solid().getVertices(),
                    sceneObject.solid().getIndices(),
                    sceneObject.transformation().mul(viewProjection), // (model * view * projection)
                    lineRasterizer,
                    sceneObject.color()
            );
        }
    }

    private void renderObject(
            final Raster raster,
            final List<Point3D> vertices,
            final List<Integer> indices,
            final Mat4 transformation,
            final LineRasterizer lineRasterizer,
            final int color
    ) {
        // 1. Transformations (p' = p * model * view * projection)
        final List<Point3D> transformedVertices = vertices.stream()
                .map(v -> v.mul(transformation))
                .toList();

        // 2. Assemble lines
        for (int i = 0; i < indices.size() - 1; i += 2) {
            final Point3D p1 = transformedVertices.get(indices.get(i));
            final Point3D p2 = transformedVertices.get(indices.get(i + 1));
            renderLine(raster, p1, p2, lineRasterizer, color);
        }
    }

    private void renderLine(
            final Raster raster,
            final Point3D p1,
            final Point3D p2,
            final LineRasterizer lineRasterizer,
            final int color
    ) {
        // 3. Clip the line (přísné ořezání)
        if (!clip(p1, p2)) {
            // 4. Dehomogenization
            p1.dehomog().ifPresent(v1 -> p2.dehomog().ifPresent(v2 -> {
                // 5. 2D projection & 6. Transformation to viewport
                final Vec2D v1Viewport = toViewport(raster, v1.ignoreZ());
                final Vec2D v2Viewport = toViewport(raster, v2.ignoreZ());

                // 7. Rasterization
                lineRasterizer.draw(
                        raster,
                        (int) Math.round(v1Viewport.getX()),
                        (int) Math.round(v1Viewport.getY()),
                        (int) Math.round(v2Viewport.getX()),
                        (int) Math.round(v2Viewport.getY()),
                        color
                );
            }));
        }
    }

    private boolean clip(final Point3D p1, final Point3D p2) {
        return isOutside(p1) || isOutside(p2);
    }

    private boolean isOutside(final Point3D p) {
        double x = p.getX();
        double y = p.getY();
        double z = p.getZ();
        double w = p.getW();

        return w <= 0
                || x < -w || x > w
                || y < -w || y > w
                || z < 0 || z > w;
    }

    private Vec2D toViewport(final Raster raster, final Vec2D v) {
        double x = (v.getX() + 1.0) / 2.0 * (raster.getWidth() - 1);
        double y = (1.0 - v.getY()) / 2.0 * (raster.getHeight() - 1);
        return new Vec2D(x, y);
    }
}