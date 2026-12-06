package com.example.MedTech.unit;

import java.util.List;
import java.util.function.Predicate;

import org.junit.jupiter.api.Test;

import com.example.MedTech.enums.StatusQuarto;
import com.example.MedTech.enums.TipoQuarto;
import com.example.MedTech.model.Quarto;
import com.example.MedTech.util.FiltrosQuarto;

import static org.junit.jupiter.api.Assertions.*;

class FiltrosQuartoTest {

    @Test
    void combinarTipoAndarESituacao() {
        Quarto esperado = new Quarto(101, 1, TipoQuarto.APARTAMENTO, 2);
        Quarto outroTipo = new Quarto(102, 1, TipoQuarto.UTI, 1);
        Quarto outroAndar = new Quarto(201, 2, TipoQuarto.APARTAMENTO, 2);
        Quarto manutencao = new Quarto(103, 1, TipoQuarto.APARTAMENTO, 2);
        manutencao.colocarEmManutencao();
        Predicate<Quarto> filtro = FiltrosQuarto.montar(
                StatusQuarto.DISPONIVEL, TipoQuarto.APARTAMENTO, 1);

        List<Quarto> encontrados = List.of(esperado, outroTipo, outroAndar, manutencao)
                .stream().filter(filtro).toList();

        assertEquals(List.of(esperado), encontrados);
    }

    @Test
    void parametrosNulosNaoRestringemALista() {
        Quarto quarto = new Quarto(101, 0, 2);
        quarto.colocarEmManutencao();

        assertTrue(FiltrosQuarto.montar(null, null, null).test(quarto));
        assertTrue(FiltrosQuarto.porAndar(0).test(quarto));
        assertFalse(FiltrosQuarto.porAndar(1).test(quarto));
    }

    @Test
    void disponibilidadeConsideraVagasEManutencao() {
        Quarto parcial = new Quarto(101, 1, 2);
        parcial.adicionarPaciente();
        Quarto lotado = new Quarto(102, 1, 1);
        lotado.adicionarPaciente();
        Quarto manutencao = new Quarto(103, 1, 2);
        manutencao.colocarEmManutencao();

        assertTrue(FiltrosQuarto.disponiveis().test(parcial));
        assertFalse(FiltrosQuarto.disponiveis().test(lotado));
        assertFalse(FiltrosQuarto.disponiveis().test(manutencao));
    }
}
