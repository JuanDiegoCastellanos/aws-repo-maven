/*
 * Compatibility shim for old org.mockito.Matchers removed in newer Mockito versions.
 * Delegates to org.mockito.ArgumentMatchers so existing tests that reference
 * org.mockito.Matchers still compile.
 */
package org.mockito;

import org.mockito.ArgumentMatchers;
import org.mockito.hamcrest.MockitoHamcrest;
import org.hamcrest.Matcher;

public final class Matchers {

    private Matchers() {
    }

    @SuppressWarnings("unchecked")
    public static <T> T any() {
        return (T) ArgumentMatchers.any();
    }

    @SuppressWarnings("unchecked")
    public static <T> T any(Class<T> clazz) {
        return (T) ArgumentMatchers.any(clazz);
    }

    public static <T> T eq(T value) {
        return ArgumentMatchers.eq(value);
    }

    public static <T> T isNull() {
        return ArgumentMatchers.isNull();
    }

    public static <T> T argThat(org.mockito.ArgumentMatcher<T> matcher) {
        return ArgumentMatchers.argThat(matcher);
    }

    @SuppressWarnings("unchecked")
    public static <T> T argThat(Matcher<T> matcher) {
        return (T) MockitoHamcrest.argThat(matcher);
    }

}
