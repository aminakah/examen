package com.groupeisi.tprest.security;

import com.groupeisi.tprest.entity.Role;

/** Principal placé dans le SecurityContext (sans mot de passe ni hachage). */
public record AuthenticatedUser(Long id, String email, Role role) {
}
