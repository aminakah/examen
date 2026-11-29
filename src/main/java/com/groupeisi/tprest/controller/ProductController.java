package com.groupeisi.tprest.controller;

import com.groupeisi.tprest.config.OpenApiConfig;
import com.groupeisi.tprest.dto.ErrorResponse;
import com.groupeisi.tprest.dto.ProductRequest;
import com.groupeisi.tprest.dto.ProductResponse;
import com.groupeisi.tprest.service.ProductService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/products")
@Tag(name = "Produits", description = "Lecture : USER ou ADMIN. Écriture : ADMIN")
@SecurityRequirement(name = OpenApiConfig.BEARER_AUTH)
@ApiResponse(responseCode = "401", description = "Token absent, invalide ou expiré",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
@ApiResponse(responseCode = "403", description = "Rôle insuffisant",
        content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @Operation(summary = "Lister les produits (USER ou ADMIN)")
    @ApiResponse(responseCode = "200", description = "Liste (éventuellement vide)")
    public List<ProductResponse> findAll() {
        return productService.findAll();
    }

    @GetMapping("/{id}")
    @Operation(summary = "Consulter un produit (USER ou ADMIN)")
    @ApiResponse(responseCode = "200", description = "Produit trouvé")
    @ApiResponse(responseCode = "400", description = "Identifiant mal formé",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse findById(@Parameter(description = "Identifiant du produit", example = "1")
                                    @PathVariable Long id) {
        return productService.findById(id);
    }

    @PostMapping
    @Operation(summary = "Créer un produit (ADMIN)")
    @ApiResponse(responseCode = "201", description = "Produit créé (en-tête Location)")
    @ApiResponse(responseCode = "400", description = "Données invalides",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<ProductResponse> create(@Valid @RequestBody ProductRequest request) {
        ProductResponse created = productService.create(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}").buildAndExpand(created.id()).toUri();
        return ResponseEntity.created(location).body(created);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Modifier un produit (ADMIN)", description = "name et price obligatoires ; description facultative. Ne crée pas de produit absent.")
    @ApiResponse(responseCode = "200", description = "Produit modifié")
    @ApiResponse(responseCode = "400", description = "Données invalides ou identifiant mal formé",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ProductResponse update(@Parameter(description = "Identifiant du produit", example = "1") @PathVariable Long id,
                                  @Valid @RequestBody ProductRequest request) {
        return productService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Supprimer un produit (ADMIN)")
    @ApiResponse(responseCode = "204", description = "Produit supprimé (sans corps)")
    @ApiResponse(responseCode = "400", description = "Identifiant mal formé",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    @ApiResponse(responseCode = "404", description = "Produit inexistant",
            content = @Content(schema = @Schema(implementation = ErrorResponse.class)))
    public ResponseEntity<Void> delete(@Parameter(description = "Identifiant du produit", example = "1")
                                       @PathVariable Long id) {
        productService.delete(id);
        return ResponseEntity.noContent().build();
    }
}
