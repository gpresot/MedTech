package com.example.MedTech.dto;

import com.example.MedTech.model.SalaCirurgica;

public record SalaCirurgicaResponse(Long id, String nome, boolean ativa) {

    public static SalaCirurgicaResponse de(SalaCirurgica sala) {
        return new SalaCirurgicaResponse(sala.getId(), sala.getNome(), sala.isAtiva());
    }
}
