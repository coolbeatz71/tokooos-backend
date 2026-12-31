package com.tokooos.shared.presentation.auth;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Marks a field any member may use and a visitor may not.
 *
 * <p>
 * The absence of a level means anonymous, because most of what this product
 * serves is meant to be read by anyone. That makes a forgotten annotation a
 * field that is public rather than one that is broken, which is why the
 * package a use case lives in is the first line and this is the second.
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface RequiresAuthentication {
}
