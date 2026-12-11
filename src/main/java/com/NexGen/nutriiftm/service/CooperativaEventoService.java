package com.NexGen.nutriiftm.service;

import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.CooperativaEvento;
import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.CooperativaEventoRepository;
import com.NexGen.nutriiftm.repository.NotificacaoRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.HashSet;
import java.util.Set;
import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class CooperativaEventoService {

    private final CooperativaEventoRepository eventoRepository;
    private final NotificacaoRepository notificacaoRepository;

    @Scheduled(cron = "0 0 8 * * *")
    @Transactional
    public void notificarEventosDoDia() {
        LocalDate hoje = LocalDate.now();
        LocalDateTime inicio = hoje.atStartOfDay();
        LocalDateTime fim = hoje.atTime(LocalTime.MAX);

        eventoRepository.findByDataHoraBetweenAndNotificacaoEnviadaFalse(inicio, fim)
                .forEach(this::notificarParticipantes);
    }

    private void notificarParticipantes(CooperativaEvento evento) {
        Cooperativa cooperativa = evento.getCooperativa();
        Set<Usuario> participantes = new HashSet<>(cooperativa.getMembros());
        if (cooperativa.getDono() != null) {
            participantes.add(cooperativa.getDono());
        }

        participantes.forEach(participante -> {
            Notificacao notificacao = new Notificacao();
            notificacao.setDestinatario(participante);
            notificacao.setRemetente(evento.getCriadoPor());
            notificacao.setCooperativa(cooperativa);
            notificacao.setTipo(Notificacao.Tipo.EVENTO_COOPERATIVA);
            notificacao.setMensagem("Hoje: " + evento.getTitulo());
            notificacao.setLida(false);
            notificacaoRepository.save(notificacao);
        });
        evento.setNotificacaoEnviada(true);
        eventoRepository.save(evento);
    }
}
