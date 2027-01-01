package reforge.test;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Marks a method that GameTests runs inside the game. */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
@interface GameTest {
    /** Tests with the same batch run together, and apart from all others. */
    String batch() default "together";

    int timeoutTicks() default 100;
}
