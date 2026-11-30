package com.groupeisi.tprest.exception;

public class EmailAlreadyUsedException extends RuntimeException {
    public EmailAlreadyUsedException() {
        super("Cet email est déjà utilisé");
    }
}
