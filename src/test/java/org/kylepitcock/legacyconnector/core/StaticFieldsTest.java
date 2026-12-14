package org.kylepitcock.legacyconnector.core;

import static org.junit.jupiter.api.Assertions.assertSame;

import java.lang.reflect.Field;
import org.junit.jupiter.api.Test;

class StaticFieldsTest {
    private static final class Holder {
        private static final Object VALUE = null;
    }

    @Test
    void writesFinalStaticFieldsWithoutUnsafeClassInitializationApi() throws Exception {
        Object value = new Object();
        Field field = Holder.class.getDeclaredField("VALUE");

        StaticFields.set(field, value);

        assertSame(value, Holder.VALUE);
    }
}
