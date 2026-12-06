package com.example.MedTech.util;

import java.time.Duration;
import java.time.LocalDateTime;

public final class IntervalosAgenda {
    public static final Duration CONSULTA = Duration.ofMinutes(30);
    public static final Duration CIRURGIA = Duration.ofHours(2);

    private IntervalosAgenda() {}

    public static boolean sobrepostos(LocalDateTime inicioA, Duration duracaoA,
            LocalDateTime inicioB, Duration duracaoB) {
        return inicioA != null && inicioB != null
                && inicioA.isBefore(inicioB.plus(duracaoB))
                && inicioB.isBefore(inicioA.plus(duracaoA));
    }
}
