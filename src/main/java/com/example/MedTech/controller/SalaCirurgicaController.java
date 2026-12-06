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

    @GetMapping
    public List<SalaCirurgicaResponse> listar() {
        return salaService.listarAtivas();
    }

    @PostMapping
    public ResponseEntity<SalaCirurgicaResponse> cadastrar(
            @Valid @RequestBody SalaCirurgicaRequest request) {
        return ResponseEntity.status(HttpStatus.CREATED).body(salaService.cadastrar(request));
    }
}
