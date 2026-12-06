package com.example.MedTech.repository;

import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import com.example.MedTech.model.SalaCirurgica;

@Repository
public interface SalaCirurgicaRepository extends JpaRepository<SalaCirurgica, Long> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT s FROM SalaCirurgica s WHERE s.id = :id")
    Optional<SalaCirurgica> buscarParaReservar(@Param("id") Long id);

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    List<SalaCirurgica> findAllByOrderByNomeAsc();

    List<SalaCirurgica> findByAtivaTrueOrderByNomeAsc();
}
