package com.example.MedTech.model;

import java.time.LocalDateTime;

import com.example.MedTech.exception.RegraNegocioException;

import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.MappedSuperclass;

@MappedSuperclass
public abstract class Atendimento {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    public Long getId() {
        return id;
    }

    public abstract Paciente getPaciente();

    public abstract Profissional getProfissional();

    public abstract LocalDateTime getDataHoraPrevista();

    public abstract String getSituacao();

    public abstract void validarAtendimento();

    protected void validarDadosComuns() {
        if (getPaciente() == null || getProfissional() == null) {
            throw new RegraNegocioException(
                    "Todo atendimento deve estar associado a um paciente e a um profissional responsável.");
        }
    }
}
