package com.example.MedTech.dto;

import jakarta.validation.constraints.NotBlank;

public record SalaCirurgicaRequest(
        @NotBlank(message = "O nome da sala cirúrgica é obrigatório.") String nome) {
}
