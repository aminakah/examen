package com.groupeisi.tprest.security;

import com.groupeisi.tprest.entity.Role;

public record AuthenticatedUser(Long id, String email, Role role) {
}
