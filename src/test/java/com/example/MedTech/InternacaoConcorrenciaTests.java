package com.example.MedTech;

import java.time.LocalDate;
import java.util.concurrent.Callable;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import com.example.MedTech.dto.InternacaoRequest;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Quarto;
import com.example.MedTech.repository.InternacaoRepository;
import com.example.MedTech.repository.PacienteRepository;
import com.example.MedTech.repository.ProfissionalRepository;
import com.example.MedTech.repository.QuartoRepository;
import com.example.MedTech.service.InternacaoService;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:internacao_concorrencia;MODE=PostgreSQL;DB_CLOSE_DELAY=-1;LOCK_TIMEOUT=5000",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "spring.jpa.show-sql=false",
    "logging.level.org.springframework.security=WARN"
})
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class InternacaoConcorrenciaTests {

    @Autowired
    private PacienteRepository pacienteRepository;

    @Autowired
    private ProfissionalRepository profissionalRepository;

    @Autowired
    private QuartoRepository quartoRepository;

    @Autowired
    private InternacaoRepository internacaoRepository;

    @Autowired
    private InternacaoService internacaoService;

    @Autowired
    private PlatformTransactionManager transacoes;

    @Autowired private com.example.MedTech.repository.SalaCirurgicaRepository salaRepository;
    @Autowired private com.example.MedTech.repository.ProcedimentoCirurgicoRepository procedimentoRepository;
    @Autowired private com.example.MedTech.service.ProcedimentoCirurgicoService cirurgiaService;
    @Autowired private com.example.MedTech.service.ConsultaService consultaService;

    private Long pacienteId;
    private Long outroPacienteId;
    private Long medicoId;
    private Long quartoId;
    private Long outroQuartoId;

    @BeforeEach
    void preparar() {
        new TransactionTemplate(transacoes).executeWithoutResult(status -> {
            pacienteId = pacienteRepository.save(new Paciente("Paciente um", "11111111111",
                    LocalDate.of(1990, 1, 1), "31999990001", "Rua A", "um@teste.com")).getId();
            outroPacienteId = pacienteRepository.save(new Paciente("Paciente dois", "22222222222",
                    LocalDate.of(1990, 1, 1), "31999990002", "Rua B", "dois@teste.com")).getId();
            medicoId = profissionalRepository.save(new MedicoClinicoGeral("Médico", "33333333333",
                    "medico@teste.com", "31999990003", "CRM111")).getId();
            quartoId = quartoRepository.save(new Quarto(101, 1, 1)).getId();
            outroQuartoId = quartoRepository.save(new Quarto(102, 1, 2)).getId();
        });
    }

    @Test
    void duasEntradasDoMesmoPacienteNaoCriamDuasInternacoes() throws Exception {
        int sucessos = executarJuntas(
                () -> internacaoService.registrarEntrada(requisicao(pacienteId, quartoId)),
                () -> internacaoService.registrarEntrada(requisicao(pacienteId, outroQuartoId)));

        assertEquals(1, sucessos);
        assertEquals(1, internacaoRepository.count());
        int ocupacao = quartoRepository.findById(quartoId).orElseThrow().getOcupacaoAtual()
                + quartoRepository.findById(outroQuartoId).orElseThrow().getOcupacaoAtual();
        assertEquals(1, ocupacao);
    }

    @Test
    void duasEntradasNaoDisputamAUltimaVaga() throws Exception {
        int sucessos = executarJuntas(
                () -> internacaoService.registrarEntrada(requisicao(pacienteId, quartoId)),
                () -> internacaoService.registrarEntrada(requisicao(outroPacienteId, quartoId)));

        assertEquals(1, sucessos);
        assertEquals(1, internacaoRepository.count());
        assertEquals(1, quartoRepository.findById(quartoId).orElseThrow().getOcupacaoAtual());
    }

    @Test
    void duasAltasDaMesmaInternacaoLiberamSomenteUmaVaga() throws Exception {
        Long id = internacaoService.registrarEntrada(requisicao(pacienteId, outroQuartoId)).id();
        Long outraId = internacaoService.registrarEntrada(requisicao(outroPacienteId, outroQuartoId)).id();

        int sucessos = executarJuntas(
                () -> internacaoService.registrarAlta(id, LocalDate.now()),
                () -> internacaoService.registrarAlta(id, LocalDate.now()));

        assertEquals(1, sucessos);
        assertEquals(1, quartoRepository.findById(outroQuartoId).orElseThrow().getOcupacaoAtual());
        assertFalse(internacaoService.buscar(id).ativa());
        assertTrue(internacaoService.buscar(outraId).ativa());
    }

    @Test
    void duasCirurgiasNaoReservamAMesmaSalaSimultaneamente() throws Exception {
        Long primeira = internacaoService.registrarEntrada(requisicao(pacienteId, quartoId)).id();
        Long segunda = internacaoService.registrarEntrada(requisicao(outroPacienteId, outroQuartoId)).id();
        Long cirurgiao1 = profissionalRepository.save(new com.example.MedTech.model.Cirurgiao(
                "Cirurgião A", "44444444444", "a@teste.com", "31999990004", "CRM444")).getId();
        Long cirurgiao2 = profissionalRepository.save(new com.example.MedTech.model.Cirurgiao(
                "Cirurgião B", "55555555555", "b@teste.com", "31999990005", "CRM555")).getId();
        Long sala = salaRepository.save(new com.example.MedTech.model.SalaCirurgica("Sala teste")).getId();
        var quando = LocalDate.now().plusDays(3).atTime(14, 0);
        int sucessos = executarJuntas(
                () -> cirurgiaService.agendar(new com.example.MedTech.dto.ProcedimentoRequest(
                        primeira, cirurgiao1, "Cirurgia A", quando, null, null, sala)),
                () -> cirurgiaService.agendar(new com.example.MedTech.dto.ProcedimentoRequest(
                        segunda, cirurgiao2, "Cirurgia B", quando, null, null, sala)));
        assertEquals(1, sucessos);
        assertEquals(1, procedimentoRepository.count());
    }

    @Test
    void consultaECirurgiaSimultaneasDoMesmoPacienteNaoPassamJuntas() throws Exception {
        Long internacao = internacaoService.registrarEntrada(requisicao(pacienteId, quartoId)).id();
        Long cirurgiao = profissionalRepository.save(new com.example.MedTech.model.Cirurgiao(
                "Cirurgião A", "44444444444", "a@teste.com", "31999990004", "CRM444")).getId();
        Long sala = salaRepository.save(new com.example.MedTech.model.SalaCirurgica("Sala teste")).getId();
        var quando = LocalDate.now().plusDays(3).atTime(14, 0);
        int sucessos = executarJuntas(
                () -> cirurgiaService.agendar(new com.example.MedTech.dto.ProcedimentoRequest(
                        internacao, cirurgiao, "Cirurgia", quando, null, null, sala)),
                () -> consultaService.agendar(new com.example.MedTech.dto.ConsultaRequest(
                        pacienteId, medicoId, quando.toLocalDate(), quando.toLocalTime(),
                        "Consulta", null, com.example.MedTech.enums.TipoConsulta.ROTINA, null, null)));
        assertEquals(1, sucessos);
    }

    private InternacaoRequest requisicao(Long paciente, Long quarto) {
        return new InternacaoRequest(paciente, medicoId, quarto,
                LocalDate.now(), LocalDate.now().plusDays(5), null);
    }

    private int executarJuntas(Runnable primeira, Runnable segunda) throws Exception {
        ExecutorService executor = Executors.newFixedThreadPool(2);
        CountDownLatch prontas = new CountDownLatch(2);
        CountDownLatch iniciar = new CountDownLatch(1);
        try {
            Future<Boolean> resultado1 = executor.submit(tarefa(primeira, prontas, iniciar));
            Future<Boolean> resultado2 = executor.submit(tarefa(segunda, prontas, iniciar));
            assertTrue(prontas.await(5, TimeUnit.SECONDS));
            iniciar.countDown();
            int sucessos = 0;
            if (resultado1.get(15, TimeUnit.SECONDS)) {
                sucessos++;
            }
            if (resultado2.get(15, TimeUnit.SECONDS)) {
                sucessos++;
            }
            return sucessos;
        } finally {
            executor.shutdownNow();
        }
    }

    private Callable<Boolean> tarefa(Runnable operacao, CountDownLatch prontas, CountDownLatch iniciar) {
        return () -> {
            prontas.countDown();
            if (!iniciar.await(5, TimeUnit.SECONDS)) {
                throw new IllegalStateException("As operações não iniciaram juntas.");
            }
            try {
                operacao.run();
                return true;
            } catch (RegraNegocioException erro) {
                return false;
            }
        };
    }
}
