package nabla.ui.javafx;

import javafx.scene.canvas.GraphicsContext;
import javafx.scene.image.Image;

/** Player appearance shared by the live preview, main menu and game. */
final class PlayerOutfit {
    enum Character {
        DIPPER("DIPPER", "deeper"), MABEL("MABEL", "characters/mabel"),
        STANLEY("STANLEY", "characters/stanley");

        final String label;
        final String folder;

        Character(String label, String folder) {
            this.label = label;
            this.folder = folder;
        }

        @Override public String toString() { return label; }

        boolean supportsGoggles() { return this == DIPPER; }
    }

    private Character character = Character.DIPPER;
    private boolean goggles;

    void setCharacter(Character character) {
        this.character = character;
    }

    void setGoggles(boolean goggles) {
        this.goggles = goggles;
    }

    void draw(GraphicsContext g, String animation, int index, double x, double y, double size) {
        Image base = SpriteBank.frame(character.folder + "/" + animation, index);
        if (base == null || base.isError()) base = SpriteBank.frame("deeper/" + animation, index);
        if (base != null) g.drawImage(base, x, y, size, size);
        if (goggles && character.supportsGoggles()) {
            Image layer = SpriteBank.frame("outfits/equipment_layers/goggles/" + animation, index);
            if (layer != null && !layer.isError()) g.drawImage(layer, x, y, size, size);
        }
    }
}
