package com.example.MedTech.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.MedTech.model.SalaCirurgica;

@Repository
public interface SalaCirurgicaRepository extends JpaRepository<SalaCirurgica, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    List<SalaCirurgica> findByAtivaTrueOrderByNomeAsc();
}
