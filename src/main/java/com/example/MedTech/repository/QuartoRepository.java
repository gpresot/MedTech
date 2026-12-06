package com.example.MedTech.repository;

import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.MedTech.model.Quarto;

import jakarta.persistence.LockModeType;

@Repository
public interface QuartoRepository extends JpaRepository<Quarto, Long> {

    boolean existsByNumero(int numero);

    boolean existsByNumeroAndIdNot(int numero, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT q FROM Quarto q WHERE q.id = :id")
    Optional<Quarto> findByIdParaAtualizar(@Param("id") Long id);
}
