package com.example.MedTech.unit;

import org.junit.jupiter.api.Test;

import com.example.MedTech.enums.StatusQuarto;
import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.exception.QuartoSemVagasException;
import com.example.MedTech.exception.RegraNegocioException;
import com.example.MedTech.model.Quarto;

import static org.junit.jupiter.api.Assertions.*;

class QuartoTest {

    @Test
    void quartoLotadoLancaExcecaoSemAlterarOcupacao() {
        Quarto quarto = new Quarto(101, 1, TipoQuarto.UTI, 1);
        quarto.adicionarPaciente();

        QuartoSemVagasException erro = assertThrows(QuartoSemVagasException.class,
                quarto::adicionarPaciente);

        assertEquals("O quarto 101 não possui vaga disponível.", erro.getMessage());
        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(StatusQuarto.OCUPADO, quarto.getStatus());
        assertFalse(quarto.verificarDisponibilidade());
    }

    @Test
    void manutencaoImpedeInternacaoMesmoComLeitosVazios() {
        Quarto quarto = new Quarto(102, 1, 2);
        quarto.colocarEmManutencao();

        assertThrows(QuartoSemVagasException.class, quarto::adicionarPaciente);
        assertEquals(0, quarto.getOcupacaoAtual());
        assertEquals(0, quarto.vagasDisponiveis());
    }

    @Test
    void removerPacienteLiberaVaga() {
        Quarto quarto = new Quarto(103, 1, 2);
        quarto.adicionarPaciente();
        quarto.adicionarPaciente();
        quarto.removerPaciente();

        assertEquals(1, quarto.getOcupacaoAtual());
        assertEquals(1, quarto.vagasDisponiveis());
        assertEquals(StatusQuarto.DISPONIVEL, quarto.getStatus());
    }

    @Test
    void quartoVazioNaoPodeTerOcupacaoNegativa() {
        Quarto quarto = new Quarto(104, 1, 2);

        assertThrows(RegraNegocioException.class, quarto::removerPaciente);
        assertEquals(0, quarto.getOcupacaoAtual());
    }

    @Test
    void naoPermiteReduzirCapacidadeAbaixoDaOcupacao() {
        Quarto quarto = new Quarto(105, 1, 3);
        quarto.adicionarPaciente();
        quarto.adicionarPaciente();

        assertThrows(RegraNegocioException.class, () -> quarto.atualizarDados(105, 1, 1));
        assertEquals(3, quarto.getCapacidadeMaxima());
        assertEquals(2, quarto.getOcupacaoAtual());
    }

    @Test
    void naoPermiteManutencaoComPacienteInternado() {
        Quarto quarto = new Quarto(106, 1, 2);
        quarto.adicionarPaciente();

        assertThrows(RegraNegocioException.class, quarto::colocarEmManutencao);
        assertEquals(StatusQuarto.DISPONIVEL, quarto.getStatus());
    }

    @Test
    void sairDaManutencaoDevolveAsVagas() {
        Quarto quarto = new Quarto(107, 1, 2);
        quarto.colocarEmManutencao();
        quarto.sairDeManutencao();

        assertTrue(quarto.verificarDisponibilidade());
        assertEquals(2, quarto.vagasDisponiveis());
    }

    @Test
    void capacidadeRespeitaOTipoDoQuarto() {
        assertThrows(RegraNegocioException.class, () -> new Quarto(108, 1, 0));
        assertThrows(RegraNegocioException.class, () -> new Quarto(108, 1, TipoQuarto.UTI, 2));
        assertThrows(RegraNegocioException.class, () -> new Quarto(108, 1, TipoQuarto.APARTAMENTO, 3));
        assertThrows(RegraNegocioException.class, () -> new Quarto(108, 1, TipoQuarto.ENFERMARIA, 7));
    }
}
