package com.example.MedTech.unit;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import com.example.MedTech.dto.ConsultasRealizadasResponse;
import com.example.MedTech.enums.Especialidade;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.model.AtendimentoEmergencia;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.ConsultaEspecializada;
import com.example.MedTech.model.ConsultaRotina;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.MedicoEspecialista;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;
import com.example.MedTech.util.IndicadoresConsulta;

import static org.junit.jupiter.api.Assertions.*;

/** Indicador de consultas realizadas num período, sem Spring e sem banco. */
class IndicadoresConsultaTest {

    private static final LocalDate DIA = LocalDate.of(2027, 3, 10);

    private Paciente paciente;
    private Profissional clinico;
    private Profissional cardiologista;

    @BeforeEach
    void criarPessoas() {
        paciente = new Paciente("Maria", "44444444444", LocalDate.of(1990, 1, 1), "31944444444", "Rua A", "m@teste.com");
        clinico = new MedicoClinicoGeral("Dr. Clínico", "11111111111", "c@teste.com", "31911111111", "CRM1");
        cardiologista = new MedicoEspecialista("Dra. Cardio", "22222222222", "e@teste.com",
                "31922222222", "CRM2", Especialidade.CARDIOLOGIA);
    }

    private Consulta concluidaRotina(int diasDepois) {
        Consulta c = new ConsultaRotina(paciente, clinico, DIA.plusDays(diasDepois), LocalTime.of(9, 0), "Revisão", null);
        c.iniciar();
        c.concluir("ok");
        return c;
    }

    private Consulta concluidaEspecializada(int diasDepois) {
        Consulta c = new ConsultaEspecializada(paciente, cardiologista, DIA.plusDays(diasDepois),
                LocalTime.of(10, 0), "Coração", null, Especialidade.CARDIOLOGIA);
        c.iniciar();
        c.concluir("ok");
        return c;
    }

    @Test
    void contaSoConcluidasNoPeriodoEPorTipo() {
        Consulta agendada = new ConsultaRotina(paciente, clinico, DIA, LocalTime.of(8, 0), "Revisão", null);
        Consulta cancelada = new ConsultaRotina(paciente, clinico, DIA, LocalTime.of(8, 30), "Revisão", null);
        cancelada.cancelar();
        Consulta emAtendimento = new AtendimentoEmergencia(paciente, clinico, DIA, LocalTime.of(11, 0),
                "Dor", null, PrioridadeAtendimento.ALTA);
        emAtendimento.iniciar();

        List<Consulta> consultas = List.of(
                concluidaRotina(0), concluidaRotina(1), concluidaEspecializada(1), concluidaRotina(10),
                agendada, cancelada, emAtendimento);

        ConsultasRealizadasResponse resposta = IndicadoresConsulta.realizadasNoPeriodo(consultas, DIA, DIA.plusDays(1));

        assertEquals(3L, resposta.total());
        assertEquals(2L, resposta.porTipo().get(TipoConsulta.ROTINA));
        assertEquals(1L, resposta.porTipo().get(TipoConsulta.ESPECIALIZADA));
        assertEquals(0L, resposta.porTipo().get(TipoConsulta.EMERGENCIA));
        assertEquals(DIA, resposta.de());
        assertEquals(DIA.plusDays(1), resposta.ate());
    }

    @Test
    void periodoEInclusivoELimitesNulosNaoLimitam() {
        List<Consulta> consultas = List.of(concluidaRotina(0), concluidaRotina(5), concluidaRotina(9));

        assertEquals(2L, IndicadoresConsulta.realizadasNoPeriodo(consultas, DIA, DIA.plusDays(5)).total());
        assertEquals(2L, IndicadoresConsulta.realizadasNoPeriodo(consultas, DIA.plusDays(5), null).total());
        assertEquals(2L, IndicadoresConsulta.realizadasNoPeriodo(consultas, null, DIA.plusDays(5)).total());
        assertEquals(3L, IndicadoresConsulta.realizadasNoPeriodo(consultas, null, null).total());
    }

    @Test
    void semConsultasTodosOsTiposVemZerados() {
        ConsultasRealizadasResponse resposta = IndicadoresConsulta.realizadasNoPeriodo(List.of(), DIA, DIA);

        assertEquals(0L, resposta.total());
        assertEquals(TipoConsulta.values().length, resposta.porTipo().size());
        assertTrue(resposta.porTipo().values().stream().allMatch(v -> v == 0L));
    }

    @Test
    void periodoInvertidoEInvalido() {
        assertThrows(IllegalArgumentException.class,
                () -> IndicadoresConsulta.realizadasNoPeriodo(List.of(), DIA.plusDays(1), DIA));
    }
}
