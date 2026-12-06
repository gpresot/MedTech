package com.example.MedTech.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import com.example.MedTech.dto.SalaCirurgicaRequest;
import com.example.MedTech.dto.SalaCirurgicaResponse;
import com.example.MedTech.service.SalaCirurgicaService;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/salas-cirurgicas")
public class SalaCirurgicaController {

    private final SalaCirurgicaService salaService;

    public SalaCirurgicaController(SalaCirurgicaService salaService) {
        this.salaService = salaService;
    }

    /** Por padrão lista só as ativas; {@code ?todas=true} inclui as inativas. */
    @GetMapping
    public List<SalaCirurgicaResponse> listar(@RequestParam(defaultValue = "false") boolean todas) {
        return todas ? salaService.listarTodas() : salaService.listarAtivas();
    }

    @PostMapping
    public ResponseEntity<SalaCirurgicaResponse> cadastrar(
            @Valid @RequestBody SalaCirurgicaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salaService.cadastrar(request));
    }

    @PutMapping("/{id}")
    public SalaCirurgicaResponse atualizar(@PathVariable Long id,
            @Valid @RequestBody SalaCirurgicaRequest request) {
        return salaService.atualizar(id, request);
    }

    @PostMapping("/{id}/desativar")
    public SalaCirurgicaResponse desativar(@PathVariable Long id) {
        return salaService.desativar(id);
    }

    @PostMapping("/{id}/ativar")
    public SalaCirurgicaResponse ativar(@PathVariable Long id) {
        return salaService.ativar(id);
    }
}
