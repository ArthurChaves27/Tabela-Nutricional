package com.NexGen.nutriiftm.repository;

import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Notificacao.StatusConvite;
import com.NexGen.nutriiftm.model.Notificacao.Tipo;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface NotificacaoRepository extends JpaRepository<Notificacao, Long> {

    @EntityGraph(attributePaths = {"remetente", "cooperativa"})
    List<Notificacao> findTop100ByDestinatarioUsuCodigoOrderByCriadaEmDesc(Long destinatarioId);

    @EntityGraph(attributePaths = {"remetente", "cooperativa"})
    List<Notificacao> findTop5ByDestinatarioUsuCodigoOrderByCriadaEmDesc(Long destinatarioId);

    long countByDestinatarioUsuCodigoAndLidaFalse(Long destinatarioId);

    boolean existsByDestinatarioUsuCodigoAndCooperativaCooCodigoAndTipoAndStatusConvite(
            Long destinatarioId, Long cooperativaId, Tipo tipo, StatusConvite statusConvite);

    Optional<Notificacao> findByNotCodigoAndDestinatarioUsuCodigo(Long codigo, Long destinatarioId);

    List<Notificacao> findAllByDestinatarioUsuCodigoAndLidaFalse(Long destinatarioId);   
}
