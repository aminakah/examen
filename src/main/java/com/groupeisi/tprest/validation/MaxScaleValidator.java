package com.groupeisi.tprest.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.math.BigDecimal;

public class MaxScaleValidator implements ConstraintValidator<MaxScale, BigDecimal> {

    private int max;

    @Override
    public void initialize(MaxScale annotation) {
        this.max = annotation.value();
    }

    @Override
    public boolean isValid(BigDecimal value, ConstraintValidatorContext ctx) {
        return value == null || value.scale() <= max;
    }
}
