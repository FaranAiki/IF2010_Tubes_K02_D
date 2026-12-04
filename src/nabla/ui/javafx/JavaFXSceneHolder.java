package nabla.ui.javafx;

import javafx.scene.Scene;

public final class JavaFXSceneHolder {
    private static volatile Scene scene;

    private JavaFXSceneHolder() {
    }

    public static void setScene(Scene scene) {
        JavaFXSceneHolder.scene = scene;
    }

    public static Scene getScene() {
        return scene;
    }
}
