package com.NexGen.nutriiftm.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.NexGen.nutriiftm.config.CsrfTokenService;
import com.NexGen.nutriiftm.config.FirebaseWebConfig.FirebaseWeb;
import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.CooperativaDocumento;
import com.NexGen.nutriiftm.model.CooperativaEvento;
import com.NexGen.nutriiftm.model.CooperativaMensagem;
import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.CooperativaMensagemRepository;
import com.NexGen.nutriiftm.repository.CooperativaDocumentoRepository;
import com.NexGen.nutriiftm.repository.CooperativaEventoRepository;
import com.NexGen.nutriiftm.repository.CooperativaRepository;
import com.NexGen.nutriiftm.repository.NotificacaoRepository;
import com.NexGen.nutriiftm.repository.TabelaNutricionalRepository;
import com.NexGen.nutriiftm.repository.UsuarioRepository;
import com.NexGen.nutriiftm.service.OpenCnpjService;
import java.time.LocalDateTime;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.ui.ExtendedModelMap;
import org.springframework.web.servlet.mvc.support.RedirectAttributesModelMap;

class MinhasCooperativasControllerTest {

    private CooperativaRepository cooperativaRepository;
    private CooperativaEventoRepository eventoRepository;
    private CooperativaDocumentoRepository documentoRepository;
    private CooperativaMensagemRepository mensagemRepository;
    private NotificacaoRepository notificacaoRepository;
    private UsuarioRepository usuarioRepository;
    private MinhasCooperativasController controller;

    @BeforeEach
    void configurar() {
        cooperativaRepository = mock(CooperativaRepository.class);
        eventoRepository = mock(CooperativaEventoRepository.class);
        documentoRepository = mock(CooperativaDocumentoRepository.class);
        mensagemRepository = mock(CooperativaMensagemRepository.class);
        notificacaoRepository = mock(NotificacaoRepository.class);
        usuarioRepository = mock(UsuarioRepository.class);
        controller = new MinhasCooperativasController(
                cooperativaRepository,
                eventoRepository,
                documentoRepository,
                mensagemRepository,
                mock(TabelaNutricionalRepository.class),
                notificacaoRepository,
                usuarioRepository,
                mock(OpenCnpjService.class),
                mock(CsrfTokenService.class),
                mock(FirebaseWeb.class));
    }

    @Test
    void administradorEnviaAtividadeENotificacaoAoParticipante() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Usuario participante = usuario(2L, "participante-uid", "Adelson");
        Cooperativa cooperativa = cooperativa(administrador, participante);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, administrador.getFirebaseUid()))
                .thenReturn(Optional.of(cooperativa));

        String resultado = controller.enviarAtividade(
                10L,
                participante.getUsuCodigo(),
                "Revisar a produção da próxima semana.",
                request,
                redirectAttributes);

        ArgumentCaptor<CooperativaMensagem> mensagemCaptor =
                ArgumentCaptor.forClass(CooperativaMensagem.class);
        ArgumentCaptor<Notificacao> notificacaoCaptor =
                ArgumentCaptor.forClass(Notificacao.class);
        verify(mensagemRepository).save(mensagemCaptor.capture());
        verify(notificacaoRepository).save(notificacaoCaptor.capture());

        assertEquals(
                "redirect:/minhas-cooperativas/10#participantes",
                resultado);
        assertEquals(CooperativaMensagem.Tipo.ATIVIDADE, mensagemCaptor.getValue().getTipo());
        assertEquals(participante, mensagemCaptor.getValue().getDestinatario());
        assertEquals(Notificacao.Tipo.MENSAGEM_COOPERATIVA,
                notificacaoCaptor.getValue().getTipo());
        assertEquals(participante, notificacaoCaptor.getValue().getDestinatario());
        assertEquals("Revisar a produção da próxima semana.",
                notificacaoCaptor.getValue().getMensagem());
    }

    @Test
    void administradorNaoPodeEnviarAtividadeParaSiMesmo() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Cooperativa cooperativa = cooperativa(administrador);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, administrador.getFirebaseUid()))
                .thenReturn(Optional.of(cooperativa));

        String resultado = controller.enviarAtividade(
                10L,
                administrador.getUsuCodigo(),
                "Atividade para mim.",
                request,
                redirectAttributes);

        verify(mensagemRepository, never()).save(any(CooperativaMensagem.class));
        verify(notificacaoRepository, never()).save(any(Notificacao.class));
        assertEquals(
                "redirect:/minhas-cooperativas/10#participantes",
                resultado);
        assertEquals(
                "O administrador não pode enviar atividade para si mesmo.",
                redirectAttributes.getFlashAttributes().get("participantesErro"));
    }

    @Test
    void administradorPodeRegistrarEvento() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Cooperativa cooperativa = cooperativa(administrador);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();
        LocalDateTime dataHora = LocalDateTime.now().plusDays(2);

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, administrador.getFirebaseUid()))
                .thenReturn(Optional.of(cooperativa));

        String resultado = controller.criarEvento(
                10L,
                "Reunião mensal",
                "Planejamento da safra.",
                dataHora,
                request,
                redirectAttributes);

        ArgumentCaptor<CooperativaEvento> eventoCaptor =
                ArgumentCaptor.forClass(CooperativaEvento.class);
        verify(eventoRepository).save(eventoCaptor.capture());
        assertEquals("redirect:/minhas-cooperativas/10#agenda", resultado);
        assertEquals("Reunião mensal", eventoCaptor.getValue().getTitulo());
        assertEquals(dataHora, eventoCaptor.getValue().getDataHora());
        assertEquals(administrador, eventoCaptor.getValue().getCriadoPor());
    }

    @Test
    void administradorPodeAdicionarDocumento() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Cooperativa cooperativa = cooperativa(administrador);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, administrador.getFirebaseUid()))
                .thenReturn(Optional.of(cooperativa));

        String resultado = controller.adicionarDocumento(
                10L,
                "Estatuto",
                "https://example.com/estatuto.pdf",
                "Documento oficial.",
                request,
                redirectAttributes);

        ArgumentCaptor<CooperativaDocumento> documentoCaptor =
                ArgumentCaptor.forClass(CooperativaDocumento.class);
        verify(documentoRepository).save(documentoCaptor.capture());
        assertEquals("redirect:/minhas-cooperativas/10#documentos", resultado);
        assertEquals("Estatuto", documentoCaptor.getValue().getNome());
        assertEquals("https://example.com/estatuto.pdf", documentoCaptor.getValue().getUrl());
        assertEquals(administrador, documentoCaptor.getValue().getAdicionadoPor());
    }

    @Test
    void administradorPodeExcluirACooperativa() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Cooperativa cooperativa = cooperativa(administrador);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, administrador.getFirebaseUid()))
                .thenReturn(Optional.of(cooperativa));

        String resultado = controller.excluir(10L, request, redirectAttributes);

        verify(cooperativaRepository).delete(cooperativa);
        assertEquals("redirect:/minhas-cooperativas", resultado);
    }

    @Test
    void usuarioQueNaoEAdministradorNaoPodeExcluirACooperativa() {
        Usuario participante = usuario(2L, "participante-uid", "Adelson");
        MockHttpServletRequest request = request(participante.getFirebaseUid());
        RedirectAttributesModelMap redirectAttributes = new RedirectAttributesModelMap();

        when(usuarioRepository.findByFirebaseUid(participante.getFirebaseUid()))
                .thenReturn(Optional.of(participante));
        when(cooperativaRepository.findByCooCodigoAndDono_FirebaseUid(10L, participante.getFirebaseUid()))
                .thenReturn(Optional.empty());

        String resultado = controller.excluir(10L, request, redirectAttributes);

        verify(cooperativaRepository, never()).delete(any(Cooperativa.class));
        assertEquals("redirect:/minhas-cooperativas", resultado);
    }

    @Test
    void acessarIncluiAdministradorNosParticipantesSemDuplicar() {
        Usuario administrador = usuario(1L, "admin-uid", "Administrador");
        Usuario participante = usuario(2L, "participante-uid", "Adelson");
        Cooperativa cooperativa = cooperativa(administrador, administrador, participante);
        MockHttpServletRequest request = request(administrador.getFirebaseUid());
        ExtendedModelMap model = new ExtendedModelMap();

        when(usuarioRepository.findByFirebaseUid(administrador.getFirebaseUid()))
                .thenReturn(Optional.of(administrador));
        when(cooperativaRepository.findVisivelParaUsuario(10L, administrador.getUsuCodigo()))
                .thenReturn(Optional.of(cooperativa));
        when(mensagemRepository.findVisiveisParaUsuario(10L, administrador.getUsuCodigo()))
                .thenReturn(java.util.List.of());
        when(usuarioRepository.findIdsSeguidosPorUsuario(administrador.getUsuCodigo()))
                .thenReturn(java.util.List.of());

        String resultado = controller.acessar(10L, request, model, new RedirectAttributesModelMap());

        @SuppressWarnings("unchecked")
        java.util.List<Usuario> participantes =
                (java.util.List<Usuario>) model.get("participantes");
        assertEquals("cooperativa", resultado);
        assertEquals(2, participantes.size());
        assertEquals(Set.of(administrador, participante), Set.copyOf(participantes));
    }

    private MockHttpServletRequest request(String uid) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        MockHttpSession session = new MockHttpSession();
        session.setAttribute("uid", uid);
        request.setSession(session);
        return request;
    }

    private Usuario usuario(Long codigo, String uid, String nome) {
        Usuario usuario = new Usuario();
        usuario.setUsuCodigo(codigo);
        usuario.setFirebaseUid(uid);
        usuario.setNome(nome);
        usuario.setEmail(nome.toLowerCase() + "@exemplo.com");
        return usuario;
    }

    private Cooperativa cooperativa(Usuario administrador, Usuario... participantes) {
        Cooperativa cooperativa = new Cooperativa();
        cooperativa.setCooCodigo(10L);
        cooperativa.setDono(administrador);
        cooperativa.setMembros(Set.of(participantes));
        return cooperativa;
    }
}
