package objectdata;

import transforms.Cubic;
import transforms.Mat4;
import transforms.Point3D;

import java.util.ArrayList;
import java.util.List;

public class CubicCurve extends Solid {
    public CubicCurve(Mat4 baseMat, Point3D p1, Point3D p2, Point3D p3, Point3D p4, int steps) {
        super(createVertices(baseMat, p1, p2, p3, p4, steps), createIndices(steps));
    }

    private static List<Point3D> createVertices(Mat4 baseMat, Point3D p1, Point3D p2, Point3D p3, Point3D p4, int steps) {
        Cubic cubic = new Cubic(baseMat, p1, p2, p3, p4);
        List<Point3D> vertices = new ArrayList<>();
        for (int i = 0; i <= steps; i++) {
            double t = (double) i / steps;
            vertices.add(cubic.compute(t));
        }
        return vertices;
    }

    private static List<Integer> createIndices(int steps) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < steps; i++) {
            indices.add(i);
            indices.add(i + 1);
        }
        return indices;
    }
}