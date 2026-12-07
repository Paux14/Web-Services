package fr.ynov.catalogue.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Positive;

public record SortieStockRequest(@Positive @Max(10_000) int quantite) {
}
