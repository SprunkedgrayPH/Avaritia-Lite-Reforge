package reforge;

import java.util.function.Supplier;

import net.minecraft.resources.ResourceLocation;

/** Something the mod adds to the game. It can only be used once the mod has started. */
public final class Registered<T> implements Supplier<T> {
    private final ResourceLocation id;
    private final Supplier<? extends T> supplier;
    private T value;

    Registered(ResourceLocation id, Supplier<? extends T> supplier) {
        this.id = id;
        this.supplier = supplier;
    }

    T make() {
        value = supplier.get();
        return value;
    }

    public ResourceLocation getId() {
        return id;
    }

    @Override
    public T get() {
        if (value == null) {
            throw new IllegalStateException(id + " is not registered yet");
        }
        return value;
    }
}
