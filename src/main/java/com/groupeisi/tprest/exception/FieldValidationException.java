package com.groupeisi.tprest.exception;

import java.util.Map;

/** 400 : erreur de validation détectée dans un service (ex. password fourni à null). */
public class FieldValidationException extends RuntimeException {

    private final Map<String, String> errors;

    public FieldValidationException(String field, String message) {
        super("Données invalides");
        this.errors = Map.of(field, message);
    }

    public Map<String, String> getErrors() {
        return errors;
    }
}
