package com.example.MedTech.unit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.MedTech.enums.CriterioOrdenacaoConsulta;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.model.AtendimentoEmergencia;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.ConsultaRotina;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;
import com.example.MedTech.util.OrdenacaoConsulta;

import static org.junit.jupiter.api.Assertions.*;

/** Ordenação flexível (Comparator) e fila de emergência, sem Spring e sem banco. */
class OrdenacaoConsultaTest {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 10);

    private Paciente ana;
    private Paciente bruno;
    private Profissional drZe;
    private Profissional draAna;

    @BeforeEach
    void criarPessoas() {
        ana = new Paciente("ana", "44444444444", LocalDate.of(1990, 1, 1), "31944444444", "Rua A", "a@teste.com");
        bruno = new Paciente("Bruno", "55555555555", LocalDate.of(1985, 5, 5), "31955555555", "Rua B", "b@teste.com");
        drZe = new MedicoClinicoGeral("Zé", "11111111111", "z@teste.com", "31911111111", "CRM1");
        draAna = new MedicoClinicoGeral("ana", "22222222222", "a@teste.com", "31922222222", "CRM2");
    }

    private Consulta rotina(Paciente paciente, Profissional profissional, int diasDepois, int hora) {
        return new ConsultaRotina(paciente, profissional, DIA.plusDays(diasDepois), LocalTime.of(hora, 0), "Revisão", null);
    }

    private Consulta emergencia(PrioridadeAtendimento prioridade, int diasDepois, int hora) {
        return new AtendimentoEmergencia(ana, drZe, DIA.plusDays(diasDepois), LocalTime.of(hora, 0),
                "Emergência", null, prioridade);
    }

    private List<Consulta> ordenar(List<Consulta> consultas, java.util.Comparator<Consulta> ordem) {
        List<Consulta> copia = new ArrayList<>(consultas);
        copia.sort(ordem);
        return copia;
    }

    @Test
    void dataHoraOrdenaDoMaisCedoParaOMaisTarde() {
        Consulta tarde = rotina(ana, drZe, 0, 15);
        Consulta cedo = rotina(ana, drZe, 0, 8);
        Consulta outroDia = rotina(ana, drZe, 1, 7);

        assertEquals(List.of(cedo, tarde, outroDia), ordenar(List.of(outroDia, tarde, cedo), OrdenacaoConsulta.DATA_HORA));
        assertEquals(List.of(outroDia, tarde, cedo),
                ordenar(List.of(cedo, tarde, outroDia), OrdenacaoConsulta.de(CriterioOrdenacaoConsulta.DATA_HORA, true)));
    }

    @Test
    void filaDeEmergenciaPrioridadeMaisAltaDepoisMaisAntiga() {
        Consulta baixa = emergencia(PrioridadeAtendimento.BAIXA, 0, 8);
        Consulta altaTarde = emergencia(PrioridadeAtendimento.ALTA, 0, 10);
        Consulta altaCedo = emergencia(PrioridadeAtendimento.ALTA, 0, 9);
        Consulta critica = emergencia(PrioridadeAtendimento.CRITICA, 1, 7);
        Consulta moderada = emergencia(PrioridadeAtendimento.MODERADA, 0, 6);

        assertEquals(List.of(critica, altaCedo, altaTarde, moderada, baixa),
                ordenar(List.of(baixa, altaTarde, altaCedo, critica, moderada), OrdenacaoConsulta.FILA_EMERGENCIA));
    }

    @Test
    void consultasSemPrioridadeVaoParaOFimDaFila() {
        Consulta rotina = rotina(ana, drZe, 0, 7);
        Consulta baixa = emergencia(PrioridadeAtendimento.BAIXA, 0, 8);
        Consulta critica = emergencia(PrioridadeAtendimento.CRITICA, 0, 9);

        assertEquals(List.of(critica, baixa, rotina),
                ordenar(List.of(rotina, baixa, critica), OrdenacaoConsulta.FILA_EMERGENCIA));
        assertEquals(List.of(critica, baixa, rotina),
                ordenar(List.of(rotina, baixa, critica), OrdenacaoConsulta.de(CriterioOrdenacaoConsulta.PRIORIDADE, false)));
    }

    @Test
    void pacienteEProfissionalIgnoramMaiusculasEDesempatamPorDataHora() {
        Consulta brunoCedo = rotina(bruno, drZe, 0, 8);
        Consulta anaTarde = rotina(ana, draAna, 0, 15);
        Consulta anaCedo = rotina(ana, drZe, 0, 9);

        assertEquals(List.of(anaCedo, anaTarde, brunoCedo),
                ordenar(List.of(brunoCedo, anaTarde, anaCedo), OrdenacaoConsulta.de(CriterioOrdenacaoConsulta.PACIENTE, false)));
        // "ana" vem antes de "Zé" mesmo em minúsculas (ordem alfabética, não ASCII).
        assertEquals(List.of(anaTarde, brunoCedo, anaCedo),
                ordenar(List.of(brunoCedo, anaTarde, anaCedo), OrdenacaoConsulta.de(CriterioOrdenacaoConsulta.PROFISSIONAL, false)));
    }

    @Test
    void statusSegueAOrdemDoEnumEDesempataPorDataHora() {
        Consulta agendadaTarde = rotina(ana, drZe, 0, 15);
        Consulta agendadaCedo = rotina(ana, drZe, 0, 8);
        Consulta confirmada = rotina(ana, drZe, 0, 7);
        confirmada.confirmar();

        assertEquals(List.of(agendadaCedo, agendadaTarde, confirmada),
                ordenar(List.of(confirmada, agendadaTarde, agendadaCedo), OrdenacaoConsulta.de(CriterioOrdenacaoConsulta.STATUS, false)));
    }

    @Test
    void criteriosSeCombinamComThenComparing() {
        Consulta a = rotina(bruno, drZe, 0, 8);
        Consulta b = rotina(ana, drZe, 0, 8);
        var porHorarioDepoisPaciente = OrdenacaoConsulta.DATA_HORA.thenComparing(OrdenacaoConsulta.PACIENTE);

        assertEquals(List.of(b, a), ordenar(List.of(a, b), porHorarioDepoisPaciente));
    }

    @Test
    void criterioNuloEInvalido() {
        assertThrows(IllegalArgumentException.class, () -> OrdenacaoConsulta.de(null, false));
    }
}
