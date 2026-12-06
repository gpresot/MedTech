package com.example.MedTech.exception;

public class QuartoSemVagasException extends RegraNegocioException {

    public QuartoSemVagasException(int numero) {
        super("O quarto " + numero + " não possui vaga disponível.");
    }
}
