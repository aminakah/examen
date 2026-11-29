package com.groupeisi.tprest.dto;

import com.groupeisi.tprest.validation.MaxScale;
import com.groupeisi.tprest.validation.Normalizer;
import io.swagger.v3.oas.annotations.media.Schema;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

import static com.groupeisi.tprest.dto.ValidationMessages.*;

/** Création et modification d'un produit (description facultative, absente ou null). */
@Schema(description = "Données d'un produit")
public record ProductRequest(
        @Schema(example = "Clavier", minLength = 2, maxLength = 100)
        @NotBlank(message = NAME_REQUIRED) @Size(min = 2, max = 100, message = NAME_SIZE)
        String name,

        @Schema(example = "Clavier mécanique AZERTY", maxLength = 1000, nullable = true)
        @Size(max = 1000, message = DESCRIPTION_SIZE)
        String description,

        @Schema(example = "12.34", type = "number", minimum = "0.01")
        @NotNull(message = PRICE_REQUIRED)
        @DecimalMin(value = "0", inclusive = false, message = PRICE_POSITIVE)
        @DecimalMax(value = "9999999999.99", message = PRICE_MAX)
        @MaxScale(value = 2, message = PRICE_SCALE)
        BigDecimal price) {

    public ProductRequest {
        name = Normalizer.strip(name);
        // description non modifiée et jamais tronquée
    }
}
