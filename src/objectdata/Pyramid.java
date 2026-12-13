package objectdata;

import transforms.Point3D;
import java.util.List;

public class Pyramid extends Solid {
    public Pyramid() {
        super(
                List.of(
                        new Point3D(-1, -1, 0),
                        new Point3D(1, -1, 0),
                        new Point3D(1, 1, 0),
                        new Point3D(-1, 1, 0),
                        new Point3D(0, 0, 2)
                ),
                List.of(
                        0, 1, 1, 2, 2, 3, 3, 0,
                        0, 4, 1, 4, 2, 4, 3, 4
                )
        );
    }
}