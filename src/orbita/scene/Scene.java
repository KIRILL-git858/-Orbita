package orbita.scene;

public interface Scene {
    void update(double dt);

    void render();

    default void dispose() {
    }
}
