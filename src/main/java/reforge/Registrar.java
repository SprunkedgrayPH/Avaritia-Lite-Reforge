package reforge;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Function;
import java.util.function.Supplier;

import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;

/** A list of things to add to one of the game's registries once the mod starts. */
public final class Registrar<T> {
    private final Registry<T> registry;
    private final List<Registered<? extends T>> entries = new ArrayList<>();

    Registrar(Registry<T> registry) {
        this.registry = registry;
    }

    <I extends T> Registered<I> register(String name, Supplier<? extends I> supplier) {
        return register(name, key -> supplier.get());
    }

    /** For things that have to know their own name when they are made. */
    <I extends T> Registered<I> register(String name, Function<ResourceKey<T>, ? extends I> factory) {
        ResourceLocation id = ResourceLocation.fromNamespaceAndPath(Reforge.MOD_ID, name);
        ResourceKey<T> key = ResourceKey.create(registry.key(), id);
        Registered<I> entry = new Registered<>(id, () -> factory.apply(key));
        entries.add(entry);
        return entry;
    }

    void registerAll() {
        entries.forEach(entry -> Registry.register(registry, entry.getId(), entry.make()));
    }

    @SuppressWarnings("unchecked")
    public List<Registered<T>> getEntries() {
        return (List<Registered<T>>) (List<?>) entries;
    }
}
