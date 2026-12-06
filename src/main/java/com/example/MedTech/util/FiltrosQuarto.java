package com.example.MedTech.util;

import java.util.function.Predicate;

import com.example.MedTech.enums.StatusQuarto;
import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.model.Quarto;

public class FiltrosQuarto {

    public static Predicate<Quarto> porStatus(StatusQuarto status) {
        return quarto -> status == null || quarto.getStatus() == status;
    }

    public static Predicate<Quarto> porTipo(TipoQuarto tipo) {
        return quarto -> tipo == null || quarto.getTipo() == tipo;
    }

    public static Predicate<Quarto> porAndar(Integer andar) {
        return quarto -> andar == null || quarto.getAndar() == andar;
    }

    public static Predicate<Quarto> disponiveis() {
        return Quarto::verificarDisponibilidade;
    }

    public static Predicate<Quarto> montar(StatusQuarto status, TipoQuarto tipo, Integer andar) {
        return porStatus(status).and(porTipo(tipo)).and(porAndar(andar));
    }
}
