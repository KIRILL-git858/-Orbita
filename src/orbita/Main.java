package orbita;

import java.nio.file.Files;
import java.nio.file.Path;

public final class Main {
    public static void main(String[] args) {
        String screenshot = null;
        String scene = null;
        int width = 1600;
        int height = 900;
        boolean visible = true;
        boolean selftest = false;

        for (int i = 0; i < args.length; i++) {
            switch (args[i]) {
                case "--screenshot" -> {
                    if (i + 1 < args.length) screenshot = args[++i];
                }
                case "--scene" -> {
                    if (i + 1 < args.length) scene = args[++i];
                }
                case "--width" -> {
                    if (i + 1 < args.length) width = Integer.parseInt(args[++i]);
                }
                case "--height" -> {
                    if (i + 1 < args.length) height = Integer.parseInt(args[++i]);
                }
                case "--visible" -> visible = true;
                case "--hidden" -> visible = false;
                case "--selftest" -> selftest = true;
                default -> {
                }
            }
        }

        if (selftest) {
            SelfTest.run();
            return;
        }

        if (screenshot != null) {
            visible = false;
            try {
                Path parent = Path.of(screenshot).toAbsolutePath().getParent();
                if (parent != null) Files.createDirectories(parent);
            } catch (Exception ignored) {
            }
        }

        Game game = new Game(width, height, visible, screenshot != null, screenshot, scene);
        game.run();
    }
}
