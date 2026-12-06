package com.example.MedTech.model;

import java.time.LocalDate;
import java.time.LocalTime;

import com.example.MedTech.enums.Especialidade;
import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.enums.TipoConsulta;
import com.example.MedTech.exception.RegraNegocioException;

import com.example.MedTech.validation.CompatibilidadeProfissional;

import jakarta.persistence.DiscriminatorValue;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;

@Entity
@DiscriminatorValue("ROTINA")
public class ConsultaRotina extends Consulta {

    @Enumerated(EnumType.STRING)
    private Especialidade especialidadeEncaminhada;

    public ConsultaRotina() {
    }

    public ConsultaRotina(Paciente paciente, Profissional profissional, LocalDate data,
            LocalTime horario, String motivo, String observacoesMedicas) {
        super(paciente, profissional, data, horario, motivo, observacoesMedicas);
    }

    @Override
    public void validarAtendimento() {
        super.validarAtendimento();
        CompatibilidadeProfissional.exigirClinicoGeral(getProfissional());
    }

    @Override
    public TipoConsulta getTipo() {
        return TipoConsulta.ROTINA;
    }

    public void encaminhar(Especialidade especialidade) {
        if (especialidade == null) {
            throw new RegraNegocioException("Informe a especialidade do encaminhamento.");
        }
        if (getStatus() != StatusConsulta.EM_ATENDIMENTO && getStatus() != StatusConsulta.CONCLUIDA) {
            throw new RegraNegocioException(
                    "O encaminhamento só pode ser feito durante ou após o atendimento.");
        }
        this.especialidadeEncaminhada = especialidade;
    }

    public Especialidade getEspecialidadeEncaminhada() {
        return especialidadeEncaminhada;
    }
}
