package com.NexGen.nutriiftm.repository;

import com.NexGen.nutriiftm.model.CooperativaEvento;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CooperativaEventoRepository extends JpaRepository<CooperativaEvento, Long> {

    @EntityGraph(attributePaths = {"cooperativa", "cooperativa.dono", "cooperativa.membros", "criadoPor"})
    List<CooperativaEvento> findByDataHoraBetweenAndNotificacaoEnviadaFalse(
            LocalDateTime inicio, LocalDateTime fim);

    @EntityGraph(attributePaths = {"criadoPor"})
    List<CooperativaEvento> findAllByCooperativaCooCodigoOrderByDataHoraAsc(Long cooperativaId);
}
