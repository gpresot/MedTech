package com.example.MedTech.service;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.function.Predicate;

import org.springframework.stereotype.Service;

import com.example.MedTech.enums.StatusProcedimento;
import com.example.MedTech.exception.AtendimentoIndisponivelException;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.ProcedimentoCirurgico;
import com.example.MedTech.repository.ConsultaRepository;
import com.example.MedTech.repository.ProcedimentoCirurgicoRepository;
import com.example.MedTech.util.IntervalosAgenda;

@Service
public class DisponibilidadeAtendimento {

    private final ConsultaRepository consultas;
    private final ProcedimentoCirurgicoRepository procedimentos;

    public DisponibilidadeAtendimento(ConsultaRepository consultas,
            ProcedimentoCirurgicoRepository procedimentos) {
        this.consultas = consultas;
        this.procedimentos = procedimentos;
    }

    public void verificar(Long pacienteId, Long profissionalId, LocalDateTime inicio,
            Duration duracao, Long consultaIgnorada) {
        Predicate<Consulta> conflitoConsulta = c -> !Objects.equals(c.getId(), consultaIgnorada)
                && c.ocupaAgenda() && IntervalosAgenda.sobrepostos(
                        c.getDataHoraPrevista(), IntervalosAgenda.CONSULTA, inicio, duracao);
        Predicate<ProcedimentoCirurgico> conflitoCirurgia = p ->
                p.getStatus() != StatusProcedimento.CANCELADO
                && IntervalosAgenda.sobrepostos(p.getDataHora(), IntervalosAgenda.CIRURGIA, inicio, duracao);

        if (consultas.findByProfissionalIdOrderByDataDescHorarioDesc(profissionalId).stream().anyMatch(conflitoConsulta)
                || procedimentos.findByCirurgiaoIdOrderByDataHoraDesc(profissionalId).stream().anyMatch(conflitoCirurgia)) {
            throw new AtendimentoIndisponivelException("O profissional já possui um atendimento nesse horário (" + inicio + ").");
        }
        if (consultas.findByPacienteIdOrderByDataDescHorarioDesc(pacienteId).stream().anyMatch(conflitoConsulta)
                || procedimentos.findByInternacaoPacienteIdOrderByDataHoraDesc(pacienteId).stream().anyMatch(conflitoCirurgia)) {
            throw new AtendimentoIndisponivelException("O paciente já possui um atendimento nesse horário (" + inicio + ").");
        }
    }
}
