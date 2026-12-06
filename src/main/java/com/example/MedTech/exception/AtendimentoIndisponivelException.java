package com.example.MedTech.exception;

import java.time.LocalDate;
import java.time.LocalTime;

public class AtendimentoIndisponivelException extends RegraNegocioException {

    public AtendimentoIndisponivelException(String mensagem) {
        super(mensagem);
    }

    public static AtendimentoIndisponivelException profissionalOcupado(LocalDate data, LocalTime horario) {
        return new AtendimentoIndisponivelException(
                "O profissional já possui uma consulta nesse horário (" + data + " " + horario + ").");
    }

    public static AtendimentoIndisponivelException pacienteOcupado(LocalDate data, LocalTime horario) {
        return new AtendimentoIndisponivelException(
                "O paciente já possui uma consulta nesse horário (" + data + " " + horario + ").");
    }
}
