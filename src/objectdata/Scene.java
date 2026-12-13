package objectdata;

import transforms.Mat4;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a scene as a list of 3D objects
 */
public class Scene {

    private final List<SceneObject> sceneObjects;

    public Scene() {
        sceneObjects = List.of();
    }

    public Scene(final List<SceneObject> sceneObjects) {
        this.sceneObjects = List.copyOf(sceneObjects);
    }

    public Scene withObject(final Solid solid, final Mat4 transformation, final int color) {
        final List<SceneObject> newObjectList = new ArrayList<>(sceneObjects);
        newObjectList.add(new SceneObject(solid, transformation, color));
        return new Scene(newObjectList);
    }

    public List<SceneObject> getSceneObjects() {
        return sceneObjects;
    }
}