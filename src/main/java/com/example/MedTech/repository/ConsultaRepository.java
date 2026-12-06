package com.example.MedTech.repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.example.MedTech.enums.StatusConsulta;
import com.example.MedTech.model.Consulta;
import com.example.MedTech.model.Paciente;
import com.example.MedTech.model.Profissional;

import jakarta.persistence.LockModeType;

@Repository
public interface ConsultaRepository extends JpaRepository<Consulta, Long> {

    List<Consulta> findByPacienteIdOrderByDataDescHorarioDesc(Long pacienteId);

    List<Consulta> findByProfissionalIdOrderByDataDescHorarioDesc(Long profissionalId);

    List<Consulta> findByStatus(StatusConsulta status);

    /** Usado pelos indicadores: traz o profissional junto, sem uma consulta por linha. */
    @Query("SELECT c FROM Consulta c JOIN FETCH c.profissional")
    List<Consulta> findAllComProfissional();

    boolean existsByPacienteId(Long pacienteId);

    boolean existsByProfissionalId(Long profissionalId);

    /** Consultas do profissional no dia (qualquer situação); o serviço decide quais ocupam a agenda. */
    List<Consulta> findByProfissionalIdAndData(Long profissionalId, LocalDate data);

    /** Consultas do paciente no dia (qualquer situação); o serviço decide quais ocupam a agenda. */
    List<Consulta> findByPacienteIdAndData(Long pacienteId, LocalDate data);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Profissional p WHERE p.id = :id")
    Optional<Profissional> buscarProfissionalParaAgendar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT p FROM Paciente p WHERE p.id = :id")
    Optional<Paciente> buscarPacienteParaAgendar(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT c FROM Consulta c WHERE c.id = :id")
    Optional<Consulta> buscarParaAtualizar(@Param("id") Long id);
}
