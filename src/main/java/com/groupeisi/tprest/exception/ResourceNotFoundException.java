package com.groupeisi.tprest.exception;

/** 404 : ressource absente pour un appelant autorisé. */
public class ResourceNotFoundException extends RuntimeException {
    public ResourceNotFoundException(String resource, Long id) {
        super(resource + " introuvable (id=" + id + ")");
    }
}
