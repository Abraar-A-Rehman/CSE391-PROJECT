package com.clientapp.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;
import java.util.Collection;
import java.util.regex.Pattern;

public class ValidTagsValidator implements ConstraintValidator<ValidTags, Collection<String>> {

    private static final Pattern TAG = Pattern.compile("^[\\p{L}\\p{N} _-]{1,40}$");

    @Override
    public boolean isValid(Collection<String> tags, ConstraintValidatorContext context) {
        if (tags == null) {
            return true;
        }
        return tags.size() <= 20 && tags.stream().allMatch(t -> t != null && TAG.matcher(t.trim()).matches());
    }
}
