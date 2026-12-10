package com.NexGen.nutriiftm.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import com.NexGen.nutriiftm.model.Cooperativa;

import java.util.List;
import java.util.Optional;

@Repository
public interface CooperativaRepository extends JpaRepository<Cooperativa, Long> {
    List<Cooperativa> findAllByDonoUsuCodigoOrderByCooNomeAsc(Long usuCodigo);

    Optional<Cooperativa> findByCooCodigoAndDono_FirebaseUid(Long cooCodigo, String firebaseUid);

    @Query("""
            SELECT DISTINCT c FROM Cooperativa c
            LEFT JOIN c.membros m
            WHERE c.dono.usuCodigo = :usuarioId OR m.usuCodigo = :usuarioId
            ORDER BY c.cooNome
            """)
    List<Cooperativa> findAllVisiveisParaUsuario(@Param("usuarioId") Long usuarioId);

    @Query("""
            SELECT DISTINCT c FROM Cooperativa c
            LEFT JOIN c.membros m
            WHERE c.cooCodigo = :cooperativaId
              AND (c.dono.usuCodigo = :usuarioId OR m.usuCodigo = :usuarioId)
            """)
    @EntityGraph(attributePaths = {"dono", "membros"})
    Optional<Cooperativa> findVisivelParaUsuario(
            @Param("cooperativaId") Long cooperativaId,
            @Param("usuarioId") Long usuarioId);

    boolean existsByCooCNPJ(String cooCNPJ);
}
