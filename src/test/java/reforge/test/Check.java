package reforge.test;

final class Check {
    private Check() {
    }

    static void that(boolean condition, String failure) {
        if (!condition) {
            throw new AssertionError(failure);
        }
    }
}
