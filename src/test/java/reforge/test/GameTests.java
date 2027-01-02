package reforge.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.event.registry.DynamicRegistrySetupCallback;
import net.minecraft.core.Holder;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.GameTestInstance;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import reforge.Reforge;

/** Tells the game about every method marked with our GameTest. Fabric has such a mark too, but it does not work with a finished jar. */
public class GameTests implements ModInitializer {
    private static void forEach(BiConsumer<Identifier, Method> action) {
        Stream.of(ArmorAndVoidTests.class, FabricTests.class, MachineTests.class, ToolTests.class).flatMap(type -> Stream.of(type.getDeclaredMethods()))
                .filter(method -> method.isAnnotationPresent(GameTest.class))
                .forEach(method -> action.accept(id(method.getName()), method));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name.toLowerCase(Locale.ROOT));
    }

    @Override
    public void onInitialize() {
        forEach((id, method) -> Registry.register(BuiltInRegistries.TEST_FUNCTION, id, run(method)));
        DynamicRegistrySetupCallback.EVENT.register(registries -> registries.getOptional(Registries.TEST_INSTANCE).ifPresent(tests ->
                registerTests(tests, registries.getOptional(Registries.TEST_ENVIRONMENT).orElseThrow())));
    }

    private static Consumer<GameTestHelper> run(Method method) {
        return helper -> {
            try {
                method.invoke(null, helper);
            } catch (InvocationTargetException failure) {
                if (failure.getCause() instanceof RuntimeException cause) {
                    throw cause;
                }
                throw new IllegalStateException(failure.getCause());
            } catch (IllegalAccessException failure) {
                throw new IllegalStateException(failure);
            }
        };
    }

    private static void registerTests(Registry<GameTestInstance> tests, Registry<TestEnvironmentDefinition<?>> environments) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        forEach((id, method) -> {
            GameTest test = method.getAnnotation(GameTest.class);
            Holder<TestEnvironmentDefinition<?>> batch = batches.computeIfAbsent(test.batch(), name ->
                    Registry.registerForHolder(environments, id(name), new TestEnvironmentDefinition.AllOf(List.of())));
            Registry.register(tests, id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(batch, id("empty"), test.timeoutTicks(), 0, true)));
        });
    }
}
