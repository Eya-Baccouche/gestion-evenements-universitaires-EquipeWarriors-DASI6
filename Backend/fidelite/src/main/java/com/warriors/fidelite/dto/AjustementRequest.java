package com.warriors.fidelite.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/** Ajustement manuel : points positif (ajout) ou negatif (retrait), jamais 0. */
public record AjustementRequest(
        @NotNull @Min(-100000) @Max(100000) Integer points,
        @NotBlank String motif) {
}
