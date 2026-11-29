package com.groupeisi.tprest.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.Documented;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Nombre maximal de décimales d'un BigDecimal, sans arrondi ni suppression des zéros :
 * 1.230 a 3 décimales et est donc refusé avec value = 2.
 */
@Documented
@Constraint(validatedBy = MaxScaleValidator.class)
@Target({ElementType.FIELD, ElementType.METHOD, ElementType.PARAMETER, ElementType.RECORD_COMPONENT})
@Retention(RetentionPolicy.RUNTIME)
public @interface MaxScale {

    int value();

    String message() default "Au plus {value} chiffres après la virgule";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
