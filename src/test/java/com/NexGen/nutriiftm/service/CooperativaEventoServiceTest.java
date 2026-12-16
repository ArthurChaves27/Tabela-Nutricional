package com.NexGen.nutriiftm.service;

import static org.mockito.ArgumentMatchers.any;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.CooperativaEvento;
import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.CooperativaEventoRepository;
import com.NexGen.nutriiftm.repository.NotificacaoRepository;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class CooperativaEventoServiceTest {

    @Test
    void notificaTodosOsParticipantesNoDiaDoEvento() {
        CooperativaEventoRepository eventoRepository = mock(CooperativaEventoRepository.class);
        NotificacaoRepository notificacaoRepository = mock(NotificacaoRepository.class);
        CooperativaEventoService service =
                new CooperativaEventoService(eventoRepository, notificacaoRepository);

        Usuario administrador = usuario(1L, "Administrador");
        Usuario participante = usuario(2L, "Participante");
        Cooperativa cooperativa = new Cooperativa();
        cooperativa.setCooCodigo(10L);
        cooperativa.setDono(administrador);
        cooperativa.setMembros(Set.of(participante));

        CooperativaEvento evento = new CooperativaEvento();
        evento.setCooperativa(cooperativa);
        evento.setCriadoPor(administrador);
        evento.setTitulo("Reunião mensal");
        evento.setDataHora(LocalDateTime.now());

        when(eventoRepository.findByDataHoraBetweenAndNotificacaoEnviadaFalse(
                any(LocalDateTime.class), any(LocalDateTime.class)))
                .thenReturn(List.of(evento));

        service.notificarEventosDoDia();

        ArgumentCaptor<Notificacao> notificacaoCaptor =
                ArgumentCaptor.forClass(Notificacao.class);
        verify(notificacaoRepository, org.mockito.Mockito.times(2))
                .save(notificacaoCaptor.capture());
        verify(eventoRepository).save(evento);
        assertTrue(evento.isNotificacaoEnviada());
        assertTrue(notificacaoCaptor.getAllValues().stream()
                .allMatch(notificacao ->
                        notificacao.getTipo() == Notificacao.Tipo.EVENTO_COOPERATIVA
                                && "Hoje: Reunião mensal".equals(notificacao.getMensagem())));
    }

    private Usuario usuario(Long codigo, String nome) {
        Usuario usuario = new Usuario();
        usuario.setUsuCodigo(codigo);
        usuario.setFirebaseUid("uid-" + codigo);
        usuario.setNome(nome);
        usuario.setEmail(nome.toLowerCase() + "@example.com");
        return usuario;
    }
}
