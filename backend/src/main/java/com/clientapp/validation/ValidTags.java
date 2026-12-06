package com.clientapp.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/** Up to 20 tags, each 1-40 characters of letters, numbers, spaces, '-' or '_'. */
@Target({ElementType.FIELD, ElementType.RECORD_COMPONENT, ElementType.PARAMETER})
@Retention(RetentionPolicy.RUNTIME)
@Constraint(validatedBy = ValidTagsValidator.class)
public @interface ValidTags {
    String message() default "up to 20 tags; each 1-40 letters, numbers, spaces, '-' or '_'";
    Class<?>[] groups() default {};
    Class<? extends Payload>[] payload() default {};
}
