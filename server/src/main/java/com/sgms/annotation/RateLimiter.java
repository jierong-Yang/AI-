package com.sgms.annotation;

import java.lang.annotation.*;

@Target(ElementType.METHOD)
@Retention(RetentionPolicy.RUNTIME)
@Documented
public @interface RateLimiter {
    int time() default 60; // time window in seconds
    int count() default 10; // max requests
}
