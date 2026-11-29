package com.groupeisi.tprest.dto;

/** Messages et expressions communs aux DTO. */
public final class ValidationMessages {

    private ValidationMessages() {
    }

    public static final String NAME_REQUIRED = "Le nom est obligatoire";
    public static final String NAME_SIZE = "Le nom doit contenir entre 2 et 100 caractères (espaces aux extrémités exclus)";
    public static final String EMAIL_REQUIRED = "L'email est obligatoire";
    public static final String EMAIL_FORMAT = "Le format de l'email est invalide";
    public static final String EMAIL_SIZE = "L'email doit contenir au plus 254 caractères";
    /** Exige au moins un point dans le domaine, en plus des règles de @Email. */
    public static final String EMAIL_REGEXP = "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";
    public static final String PASSWORD_REQUIRED = "Le mot de passe est obligatoire";
    public static final String ROLE_REQUIRED = "Le rôle est obligatoire (USER ou ADMIN)";
    public static final String DESCRIPTION_SIZE = "La description doit contenir au plus 1000 caractères";
    public static final String PRICE_REQUIRED = "Le prix est obligatoire";
    public static final String PRICE_POSITIVE = "Le prix doit être strictement positif";
    public static final String PRICE_SCALE = "Le prix doit avoir au plus deux chiffres après la virgule";
    public static final String PRICE_MAX = "Le prix doit être inférieur ou égal à 9999999999.99";
}
