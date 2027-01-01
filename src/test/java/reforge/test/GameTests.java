package reforge.test;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.stream.Stream;

import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import reforge.Reforge;

/** Tells the game about every method marked with GameTest. */
@EventBusSubscriber(modid = Reforge.MOD_ID)
public class GameTests {
    private static void forEach(BiConsumer<Identifier, Method> action) {
        Stream.of(ArmorAndVoidTests.class, MachineTests.class, ToolTests.class).flatMap(type -> Stream.of(type.getDeclaredMethods()))
                .filter(method -> method.isAnnotationPresent(GameTest.class))
                .forEach(method -> action.accept(id(method.getName()), method));
    }

    private static Identifier id(String name) {
        return Identifier.fromNamespaceAndPath(Reforge.MOD_ID, name.toLowerCase(Locale.ROOT));
    }

    @SubscribeEvent
    public static void registerMethods(RegisterEvent event) {
        event.register(Registries.TEST_FUNCTION, functions -> forEach((id, method) -> functions.register(id, run(method))));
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

    @SubscribeEvent
    public static void registerTests(RegisterGameTestsEvent event) {
        Map<String, Holder<TestEnvironmentDefinition<?>>> batches = new HashMap<>();
        forEach((id, method) -> {
            GameTest test = method.getAnnotation(GameTest.class);
            Holder<TestEnvironmentDefinition<?>> batch = batches.computeIfAbsent(test.batch(), name -> event.registerEnvironment(id(name)));
            event.registerTest(id, new FunctionGameTestInstance(ResourceKey.create(Registries.TEST_FUNCTION, id),
                    new TestData<>(batch, id("empty"), test.timeoutTicks(), 0, true)));
        });
    }
}
