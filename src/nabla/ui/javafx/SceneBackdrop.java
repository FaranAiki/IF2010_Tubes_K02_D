package nabla.ui.javafx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;
import javafx.scene.layout.Background;
import javafx.scene.layout.BackgroundImage;
import javafx.scene.layout.BackgroundPosition;
import javafx.scene.layout.BackgroundRepeat;
import javafx.scene.layout.BackgroundSize;
import javafx.scene.layout.Region;
import javafx.scene.paint.Color;

/** Backgrounds for the scene and the canvas, separate from gameplay sprites. */
final class SceneBackdrop {
    private static final String DIRECTORY = "background/";
    private static final Color DARK = Color.web("#0f0f1b");

    private SceneBackdrop() {}

    static void apply(Region region, String file) {
        Image image = load(file);
        if (image == null) return;
        BackgroundSize cover = new BackgroundSize(
                BackgroundSize.AUTO, BackgroundSize.AUTO, false, false, false, true);
        region.setBackground(new Background(new BackgroundImage(image,
                BackgroundRepeat.NO_REPEAT, BackgroundRepeat.NO_REPEAT, BackgroundPosition.CENTER, cover)));
    }

    static void draw(GraphicsContext g, Image image, double w, double h) {
        if (image != null) {
            double scale = Math.max(w / image.getWidth(), h / image.getHeight());
            double width = image.getWidth() * scale;
            double height = image.getHeight() * scale;
            g.drawImage(image, (w - width) / 2, (h - height) / 2, width, height);
            g.setFill(Color.rgb(15, 15, 27, 0.37));
        } else {
            g.setFill(DARK);
        }
        g.fillRect(0, 0, w, h);
    }

    static Image load(String file) {
        Image image = SpriteBank.image(DIRECTORY + file + ".png");
        return image == null || image.isError() ? null : image;
    }
}
