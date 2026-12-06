package com.example.MedTech.util;

import java.time.LocalDate;
import java.util.Set;
import java.util.function.Predicate;

import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.model.Consulta;

public final class FiltrosConsulta {

    private static final Set<StatusConsulta> EM_ABERTO = Set.of(
            StatusConsulta.AGENDADA,
            StatusConsulta.CONFIRMADA,
            StatusConsulta.EM_ATENDIMENTO);

    public static final Predicate<Consulta> REALIZADA = c -> c.getStatus() == StatusConsulta.CONCLUIDA;

    public static final Predicate<Consulta> EM_ABERTO_AGORA = c -> EM_ABERTO.contains(c.getStatus());

    public static Predicate<Consulta> todas() {
        return c -> true;
    }

    public static Predicate<Consulta> porStatus(StatusConsulta status) {
        return status == null ? todas() : c -> c.getStatus() == status;
    }

    public static Predicate<Consulta> porTipo(TipoConsulta tipo) {
        return tipo == null ? todas() : c -> c.getTipo() == tipo;
    }

    public static Predicate<Consulta> doPaciente(Long pacienteId) {
        return pacienteId == null ? todas() : c -> pacienteId.equals(c.getPaciente().getId());
    }

    public static Predicate<Consulta> doProfissional(Long profissionalId) {
        return profissionalId == null ? todas() : c -> profissionalId.equals(c.getProfissional().getId());
    }

    public static Predicate<Consulta> comPrioridade(PrioridadeAtendimento prioridade) {
        return prioridade == null ? todas() : c -> c.getPrioridade() == prioridade;
    }

    public static Predicate<Consulta> comPrioridadeMinima(PrioridadeAtendimento minima) {
        return minima == null
                ? todas()
                : c -> c.getPrioridade() != null && c.getPrioridade().compareTo(minima) >= 0;
    }

    public static Predicate<Consulta> noPeriodo(LocalDate de, LocalDate ate) {
        if (de != null && ate != null && de.isAfter(ate)) {
            throw new IllegalArgumentException("A data inicial não pode ser posterior à data final.");
        }
        Predicate<Consulta> filtro = todas();
        if (de != null) {
            filtro = filtro.and(c -> c.getData() != null && !c.getData().isBefore(de));
        }
        if (ate != null) {
            filtro = filtro.and(c -> c.getData() != null && !c.getData().isAfter(ate));
        }
        return filtro;
    }

    public static Predicate<Consulta> realizadasNoPeriodo(LocalDate de, LocalDate ate) {
        return REALIZADA.and(noPeriodo(de, ate));
    }

    public static Predicate<Consulta> montar(StatusConsulta status, TipoConsulta tipo,
            Long pacienteId, Long profissionalId, LocalDate de, LocalDate ate,
            PrioridadeAtendimento prioridade) {
        return porStatus(status)
                .and(porTipo(tipo))
                .and(doPaciente(pacienteId))
                .and(doProfissional(profissionalId))
                .and(noPeriodo(de, ate))
                .and(comPrioridade(prioridade));
    }

    private FiltrosConsulta() {
    }
}
