package objectdata;

import transforms.Point3D;
import java.util.ArrayList;
import java.util.List;

public class Torus extends Solid {
    public Torus(double R, double r, int mainSegments, int tubeSegments) {
        super(createVertices(R, r, mainSegments, tubeSegments), createIndices(mainSegments, tubeSegments));
    }

    private static List<Point3D> createVertices(double R, double r, int mainSegments, int tubeSegments) {
        List<Point3D> vertices = new ArrayList<>();
        for (int i = 0; i < mainSegments; i++) {
            double u = 2 * Math.PI * i / mainSegments;
            for (int j = 0; j < tubeSegments; j++) {
                double v = 2 * Math.PI * j / tubeSegments;
                double x = (R + r * Math.cos(v)) * Math.cos(u);
                double y = (R + r * Math.cos(v)) * Math.sin(u);
                double z = r * Math.sin(v);
                vertices.add(new Point3D(x, y, z));
            }
        }
        return vertices;
    }

    private static List<Integer> createIndices(int mainSegments, int tubeSegments) {
        List<Integer> indices = new ArrayList<>();
        for (int i = 0; i < mainSegments; i++) {
            int nextI = (i + 1) % mainSegments;
            for (int j = 0; j < tubeSegments; j++) {
                int nextJ = (j + 1) % tubeSegments;
                int current = i * tubeSegments + j;
                int right = nextI * tubeSegments + j;
                int up = i * tubeSegments + nextJ;

                indices.add(current);
                indices.add(right);
                indices.add(current);
                indices.add(up);
            }
        }
        return indices;
    }
}