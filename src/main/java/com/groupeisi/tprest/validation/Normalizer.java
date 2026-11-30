package com.groupeisi.tprest.validation;

import java.util.Locale;

public final class Normalizer {

    private Normalizer() {
    }

    public static String strip(String value) {
        return value == null ? null : value.strip();
    }

    public static String email(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }
}
