package objectdata;

import transforms.Point3D;
import java.util.List;

public class Axis extends Solid {
    public Axis(double x, double y, double z) {
        super(
                List.of(
                        new Point3D(0, 0, 0),
                        new Point3D(x, y, z)
                ),
                List.of(0, 1)
        );
    }
}