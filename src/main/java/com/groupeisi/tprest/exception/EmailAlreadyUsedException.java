package com.groupeisi.tprest.exception;

/** 409 : email normalisé déjà attribué à un autre compte. */
public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException() {
        super("Cet email est déjà utilisé");
    }
}
