package com.NexGen.nutriiftm.repository;

import com.NexGen.nutriiftm.model.CooperativaDocumento;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CooperativaDocumentoRepository extends JpaRepository<CooperativaDocumento, Long> {

    @EntityGraph(attributePaths = {"adicionadoPor"})
    List<CooperativaDocumento> findAllByCooperativaCooCodigoOrderByCriadoEmDesc(Long cooperativaId);
}
