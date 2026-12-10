package com.NexGen.nutriiftm.repository;

import com.NexGen.nutriiftm.model.CooperativaMensagem;
import java.util.List;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CooperativaMensagemRepository extends JpaRepository<CooperativaMensagem, Long> {

    @EntityGraph(attributePaths = {"autor", "destinatario"})
    @Query("""
            SELECT mensagem FROM CooperativaMensagem mensagem
            WHERE mensagem.cooperativa.cooCodigo = :cooperativaId
              AND (mensagem.destinatario IS NULL
                   OR mensagem.destinatario.usuCodigo = :usuarioId
                   OR mensagem.autor.usuCodigo = :usuarioId)
            ORDER BY mensagem.criadaEm DESC
            """)
    List<CooperativaMensagem> findVisiveisParaUsuario(
            @Param("cooperativaId") Long cooperativaId,
            @Param("usuarioId") Long usuarioId);
}
