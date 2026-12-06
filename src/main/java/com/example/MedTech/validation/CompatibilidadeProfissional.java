package com.example.MedTech.validation;

import org.hibernate.Hibernate;

import com.example.MedTech.enums.Especialidade;
import com.example.MedTech.exception.ProfissionalIncompativelException;
import com.example.MedTech.model.Cirurgiao;
import com.example.MedTech.model.MedicoClinicoGeral;
import com.example.MedTech.model.MedicoEspecialista;
import com.example.MedTech.model.Profissional;

public final class CompatibilidadeProfissional {

    private CompatibilidadeProfissional() {
    }

    public static MedicoClinicoGeral exigirClinicoGeral(Profissional profissional) {
        if (desproxiar(profissional) instanceof MedicoClinicoGeral clinico) {
            return clinico;
        }
        throw new ProfissionalIncompativelException(
                "Consultas de rotina exigem um médico clínico geral.");
    }

    public static MedicoEspecialista exigirEspecialista(Profissional profissional,
            Especialidade especialidade) {

        if (!(desproxiar(profissional) instanceof MedicoEspecialista especialista)) {
            throw new ProfissionalIncompativelException(
                    "A consulta especializada exige um médico especialista.");
        }
        if (especialista.getEspecialidade() != especialidade) {
            throw new ProfissionalIncompativelException(
                    "A especialidade do médico não corresponde à consulta.");
        }
        return especialista;
    }

    public static Cirurgiao exigirCirurgiao(Profissional profissional) {
        if (desproxiar(profissional) instanceof Cirurgiao cirurgiao) {
            return cirurgiao;
        }
        throw new ProfissionalIncompativelException(
                "Apenas profissionais do tipo Cirurgião podem ser responsáveis por cirurgias.");
    }

    private static Object desproxiar(Profissional profissional) {
        return profissional == null ? null : Hibernate.unproxy(profissional);
    }
}
