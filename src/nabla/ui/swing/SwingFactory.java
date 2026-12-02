package nabla.ui.swing;

import nabla.controller.SwingController;
import nabla.controller.IController;
import nabla.game.Game;
import nabla.ui.IMixer;
import nabla.ui.IRenderer;
import nabla.ui.NoOpMixer;
import nabla.ui.UIFactory;

/**
 * Concrete Factory untuk UI Swing.
 * <p>
 * <b>Design Pattern Abstract Factory Pattern</b> Membuat family produk Swing:
 * SwingRenderer, SwingController, dan NoOpMixer.
 */
public class SwingFactory implements UIFactory {
    @Override
    public IRenderer createRenderer(Game game) {
        return new SwingRenderer(game);
    }

    @Override
    public IController createController(Game game) {
        return new SwingController(game);
    }

    @Override
    public IMixer createMixer(Game game) {
        return new NoOpMixer();
    }

    @Override
    public String getModeName() {
        return "swing";
    }
}