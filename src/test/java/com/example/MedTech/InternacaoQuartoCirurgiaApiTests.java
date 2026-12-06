package com.example.MedTech;

import java.time.LocalDate;
import java.time.LocalDateTime;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import com.example.MedTech.model.Cirurgiao;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.repository.PacienteRepository;
import com.example.MedTech.repository.ProfissionalRepository;
import com.example.MedTech.repository.QuartoRepository;
import com.example.MedTech.repository.SalaCirurgicaRepository;
import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.model.Quarto;
import com.example.MedTech.model.SalaCirurgica;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:internacoes_quartos_cirurgias;MODE=PostgreSQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
@Transactional
@WithMockUser(roles = "DOUTOR")
class InternacaoQuartoCirurgiaApiTests {

    @Autowired private WebApplicationContext contexto;
    @Autowired private PacienteRepository pacienteRepository;
    @Autowired private ProfissionalRepository profissionalRepository;
    @Autowired private QuartoRepository quartoRepository;
    @Autowired private SalaCirurgicaRepository salaRepository;

    private MockMvc mvc;
    private Paciente paciente;
    private Paciente segundoPaciente;
    private MedicoClinicoGeral medico;
    private Cirurgiao cirurgiao;
    private Quarto quarto;
    private SalaCirurgica sala;

    @BeforeEach
    void preparar() {
        mvc = MockMvcBuilders.webAppContextSetup(contexto).apply(springSecurity()).build();
        paciente = pacienteRepository.save(new Paciente("Paciente um", "11111111111",
                LocalDate.of(1990, 1, 1), "31999990001", "Rua A", "um@teste.com"));
        segundoPaciente = pacienteRepository.save(new Paciente("Paciente dois", "22222222222",
                LocalDate.of(1992, 2, 2), "31999990002", "Rua B", "dois@teste.com"));
        medico = profissionalRepository.save(new MedicoClinicoGeral("Médico", "33333333333",
                "medico@teste.com", "31999990003", "CRM111"));
        cirurgiao = profissionalRepository.save(new Cirurgiao("Cirurgião", "44444444444",
                "cirurgiao@teste.com", "31999990004", "CRM222"));
        quarto = quartoRepository.save(new Quarto(101, 1, TipoQuarto.UTI, 1));
        sala = salaRepository.save(new SalaCirurgica("Sala 1"));
    }

    @Test
    void quartoRetornaTipoERejeitaCapacidadeAcimaDoLimite() throws Exception {
        mvc.perform(get("/quartos/{id}", quarto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.tipo").value("UTI"))
                .andExpect(jsonPath("$.capacidadeMaxima").value(1));

        mvc.perform(post("/quartos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numero\":102,\"andar\":1,\"capacidadeMaxima\":2,\"tipo\":\"UTI\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/quartos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numero\":103,\"andar\":1,\"capacidadeMaxima\":3,\"tipo\":\"APARTAMENTO\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/quartos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numero\":104,\"andar\":1,\"capacidadeMaxima\":7,\"tipo\":\"ENFERMARIA\"}"))
                .andExpect(status().isConflict());
    }

    @Test
    void quartoSemTipoInformadoAssumeEnfermaria() throws Exception {
        mvc.perform(post("/quartos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"numero\":102,\"andar\":1,\"capacidadeMaxima\":6}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ENFERMARIA"));
    }

    @Test
    void altaLiberaVagaParaNovaInternacao() throws Exception {
        long primeiraInternacao = registrarInternacao(paciente.getId(), quarto.getId());

        mvc.perform(post("/internacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoInternacao(segundoPaciente.getId(), quarto.getId())))
                .andExpect(status().isConflict());

        mvc.perform(post("/internacoes/{id}/alta", primeiraInternacao).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataAlta\":\"" + LocalDate.now() + "\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ativa").value(false));

        mvc.perform(post("/internacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoInternacao(segundoPaciente.getId(), quarto.getId())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.ativa").value(true));

        mvc.perform(get("/quartos/{id}", quarto.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.ocupacaoAtual").value(1));
    }

    @Test
    void cirurgiaRegistraTipoEHorariosEfetivosEExigeObservacaoPreOperatoria() throws Exception {
        long internacaoId = registrarInternacao(paciente.getId(), quarto.getId());
        String cirurgia = "{\"internacaoId\":" + internacaoId
                + ",\"salaCirurgicaId\":" + sala.getId() + ",\"cirurgiaoId\":" + cirurgiao.getId()
                + ",\"descricao\":\"Procedimento teste\",\"tipo\":\"EMERGENCIA\""
                + ",\"dataHora\":\"" + LocalDateTime.now().plusDays(30) + "\"}";

        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(cirurgia))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("EMERGENCIA"))
                .andExpect(jsonPath("$.dataHoraInicioEfetivo").value(org.hamcrest.Matchers.nullValue()));

        long procedimentoId = procedimentoIdPorInternacao(internacaoId);
        mvc.perform(post("/procedimentos/{id}/concluir", procedimentoId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"observacoes\":\"Tentativa prematura\"}"))
                .andExpect(status().isConflict());
        mvc.perform(post("/procedimentos/{id}/iniciar", procedimentoId).with(csrf()))
                .andExpect(status().isConflict());

        mvc.perform(put("/procedimentos/{id}/pre-operatorio", procedimentoId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"observacoes\":\"Avaliação pré-operatória realizada\"}"))
                .andExpect(status().isOk());

        mvc.perform(post("/procedimentos/{id}/iniciar", procedimentoId).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("EM_ANDAMENTO"))
                .andExpect(jsonPath("$.dataHoraInicioEfetivo").exists());

        mvc.perform(post("/procedimentos/{id}/concluir", procedimentoId).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"observacoes\":\"Pós-operatório registrado\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CONCLUIDO"))
                .andExpect(jsonPath("$.dataHoraFimEfetivo").exists());
    }

    @Test
    void cirurgiaSemTipoInformadoAssumeEletiva() throws Exception {
        long internacaoId = registrarInternacao(paciente.getId(), quarto.getId());
        String corpo = "{\"internacaoId\":" + internacaoId
                + ",\"salaCirurgicaId\":" + sala.getId() + ",\"cirurgiaoId\":" + cirurgiao.getId()
                + ",\"descricao\":\"Procedimento eletivo\",\"dataHora\":\""
                + LocalDateTime.now().plusDays(45) + "\"}";

        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.tipo").value("ELETIVA"));
    }

    @Test
    void profissionalQueNaoEhCirurgiaoNaoPodeSerResponsavel() throws Exception {
        long internacaoId = registrarInternacao(paciente.getId(), quarto.getId());
        String corpo = "{\"internacaoId\":" + internacaoId
                + ",\"salaCirurgicaId\":" + sala.getId() + ",\"cirurgiaoId\":" + medico.getId()
                + ",\"descricao\":\"Procedimento teste\",\"dataHora\":\""
                + LocalDateTime.now().plusDays(30) + "\"}";

        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isConflict());
    }

    @Test
    void cirurgiaoConsultaSeusProcedimentosComDataPacienteEDescricao() throws Exception {
        long internacaoId = registrarInternacao(paciente.getId(), quarto.getId());
        String corpo = "{\"internacaoId\":" + internacaoId
                + ",\"salaCirurgicaId\":" + sala.getId() + ",\"cirurgiaoId\":" + cirurgiao.getId()
                + ",\"descricao\":\"Apendicectomia\",\"dataHora\":\""
                + LocalDateTime.now().plusDays(20) + "\"}";
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated());

        mvc.perform(get("/profissionais/{id}/procedimentos", cirurgiao.getId()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].descricao").value("Apendicectomia"))
                .andExpect(jsonPath("$[0].pacienteNome").value("Paciente um"))
                .andExpect(jsonPath("$[0].dataHora").exists());
        mvc.perform(get("/profissionais/{id}/procedimentos", cirurgiao.getId())
                .param("status", "CONCLUIDO"))
                .andExpect(jsonPath("$.length()").value(0));
        mvc.perform(delete("/profissionais/{id}", cirurgiao.getId()).with(csrf()))
                .andExpect(status().isConflict());
    }

    @Test
    void salaCirurgicaBloqueiaHorariosSobrepostos() throws Exception {
        long primeiraInternacao = registrarInternacao(paciente.getId(), quarto.getId());
        long segundaInternacao = registrarInternacao(segundoPaciente.getId(),
                quartoRepository.save(new Quarto(102, 1, TipoQuarto.UTI, 1)).getId());
        Cirurgiao segundoCirurgiao = profissionalRepository.save(new Cirurgiao("Cirurgião dois",
                "55555555555", "cirurgiao2@teste.com", "31999990005", "CRM333"));
        SalaCirurgica segundaSala = salaRepository.save(new SalaCirurgica("Sala 2"));
        LocalDateTime horario = LocalDateTime.now().plusDays(60);

        String primeira = corpoProcedimento(primeiraInternacao, cirurgiao.getId(), sala.getId(), horario);
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(primeira))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.salaCirurgicaNome").value("Sala 1"));

        String conflito = corpoProcedimento(segundaInternacao, segundoCirurgiao.getId(),
                sala.getId(), horario.plusMinutes(30));
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(conflito))
                .andExpect(status().isConflict());

        String horarioLivre = corpoProcedimento(segundaInternacao, segundoCirurgiao.getId(),
                segundaSala.getId(), horario);
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(horarioLivre))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.salaCirurgicaNome").value("Sala 2"));
    }

    @Test
    void cirurgiaSemSalaEhRejeitada() throws Exception {
        long id = registrarInternacao(paciente.getId(), quarto.getId());
        String corpo = "{\"internacaoId\":" + id + ",\"cirurgiaoId\":" + cirurgiao.getId()
                + ",\"descricao\":\"Teste\",\"dataHora\":\"" + LocalDateTime.now().plusDays(5) + "\"}";
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isBadRequest());
    }

    @Test
    void consultaNaoPodeSobreporCirurgiaDoPaciente() throws Exception {
        long id = registrarInternacao(paciente.getId(), quarto.getId());
        LocalDateTime horario = LocalDate.now().plusDays(5).atTime(14, 0);
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoProcedimento(id, cirurgiao.getId(), sala.getId(), horario)))
                .andExpect(status().isCreated());
        mvc.perform(post("/consultas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoConsulta(horario.plusMinutes(30))))
                .andExpect(status().isConflict());
        mvc.perform(post("/consultas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoConsulta(horario.plusHours(2))))
                .andExpect(status().isCreated());
    }

    @Test
    void cirurgiaNaoPodeSobreporConsultaDoPaciente() throws Exception {
        long id = registrarInternacao(paciente.getId(), quarto.getId());
        LocalDateTime horario = LocalDate.now().plusDays(5).atTime(0, 10);
        mvc.perform(post("/consultas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoConsulta(horario.minusMinutes(20))))
                .andExpect(status().isCreated());
        mvc.perform(post("/procedimentos").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(corpoProcedimento(id, cirurgiao.getId(), sala.getId(), horario)))
                .andExpect(status().isConflict());
    }

    @Test
    void doutorNaoCadastraSalaSemCsrf() throws Exception {
        mvc.perform(post("/salas-cirurgicas").contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Sala sem token\"}")).andExpect(status().isForbidden());
    }

    @Test
    @WithMockUser(roles = "PACIENTE")
    void pacienteNaoGerenciaSalas() throws Exception {
        mvc.perform(get("/salas-cirurgicas")).andExpect(status().isForbidden());
        mvc.perform(post("/salas-cirurgicas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Sala indevida\"}")).andExpect(status().isForbidden());
    }

    @Test
    void doutorCadastraSalaComCsrf() throws Exception {
        mvc.perform(post("/salas-cirurgicas").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"Sala nova\"}")).andExpect(status().isCreated());
        mvc.perform(get("/salas-cirurgicas")).andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));
    }

    private String corpoConsulta(LocalDateTime horario) {
        return "{\"pacienteId\":" + paciente.getId() + ",\"profissionalId\":" + medico.getId()
                + ",\"data\":\"" + horario.toLocalDate() + "\",\"horario\":\"" + horario.toLocalTime()
                + "\",\"motivo\":\"Teste\",\"tipo\":\"ROTINA\"}";
    }

    private String corpoProcedimento(Long internacaoId, Long cirurgiaoId,
            Long salaId, LocalDateTime dataHora) {
        return "{\"internacaoId\":" + internacaoId + ",\"cirurgiaoId\":" + cirurgiaoId
                + ",\"salaCirurgicaId\":" + salaId
                + ",\"descricao\":\"Procedimento teste\",\"dataHora\":\""
                + dataHora + "\"}";
    }

    private long registrarInternacao(Long pacienteId, Long quartoId) throws Exception {
        String json = corpoInternacao(pacienteId, quartoId);
        String resposta = mvc.perform(post("/internacoes").with(csrf()).contentType(MediaType.APPLICATION_JSON)
                .content(json)).andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
        return extrairPrimeiroId(resposta);
    }

    private long procedimentoIdPorInternacao(Long internacaoId) throws Exception {
        String resposta = mvc.perform(get("/procedimentos/internacao/{id}", internacaoId))
                .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        return extrairPrimeiroId(resposta);
    }

    private long extrairPrimeiroId(String json) {
        java.util.regex.Matcher matcher = java.util.regex.Pattern
                .compile("\\\"id\\\"\\s*:\\s*(\\d+)")
                .matcher(json);
        if (!matcher.find()) {
            throw new IllegalStateException("A resposta não contém um id: " + json);
        }
        return Long.parseLong(matcher.group(1));
    }

    private String corpoInternacao(Long pacienteId, Long quartoId) {
        return "{\"pacienteId\":" + pacienteId + ",\"profissionalId\":" + medico.getId()
                + ",\"quartoId\":" + quartoId + ",\"dataEntrada\":\"" + LocalDate.now()
                + "\",\"dataPrevistaAlta\":\"" + LocalDate.now().plusDays(10) + "\"}";
    }
}
