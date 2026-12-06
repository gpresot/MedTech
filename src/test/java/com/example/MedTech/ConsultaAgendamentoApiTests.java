package com.example.MedTech;

import java.time.LocalDate;
import java.time.LocalTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.example.MedTech.dto.ConsultaRequest;
import com.example.MedTech.enums.Especialidade;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.exception.AtendimentoIndisponivelException;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.MedicoEspecialista;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;
import com.example.MedTech.repository.ConsultaRepository;
import com.example.MedTech.repository.PacienteRepository;
import com.example.MedTech.repository.ProfissionalRepository;
import com.example.MedTech.service.ConsultaService;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Agendamento (conflitos de profissional e de paciente), filtros, ordenação,
 * fila de emergência e indicador de consultas realizadas, pela API e pelo serviço.
 */
@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:agendamento;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
@Transactional
@WithMockUser(roles = "DOUTOR")
class ConsultaAgendamentoApiTests {

    @Autowired
    private WebApplicationContext contexto;

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private ProfissionalRepository profissionalRepository;

    @Autowired
    private ConsultaRepository consultaRepository;

    @Autowired
    private ConsultaService consultaService;

    private MockMvc mvc;
    private Paciente maria;
    private Paciente joao;
    private Profissional clinico;
    private Profissional outroClinico;
    private MedicoEspecialista cardiologista;
    private final LocalDate data = LocalDate.of(2027, 3, 10);

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        maria = pacienteRepository.save(new Paciente("Maria", "12345678901",
                LocalDate.of(2000, 1, 1), "31999999999", "Rua teste", "maria@teste.com"));
        joao = pacienteRepository.save(new Paciente("João", "98765432109",
                LocalDate.of(1990, 2, 2), "31988888888", "Rua teste", "joao@teste.com"));
        clinico = profissionalRepository.save(new MedicoClinicoGeral("Médico A",
                "10987654321", "a@teste.com", "31911111111", "CRM1"));
        outroClinico = profissionalRepository.save(new MedicoClinicoGeral("Médico B",
                "11122233344", "b@teste.com", "31922222222", "CRM2"));
        cardiologista = profissionalRepository.save(new MedicoEspecialista("Cardio",
                "22233344455", "c@teste.com", "31933333333", "CRM3", Especialidade.CARDIOLOGIA));
    }

    // ---------- conflito de paciente ----------

    @Test
    void pacienteNaoPodeTerDuasConsultasNoMesmoHorarioComProfissionaisDiferentes() throws Exception {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(14, 0))));
        assertTrue(erro.getMessage().contains("paciente"));

        mvc.perform(post("/consultas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json(maria, outroClinico, "14:00:00", "ROTINA")))
                .andExpect(status().isConflict());
        assertEquals(1, consultaRepository.count());
    }

    @Test
    void conflitoDePacienteValeDentroDaJanelaDaConsulta() {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));

        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(14, 29))));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(13, 31))));

        consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(14, 30)));
        consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(13, 30)));
        assertEquals(3, consultaRepository.count());
    }

    @Test
    void outroPacienteNoMesmoHorarioComOutroProfissionalPode() {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));
        consultaService.agendar(rotina(joao, outroClinico, LocalTime.of(14, 0)));
        assertEquals(2, consultaRepository.count());
    }

    @Test
    void mesmoPacienteEmOutroDiaPode() {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));
        consultaService.agendar(new ConsultaRequest(maria.getId(), outroClinico.getId(),
                data.plusDays(1), LocalTime.of(14, 0), "Avaliação", null, TipoConsulta.ROTINA, null, null));
        assertEquals(2, consultaRepository.count());
    }

    @Test
    void emergenciaTambemNaoPodeSobreporConsultaDoPaciente() {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(emergencia(maria, outroClinico, LocalTime.of(14, 10),
                        PrioridadeAtendimento.CRITICA)));
    }

    @Test
    void remarcarParaHorarioOcupadoDoPacienteEImpedido() throws Exception {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));
        Long id = consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(16, 0))).id();

        mvc.perform(put("/consultas/{id}", id).with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json(maria, outroClinico, "14:15:00", "ROTINA")))
                .andExpect(status().isConflict());
        assertEquals(LocalTime.of(16, 0), consultaRepository.findById(id).orElseThrow().getHorario());
    }

    // ---------- conflito de profissional ----------

    @Test
    void profissionalNaoAtendeDoisPacientesNaMesmaJanela() throws Exception {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));

        AtendimentoIndisponivelException erro = assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(joao, clinico, LocalTime.of(14, 20))));
        assertTrue(erro.getMessage().contains("profissional"));

        mvc.perform(post("/consultas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json(joao, clinico, "14:00:00", "ROTINA")))
                .andExpect(status().isConflict());

        consultaService.agendar(rotina(joao, clinico, LocalTime.of(14, 30)));
        assertEquals(2, consultaRepository.count());
    }

    @Test
    void remarcarDentroDaPropriaJanelaNaoConflitaComSiMesma() {
        Long id = consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0))).id();
        var atualizada = consultaService.atualizar(id, rotina(maria, clinico, LocalTime.of(14, 15)));
        assertEquals(LocalTime.of(14, 15), atualizada.horario());
    }

    @Test
    void canceladaLiberaOHorarioDoProfissionalEDoPaciente() {
        Long id = consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0))).id();
        consultaService.cancelar(id);

        consultaService.agendar(rotina(maria, clinico, LocalTime.of(14, 0)));
        assertEquals(2, consultaRepository.count());
    }

    @Test
    void faltaLiberaOHorarioMasConcluidaContinuaOcupando() {
        Long falta = consultaService.agendar(rotina(maria, clinico, LocalTime.of(9, 0))).id();
        consultaService.registrarNaoComparecimento(falta);
        consultaService.agendar(rotina(joao, clinico, LocalTime.of(9, 0)));

        Long concluida = consultaService.agendar(rotina(maria, clinico, LocalTime.of(11, 0))).id();
        consultaService.iniciar(concluida);
        consultaService.concluir(concluida, "ok");
        assertThrows(AtendimentoIndisponivelException.class,
                () -> consultaService.agendar(rotina(joao, clinico, LocalTime.of(11, 0))));
    }

    // ---------- filtros ----------

    @Test
    void filtraPorPacienteProfissionalEPeriodo() throws Exception {
        consultaService.agendar(rotina(maria, clinico, LocalTime.of(9, 0)));
        consultaService.agendar(rotina(joao, clinico, LocalTime.of(10, 0)));
        consultaService.agendar(new ConsultaRequest(maria.getId(), outroClinico.getId(),
                data.plusDays(3), LocalTime.of(9, 0), "Avaliação", null, TipoConsulta.ROTINA, null, null));

        mvc.perform(get("/consultas").param("pacienteId", maria.getId().toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/consultas").param("profissionalId", clinico.getId().toString()))
                .andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/consultas").param("de", "2027-03-11").param("ate", "2027-03-13"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].data").value("2027-03-13"));
        mvc.perform(get("/consultas").param("pacienteId", maria.getId().toString())
                .param("profissionalId", clinico.getId().toString()).param("ate", "2027-03-10"))
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void filtraEmergenciasPorPrioridade() throws Exception {
        consultaService.agendar(emergencia(maria, clinico, LocalTime.of(8, 0), PrioridadeAtendimento.BAIXA));
        consultaService.agendar(emergencia(joao, clinico, LocalTime.of(9, 0), PrioridadeAtendimento.CRITICA));
        consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(10, 0)));

        mvc.perform(get("/consultas").param("prioridade", "CRITICA"))
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].pacienteId").value(joao.getId()));
    }

    @Test
    void periodoInvertidoOuOpcaoInvalidaViram400() throws Exception {
        mvc.perform(get("/consultas").param("de", "2027-03-12").param("ate", "2027-03-10"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/consultas").param("ordenarPor", "COR_DO_CABELO"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/consultas").param("prioridade", "URGENTISSIMA"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/consultas/indicadores/realizadas").param("de", "2027-03-12").param("ate", "2027-03-10"))
                .andExpect(status().isBadRequest());
    }

    // ---------- ordenação ----------

    @Test
    void ordenaPorCriterioEInverte() throws Exception {
        consultaService.agendar(rotina(joao, clinico, LocalTime.of(15, 0)));
        consultaService.agendar(rotina(maria, outroClinico, LocalTime.of(9, 0)));
        consultaService.agendar(new ConsultaRequest(maria.getId(), clinico.getId(), data.minusDays(1),
                LocalTime.of(12, 0), "Avaliação", null, TipoConsulta.ROTINA, null, null));

        mvc.perform(get("/consultas").param("ordenarPor", "DATA_HORA"))
                .andExpect(jsonPath("$[0].data").value("2027-03-09"))
                .andExpect(jsonPath("$[1].horario").value("09:00:00"))
                .andExpect(jsonPath("$[2].horario").value("15:00:00"));
        mvc.perform(get("/consultas").param("ordenarPor", "DATA_HORA").param("inverter", "true"))
                .andExpect(jsonPath("$[0].horario").value("15:00:00"))
                .andExpect(jsonPath("$[2].data").value("2027-03-09"));
        mvc.perform(get("/consultas").param("ordenarPor", "PACIENTE"))
                .andExpect(jsonPath("$[0].pacienteNome").value("João"))
                .andExpect(jsonPath("$[2].pacienteNome").value("Maria"));
        mvc.perform(get("/consultas").param("ordenarPor", "PROFISSIONAL"))
                .andExpect(jsonPath("$[0].profissionalNome").value("Médico A"))
                .andExpect(jsonPath("$[2].profissionalNome").value("Médico B"));
    }

    @Test
    void filaDeEmergenciaUsaOsCriteriosReutilizaveis() throws Exception {
        consultaService.agendar(emergencia(maria, clinico, LocalTime.of(8, 0), PrioridadeAtendimento.BAIXA));
        consultaService.agendar(emergencia(joao, clinico, LocalTime.of(10, 0), PrioridadeAtendimento.ALTA));
        consultaService.agendar(emergencia(maria, outroClinico, LocalTime.of(9, 0), PrioridadeAtendimento.ALTA));
        consultaService.agendar(emergencia(joao, outroClinico, LocalTime.of(11, 0), PrioridadeAtendimento.CRITICA));

        mvc.perform(get("/consultas").param("tipo", "EMERGENCIA").param("status", "AGENDADA"))
                .andExpect(jsonPath("$.length()").value(4))
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"))
                .andExpect(jsonPath("$[1].prioridade").value("ALTA"))
                .andExpect(jsonPath("$[1].horario").value("09:00:00"))
                .andExpect(jsonPath("$[2].horario").value("10:00:00"))
                .andExpect(jsonPath("$[3].prioridade").value("BAIXA"));

        // Mesmos critérios pedidos explicitamente.
        mvc.perform(get("/consultas").param("tipo", "EMERGENCIA").param("ordenarPor", "PRIORIDADE"))
                .andExpect(jsonPath("$[0].prioridade").value("CRITICA"))
                .andExpect(jsonPath("$[3].prioridade").value("BAIXA"));
    }

    // ---------- indicador de consultas realizadas ----------

    @Test
    void contaConsultasRealizadasNoPeriodoPorTipo() throws Exception {
        Long r1 = consultaService.agendar(rotina(maria, clinico, LocalTime.of(8, 0))).id();
        Long r2 = consultaService.agendar(new ConsultaRequest(maria.getId(), clinico.getId(),
                data.plusDays(1), LocalTime.of(8, 0), "Avaliação", null, TipoConsulta.ROTINA, null, null)).id();
        Long e1 = consultaService.agendar(new ConsultaRequest(joao.getId(), cardiologista.getId(),
                data.plusDays(1), LocalTime.of(9, 0), "Coração", null, TipoConsulta.ESPECIALIZADA,
                Especialidade.CARDIOLOGIA, null)).id();
        Long foraDoPeriodo = consultaService.agendar(new ConsultaRequest(joao.getId(), clinico.getId(),
                data.plusDays(20), LocalTime.of(8, 0), "Avaliação", null, TipoConsulta.ROTINA, null, null)).id();
        consultaService.agendar(rotina(joao, clinico, LocalTime.of(10, 0))); // só agendada
        Long cancelada = consultaService.agendar(rotina(joao, outroClinico, LocalTime.of(12, 0))).id();
        consultaService.cancelar(cancelada);

        for (Long id : new Long[] { r1, r2, e1, foraDoPeriodo }) {
            consultaService.iniciar(id);
            consultaService.concluir(id, "ok");
        }

        mvc.perform(get("/consultas/indicadores/realizadas")
                .param("de", "2027-03-10").param("ate", "2027-03-11"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.total").value(3))
                .andExpect(jsonPath("$.porTipo.ROTINA").value(2))
                .andExpect(jsonPath("$.porTipo.ESPECIALIZADA").value(1))
                .andExpect(jsonPath("$.porTipo.EMERGENCIA").value(0));
        mvc.perform(get("/consultas/indicadores/realizadas"))
                .andExpect(jsonPath("$.total").value(4));
        mvc.perform(get("/consultas/indicadores/realizadas")
                .param("de", "2028-01-01").param("ate", "2028-01-31"))
                .andExpect(jsonPath("$.total").value(0))
                .andExpect(jsonPath("$.porTipo.ROTINA").value(0));
        assertEquals(StatusConsulta.CONCLUIDA, consultaRepository.findById(r1).orElseThrow().getStatus());
    }

    // ---------- auxiliares ----------

    private ConsultaRequest rotina(Paciente paciente, Profissional profissional, LocalTime hora) {
        return new ConsultaRequest(paciente.getId(), profissional.getId(), data, hora,
                "Avaliação", null, TipoConsulta.ROTINA, null, null);
    }

    private ConsultaRequest emergencia(Paciente paciente, Profissional profissional, LocalTime hora,
            PrioridadeAtendimento prioridade) {
        return new ConsultaRequest(paciente.getId(), profissional.getId(), data, hora,
                "Emergência", null, TipoConsulta.EMERGENCIA, null, prioridade);
    }

    private String json(Paciente paciente, Profissional profissional, String hora, String tipo) {
        return """
                {
                    "pacienteId":%d,
                    "profissionalId":%d,
                    "data":"2027-03-10",
                    "horario":"%s",
                    "motivo":"Avaliação",
                    "tipo":"%s"
                }
                """.formatted(paciente.getId(), profissional.getId(), hora, tipo);
    }
}
