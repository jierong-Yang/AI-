package com.sgms.annotation;

import java.lang.annotation.*;

/**
 * Audit Log Annotation
 */
@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface Log {
    /**
     * Operation description
     */
    String operation() default "";
}
