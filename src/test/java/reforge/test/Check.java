package reforge.test;

import net.minecraft.gametest.framework.GameTestAssertException;

/** Later versions have this in GameTestHelper. */
final class Check {
    private Check() {
    }

    static void that(boolean condition, String failure) {
        if (!condition) {
            throw new GameTestAssertException(failure);
        }
    }
}
