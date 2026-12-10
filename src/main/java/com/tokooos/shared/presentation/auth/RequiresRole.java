package com.tokooos.shared.presentation.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field only a named staff role may use.
 *
 * <p>
 * A role rather than a capability here on purpose: this is the staff side of
 * the product, where the question really is which job somebody does. Inside
 * a slice, a decision about what may be done asks about a capability.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresRole {

    /**
     * Names the role, without the prefix the framework adds.
     *
     * @return the role a caller must hold
     */
    String value();
}
