package com.example.MedTech.util;

import java.util.Comparator;

import com.example.MedTech.enums.CriterioOrdenacaoConsulta;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.model.Consulta;

public final class OrdenacaoConsulta {

    public static final Comparator<Consulta> DATA_HORA = Comparator
            .comparing(Consulta::getData)
            .thenComparing(Consulta::getHorario);

    public static final Comparator<Consulta> PRIORIDADE_MAIS_URGENTE = Comparator.comparing(
            Consulta::getPrioridade,
            Comparator.nullsLast(Comparator.<PrioridadeAtendimento>reverseOrder()));

    public static final Comparator<Consulta> PACIENTE = Comparator.comparing(
            (Consulta c) -> c.getPaciente().getNome(),
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public static final Comparator<Consulta> PROFISSIONAL = Comparator.comparing(
            (Consulta c) -> c.getProfissional().getNome(),
            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER));

    public static final Comparator<Consulta> STATUS = Comparator.comparing(Consulta::getStatus);

    public static final Comparator<Consulta> FILA_EMERGENCIA = PRIORIDADE_MAIS_URGENTE.thenComparing(DATA_HORA);

    public static Comparator<Consulta> de(CriterioOrdenacaoConsulta criterio, boolean inverter) {
        if (criterio == null) {
            throw new IllegalArgumentException("Informe o critério de ordenação.");
        }
        Comparator<Consulta> base = switch (criterio) {
            case DATA_HORA -> DATA_HORA;
            case PRIORIDADE -> PRIORIDADE_MAIS_URGENTE.thenComparing(DATA_HORA);
            case PACIENTE -> PACIENTE.thenComparing(DATA_HORA);
            case PROFISSIONAL -> PROFISSIONAL.thenComparing(DATA_HORA);
            case STATUS -> STATUS.thenComparing(DATA_HORA);
        };
        return inverter ? base.reversed() : base;
    }

    private OrdenacaoConsulta() {
    }
}
