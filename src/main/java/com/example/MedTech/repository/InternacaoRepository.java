package com.example.MedTech.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.MedTech.model.Internacao;
import com.example.MedTech.model.Paciente;

import jakarta.persistence.LockModeType;

@Repository
public interface InternacaoRepository extends JpaRepository<Internacao, Long> {

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByQuartoId(Long quartoId);

    boolean existsByProfissionalId(Long profissionalId);

    boolean existsByPacienteIdAndDataEfetivaAltaIsNull(Long pacienteId);

    List<Internacao> findByDataEfetivaAltaIsNullOrderByDataEntradaDesc();

    List<Internacao> findByPacienteIdOrderByDataEntradaDesc(Long pacienteId);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Paciente p WHERE p.id = :id")
    Optional<Paciente> buscarPacienteParaInternar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Internacao i WHERE i.id = :id")
    Optional<Internacao> buscarParaAtualizar(@Param("id") Long id);
}
