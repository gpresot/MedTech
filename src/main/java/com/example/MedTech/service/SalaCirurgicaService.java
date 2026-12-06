package com.example.MedTech.service;

import java.util.List;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import com.example.MedTech.dto.SalaCirurgicaRequest;
import com.example.MedTech.dto.SalaCirurgicaResponse;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.SalaCirurgica;
import com.example.MedTech.repository.SalaCirurgicaRepository;

@Service
@Transactional
public class SalaCirurgicaService {

    private final SalaCirurgicaRepository salaRepository;

    public SalaCirurgicaService(SalaCirurgicaRepository salaRepository) {
        this.salaRepository = salaRepository;
    }

    @Transactional(readOnly = true)
    public List<SalaCirurgicaResponse> listarAtivas() {
        return salaRepository.findByAtivaTrueOrderByNomeAsc().stream()
                .map(SalaCirurgicaResponse::de).toList();
    }

    public SalaCirurgicaResponse cadastrar(SalaCirurgicaRequest request) {
        String nome = request.nome().trim();
        if (salaRepository.existsByNomeIgnoreCase(nome)) {
            throw new RegraNegocioException("Já existe uma sala cirúrgica com esse nome.");
        }
        return SalaCirurgicaResponse.de(salaRepository.save(new SalaCirurgica(nome)));
    }
}
