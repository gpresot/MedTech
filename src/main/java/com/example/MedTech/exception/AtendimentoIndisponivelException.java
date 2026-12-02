package com.example.MedTech.exception;

import java.time.LocalDate;
import java.time.LocalTime;

/**
 * O atendimento não pode ser marcado porque o profissional ou o paciente já
 * está ocupado no horário pedido.
 *
 * É uma {@link RegraNegocioException}: continua virando HTTP 409 no
 * {@code GlobalExceptionHandler}, mas permite tratar o conflito de agenda em
 * separado das demais regras de negócio.
 */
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
