package reforge;

/** What the renderer needs to know to draw a black hole. */
public interface BlackHole {
    float diameter(float partialTick);

    /** How high above the entity's feet the middle is. */
    float centerHeight(float partialTick);

    /** 0 is black, 1 is white. */
    float whiteness(float partialTick);

    default boolean hasEyes() {
        return false;
    }
}
