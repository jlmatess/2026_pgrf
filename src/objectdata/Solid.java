package objectdata;

import transforms.Point3D;

import java.util.List;

public class Solid {

    private final List<Point3D> vertices;
    private final List<Integer> indices;

    public Solid(final List<Point3D> vertices, final List<Integer> indices) {
        this.vertices = vertices;
        this.indices = indices;
    }

    public List<Point3D> getVertices() {
        return vertices;
    }

    public List<Integer> getIndices() {
        return indices;
    }
}