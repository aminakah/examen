package com.groupeisi.tprest.validation;

import java.util.Locale;

/** Normalisations appliquées AVANT la validation et le stockage. */
public final class Normalizer {

    private Normalizer() {
    }

    /** Supprime les espaces (Unicode) aux extrémités. null reste null. */
    public static String strip(String value) {
        return value == null ? null : value.strip();
    }

    /** Email : espaces retirés aux extrémités puis minuscules indépendantes de la langue du système. */
    public static String email(String value) {
        return value == null ? null : value.strip().toLowerCase(Locale.ROOT);
    }
}
