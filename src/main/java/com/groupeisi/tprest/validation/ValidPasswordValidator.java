package com.groupeisi.tprest.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.nio.charset.StandardCharsets;

public class ValidPasswordValidator implements ConstraintValidator<ValidPassword, String> {

    /** BCrypt ne prend en compte que 72 octets : au-delà, Spring Security refuse de hacher. */
    private static final int BCRYPT_MAX_BYTES = 72;

    @Override
    public boolean isValid(String value, ConstraintValidatorContext ctx) {
        if (value == null) {
            return true;
        }
        int codePoints = value.codePointCount(0, value.length());
        String message = null;
        if (codePoints < ValidPassword.MIN) {
            message = "Le mot de passe doit contenir au moins " + ValidPassword.MIN + " caractères";
        } else if (codePoints > ValidPassword.MAX) {
            message = "Le mot de passe doit contenir au plus " + ValidPassword.MAX + " caractères";
        } else if (value.getBytes(StandardCharsets.UTF_8).length > BCRYPT_MAX_BYTES) {
            message = "Le mot de passe dépasse " + BCRYPT_MAX_BYTES + " octets une fois encodé (limite BCrypt)";
        }
        if (message == null) {
            return true;
        }
        ctx.disableDefaultConstraintViolation();
        ctx.buildConstraintViolationWithTemplate(message).addConstraintViolation();
        return false;
    }
}
