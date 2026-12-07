package fr.ynov.catalogue.dto;

import fr.ynov.catalogue.model.StatutProduit;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

public record ProduitRequest(
        @NotBlank @Size(max = 120) String nom,
        @NotBlank @Size(max = 40) @Pattern(regexp = "[A-Z0-9-]+", message = "majuscules, chiffres et tirets uniquement")
        String reference,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal prixVente,
        @NotNull @DecimalMin("0.00") @Digits(integer = 8, fraction = 2) BigDecimal prixAchat,
        @PositiveOrZero @Max(1_000_000) int stock,
        @NotBlank @Size(max = 60) String categorie,
        @NotNull StatutProduit statut) {
}
