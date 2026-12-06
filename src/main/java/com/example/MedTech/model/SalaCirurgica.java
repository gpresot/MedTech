package com.example.MedTech.model;

import com.example.MedTech.exception.RegraNegocioException;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "salas_cirurgicas")
public class SalaCirurgica {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String nome;

    @Column(nullable = false)
    private boolean ativa = true;

    public SalaCirurgica() {
    }

    public SalaCirurgica(String nome) {
        if (nome == null || nome.isBlank()) {
            throw new RegraNegocioException("Informe o nome da sala cirúrgica.");
        }
        this.nome = nome.trim();
    }

    public void renomear(String novoNome) {
        if (novoNome == null || novoNome.isBlank()) {
            throw new RegraNegocioException("Informe o nome da sala cirúrgica.");
        }
        this.nome = novoNome.trim();
    }

    public void desativar() {
        if (!ativa) {
            throw new RegraNegocioException("A sala cirúrgica já está inativa.");
        }
        this.ativa = false;
    }

    public void ativar() {
        if (ativa) {
            throw new RegraNegocioException("A sala cirúrgica já está ativa.");
        }
        this.ativa = true;
    }

    public Long getId() { return id; }
    public String getNome() { return nome; }
    public boolean isAtiva() { return ativa; }
}
