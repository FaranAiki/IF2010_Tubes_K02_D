package nabla.ui.cli;

import nabla.controller.CLIController;
import nabla.controller.IController;
import nabla.game.Game;
import nabla.ui.IMixer;
import nabla.ui.IRenderer;
import nabla.ui.NoOpMixer;
import nabla.ui.UIFactory;

/**
 * Concrete Factory untuk UI CLI (Console).
 * <p>
 * <b>Design Pattern Abstract Factory Pattern</b> Membuat family produk CLI:
 * ConsoleRenderer, CLIController, dan NoOpMixer.
 */
public class CLIFactory implements UIFactory {
    @Override
    public IRenderer createRenderer(Game game) {
        return new ConsoleRenderer(game);
    }

    @Override
    public IController createController(Game game) {
        return new CLIController(game);
    }

    @Override
    public IMixer createMixer(Game game) {
        return new NoOpMixer();
    }

    @Override
    public String getModeName() {
        return "cli";
    }
}