package com.example.MedTech.controller;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.MedTech.dto.ConsultaRequest;
import com.example.MedTech.dto.ConsultaResponse;
import com.example.MedTech.dto.ConsultasRealizadasResponse;
import com.example.MedTech.dto.ObservacoesRequest;
import com.example.MedTech.enums.CriterioOrdenacaoConsulta;
import com.example.MedTech.enums.PrioridadeAtendimento;
import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.dto.EncaminhamentoRequest;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.service.ConsultaService;
import com.example.MedTech.util.FiltrosConsulta;
import com.example.MedTech.util.OrdenacaoConsulta;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/consultas")
public class ConsultaController {

    private final ConsultaService consultaService;

    public ConsultaController(ConsultaService consultaService) {
        this.consultaService = consultaService;
    }

    /**
     * Lista consultas. Todos os parâmetros são opcionais e se combinam: filtros
     * {@code status}, {@code tipo}, {@code pacienteId}, {@code profissionalId},
     * {@code prioridade} e período {@code de}/{@code ate} (AAAA-MM-DD, inclusivos);
     * ordenação {@code ordenarPor} (DATA_HORA, PRIORIDADE, PACIENTE, PROFISSIONAL,
     * STATUS) com {@code inverter=true} para a ordem contrária. Sem {@code ordenarPor},
     * emergências saem na ordem da fila (prioridade mais alta, depois a mais antiga).
     */
    @GetMapping
    public List<ConsultaResponse> listar(@RequestParam(required = false) StatusConsulta status,
            @RequestParam(required = false) TipoConsulta tipo,
            @RequestParam(required = false) Long pacienteId,
            @RequestParam(required = false) Long profissionalId,
            @RequestParam(required = false) PrioridadeAtendimento prioridade,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate,
            @RequestParam(required = false) CriterioOrdenacaoConsulta ordenarPor,
            @RequestParam(defaultValue = "false") boolean inverter) {
        Comparator<Consulta> ordem = null;
        if (ordenarPor != null) {
            ordem = OrdenacaoConsulta.de(ordenarPor, inverter);
        } else if (tipo == TipoConsulta.EMERGENCIA) {
            ordem = OrdenacaoConsulta.FILA_EMERGENCIA;
        }
        return consultaService.listar(
                FiltrosConsulta.montar(status, tipo, pacienteId, profissionalId, de, ate, prioridade),
                ordem);
    }

    /** Consultas realizadas (concluídas) no período; {@code de}/{@code ate} opcionais e inclusivos. */
    @GetMapping("/indicadores/realizadas")
    public ConsultasRealizadasResponse realizadas(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate de,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate ate) {
        return consultaService.consultasRealizadas(de, ate);
    }

    @GetMapping("/{id}")
    public ConsultaResponse buscar(@PathVariable Long id) {
        return consultaService.buscar(id);
    }

    @GetMapping("/paciente/{pacienteId}")
    public List<ConsultaResponse> listarPorPaciente(@PathVariable Long pacienteId) {
        return consultaService.listarPorPaciente(pacienteId);
    }

    @GetMapping("/profissional/{profissionalId}")
    public List<ConsultaResponse> listarPorProfissional(@PathVariable Long profissionalId) {
        return consultaService.listarPorProfissional(profissionalId);
    }

    @PostMapping
    public ResponseEntity<ConsultaResponse> agendar(@Valid @RequestBody ConsultaRequest req) {
        return ResponseEntity.status(HttpStatus.CREATED).body(consultaService.agendar(req));
    }

    @PutMapping("/{id}")
    public ConsultaResponse atualizar(@PathVariable Long id,
            @Valid @RequestBody ConsultaRequest req) {
        return consultaService.atualizar(id, req);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> cancelar(@PathVariable Long id) {
        consultaService.cancelar(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/iniciar")
    public ConsultaResponse iniciar(@PathVariable Long id) {
        return consultaService.iniciar(id);
    }

    @PostMapping("/{id}/encaminhar")
    public ConsultaResponse encaminhar(@PathVariable Long id,
            @Valid @RequestBody EncaminhamentoRequest req) {
        return consultaService.encaminhar(id, req.especialidade());
    }

    @PostMapping("/{id}/confirmar")
    public ConsultaResponse confirmar(@PathVariable Long id) {
        return consultaService.confirmar(id);
    }

    @PostMapping("/{id}/nao-compareceu")
    public ConsultaResponse registrarNaoComparecimento(@PathVariable Long id) {
        return consultaService.registrarNaoComparecimento(id);
    }

    @PostMapping("/{id}/concluir")
    public ConsultaResponse concluir(@PathVariable Long id,
            @Valid @RequestBody ObservacoesRequest req) {
        return consultaService.concluir(id, req.observacoes());
    }
}
