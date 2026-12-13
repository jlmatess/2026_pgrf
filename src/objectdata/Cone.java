package objectdata;

import transforms.Point3D;
import java.util.ArrayList;
import java.util.List;

public class Cone extends Solid {
    public Cone(int segments) {
        super(createVertices(segments), createIndices(segments));
    }

    private static List<Point3D> createVertices(int segments) {
        List<Point3D> vertices = new ArrayList<>();
        vertices.add(new Point3D(0, 0, 2));
        for (int i = 0; i < segments; i++) {
            double angle = 2 * Math.PI * i / segments;
            vertices.add(new Point3D(Math.cos(angle), Math.sin(angle), 0));
        }
        return vertices;
    }

    private static List<Integer> createIndices(int segments) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < segments; i++) {
            int current = i + 1;
            int next = (i + 1) % segments + 1;
            indices.add(current);
            indices.add(next);
            indices.add(current);
            indices.add(0);
        }
        return indices;
    }
}