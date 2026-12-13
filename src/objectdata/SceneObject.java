package objectdata;

import transforms.Mat4;

public record SceneObject(Solid solid, Mat4 transformation, int color) {
}