package com.NexGen.nutriiftm.controller;

import com.NexGen.nutriiftm.config.FirebaseWebConfig.FirebaseWeb;
import com.NexGen.nutriiftm.config.CsrfTokenService;
import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.CooperativaDocumento;
import com.NexGen.nutriiftm.model.CooperativaEvento;
import com.NexGen.nutriiftm.model.CooperativaMensagem;
import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.CooperativaRepository;
import com.NexGen.nutriiftm.repository.CooperativaDocumentoRepository;
import com.NexGen.nutriiftm.repository.CooperativaEventoRepository;
import com.NexGen.nutriiftm.repository.CooperativaMensagemRepository;
import com.NexGen.nutriiftm.repository.NotificacaoRepository;
import com.NexGen.nutriiftm.repository.TabelaNutricionalRepository;
import com.NexGen.nutriiftm.repository.UsuarioRepository;
import com.NexGen.nutriiftm.service.CnpjValidator;
import com.NexGen.nutriiftm.service.OpenCnpjService;
import com.NexGen.nutriiftm.service.OpenCnpjService.ConsultaCnpjIndisponivelException;
import com.NexGen.nutriiftm.service.OpenCnpjService.CnpjNaoElegivelException;
import com.NexGen.nutriiftm.service.OpenCnpjService.DadosCooperativa;
import com.NexGen.nutriiftm.service.OpenCnpjService.EmpresaNaoEncontradaException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import java.util.ArrayList;
import java.util.List;
import java.net.URI;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import java.util.regex.Pattern;
import java.time.LocalDateTime;

@Controller
@RequestMapping("/minhas-cooperativas")
@RequiredArgsConstructor
public class MinhasCooperativasController {

    private static final Logger logger = LoggerFactory.getLogger(MinhasCooperativasController.class);

    private final CooperativaRepository cooperativaRepository;
    private final CooperativaEventoRepository cooperativaEventoRepository;
    private final CooperativaDocumentoRepository cooperativaDocumentoRepository;
    private final CooperativaMensagemRepository cooperativaMensagemRepository;
    private final TabelaNutricionalRepository tabelaNutricionalRepository;
    private final NotificacaoRepository notificacaoRepository;
    private final UsuarioRepository usuarioRepository;
    private final OpenCnpjService openCnpjService;
    private final CsrfTokenService csrfTokenService;
    private final FirebaseWeb firebaseWeb;

    @GetMapping
    public String listar(HttpServletRequest request, Model model) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        model.addAttribute("cooperativas", cooperativaRepository
                .findAllVisiveisParaUsuario(usuario.getUsuCodigo()));
        model.addAttribute("form", new CooperativaForm());
        adicionarTokenCsrf(request, model);
        return "minhasCooperativas";
    }

    @GetMapping("/nova")
    public String nova(HttpServletRequest request, Model model) {
        if (usuarioDaSessao(request) == null) {
            return "redirect:/login";
        }
        model.addAttribute("form", new CooperativaForm());
        model.addAttribute("firebaseWeb", firebaseWeb);
        adicionarTokenCsrf(request, model);
        return "novaCooperativa";
    }

    @GetMapping("/{id:\\d+}")
    public String acessar(
            @PathVariable Long id,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }
        Cooperativa cooperativa = cooperativaRepository
                .findVisivelParaUsuario(id, usuario.getUsuCodigo())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute("erro", "Cooperativa não encontrada.");
            return "redirect:/minhas-cooperativas";
        }

        model.addAttribute("cooperativa", cooperativa);
        model.addAttribute("ehDono", cooperativa.getDono() != null
                && cooperativa.getDono().getUsuCodigo().equals(usuario.getUsuCodigo()));
        List<CooperativaMensagem> mensagens = cooperativaMensagemRepository
                .findVisiveisParaUsuario(id, usuario.getUsuCodigo());
        model.addAttribute("mensagens", mensagens);
        model.addAttribute("temRecados", mensagens.stream()
                .anyMatch(mensagem -> mensagem.getTipo() == CooperativaMensagem.Tipo.MURAL));
        model.addAttribute("temAtividades", mensagens.stream()
                .anyMatch(mensagem -> mensagem.getTipo() == CooperativaMensagem.Tipo.ATIVIDADE));
        List<Usuario> participantes = new ArrayList<>();
        if (cooperativa.getDono() != null) {
            participantes.add(cooperativa.getDono());
        }
        cooperativa.getMembros().stream()
                .filter(participante -> cooperativa.getDono() == null
                        || !participante.getUsuCodigo().equals(
                                cooperativa.getDono().getUsuCodigo()))
                .forEach(participantes::add);
        model.addAttribute("participantes", participantes.stream()
                .sorted((primeiro, segundo) -> nomeParticipante(primeiro)
                        .compareToIgnoreCase(nomeParticipante(segundo)))
                .toList());
        model.addAttribute("seguindoIds",
                usuarioRepository.findIdsSeguidosPorUsuario(usuario.getUsuCodigo()));
        model.addAttribute("usuarioLogadoId", usuario.getUsuCodigo());
        model.addAttribute("rotulos", tabelaNutricionalRepository
                .findByCooperativaComElementos(id));
        model.addAttribute("eventos", cooperativaEventoRepository
                .findAllByCooperativaCooCodigoOrderByDataHoraAsc(id));
        model.addAttribute("documentos", cooperativaDocumentoRepository
                .findAllByCooperativaCooCodigoOrderByCriadoEmDesc(id));
        model.addAttribute("firebaseWeb", firebaseWeb);
        adicionarTokenCsrf(request, model);
        return "cooperativa";
    }

    @PostMapping("/{id:\\d+}/mural")
    @Transactional
    public String publicarNoMural(
            @PathVariable Long id,
            @RequestParam String texto,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findVisivelParaUsuario(id, usuario.getUsuCodigo())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute("erro", "Cooperativa não encontrada.");
            return "redirect:/minhas-cooperativas";
        }

        String textoLimpo = texto == null ? "" : texto.trim();
        if (textoLimpo.isEmpty() || textoLimpo.length() > 1000) {
            redirectAttributes.addFlashAttribute(
                    "muralErro", "Escreva um recado de até 1000 caracteres.");
            return "redirect:/minhas-cooperativas/" + id + "#mural";
        }

        CooperativaMensagem mensagem = new CooperativaMensagem();
        mensagem.setCooperativa(cooperativa);
        mensagem.setAutor(usuario);
        mensagem.setTipo(CooperativaMensagem.Tipo.MURAL);
        mensagem.setTexto(textoLimpo);
        cooperativaMensagemRepository.save(mensagem);
        redirectAttributes.addFlashAttribute("muralSucesso", "Recado publicado no mural.");
        return "redirect:/minhas-cooperativas/" + id + "#mural";
    }

    @PostMapping("/{id:\\d+}/participantes/{participanteId:\\d+}/atividades")
    @Transactional
    public String enviarAtividade(
            @PathVariable Long id,
            @PathVariable Long participanteId,
            @RequestParam String texto,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "participantesErro", "Somente o administrador pode enviar atividades.");
            return "redirect:/minhas-cooperativas";
        }
        if (usuario.getUsuCodigo().equals(participanteId)) {
            redirectAttributes.addFlashAttribute(
                    "participantesErro", "O administrador não pode enviar atividade para si mesmo.");
            return "redirect:/minhas-cooperativas/" + id + "#participantes";
        }

        Usuario participante = cooperativa.getMembros().stream()
                .filter(membro -> membro.getUsuCodigo().equals(participanteId))
                .findFirst()
                .orElse(null);
        if (participante == null) {
            redirectAttributes.addFlashAttribute(
                    "participantesErro", "Participante não encontrado nesta cooperativa.");
            return "redirect:/minhas-cooperativas/" + id + "#participantes";
        }

        String textoLimpo = texto == null ? "" : texto.trim();
        if (textoLimpo.isEmpty() || textoLimpo.length() > 1000) {
            redirectAttributes.addFlashAttribute(
                    "participantesErro", "Escreva uma atividade de até 1000 caracteres.");
            return "redirect:/minhas-cooperativas/" + id + "#participantes";
        }

        CooperativaMensagem atividade = new CooperativaMensagem();
        atividade.setCooperativa(cooperativa);
        atividade.setAutor(usuario);
        atividade.setDestinatario(participante);
        atividade.setTipo(CooperativaMensagem.Tipo.ATIVIDADE);
        atividade.setTexto(textoLimpo);
        cooperativaMensagemRepository.save(atividade);

        Notificacao notificacao = new Notificacao();
        notificacao.setDestinatario(participante);
        notificacao.setRemetente(usuario);
        notificacao.setCooperativa(cooperativa);
        notificacao.setTipo(Notificacao.Tipo.MENSAGEM_COOPERATIVA);
        notificacao.setMensagem(textoLimpo);
        notificacao.setLida(false);
        notificacaoRepository.save(notificacao);

        redirectAttributes.addFlashAttribute(
                "participantesSucesso",
                "Atividade enviada para " + nomeParticipante(participante) + ".");
        return "redirect:/minhas-cooperativas/" + id + "#participantes";
    }

    @PostMapping("/{id:\\d+}/excluir")
    @Transactional
    public String excluir(
            @PathVariable Long id,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "erro", "Somente o administrador pode excluir a cooperativa.");
            return "redirect:/minhas-cooperativas";
        }

        cooperativaRepository.delete(cooperativa);
        redirectAttributes.addFlashAttribute(
                "sucesso", "Cooperativa excluída com sucesso.");
        return "redirect:/minhas-cooperativas";
    }

    @PostMapping("/{id:\\d+}/eventos")
    @Transactional
    public String criarEvento(
            @PathVariable Long id,
            @RequestParam String titulo,
            @RequestParam(required = false) String descricao,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME)
                    LocalDateTime dataHora,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "agendaErro", "Somente o administrador pode registrar eventos.");
            return "redirect:/minhas-cooperativas";
        }

        String tituloLimpo = titulo == null ? "" : titulo.trim();
        String descricaoLimpa = descricao == null ? "" : descricao.trim();
        if (tituloLimpo.isEmpty() || tituloLimpo.length() > 150
                || descricaoLimpa.length() > 1000 || dataHora == null) {
            redirectAttributes.addFlashAttribute(
                    "agendaErro", "Informe um título, uma data válida e uma descrição de até 1000 caracteres.");
            return "redirect:/minhas-cooperativas/" + id + "#agenda";
        }

        CooperativaEvento evento = new CooperativaEvento();
        evento.setCooperativa(cooperativa);
        evento.setCriadoPor(usuario);
        evento.setTitulo(tituloLimpo);
        evento.setDescricao(descricaoLimpa.isEmpty() ? null : descricaoLimpa);
        evento.setDataHora(dataHora);
        cooperativaEventoRepository.save(evento);
        redirectAttributes.addFlashAttribute(
                "agendaSucesso", "Evento registrado na agenda.");
        return "redirect:/minhas-cooperativas/" + id + "#agenda";
    }

    @PostMapping("/{id:\\d+}/eventos/{eventoId:\\d+}/excluir")
    @Transactional
    public String excluirEvento(
            @PathVariable Long id,
            @PathVariable Long eventoId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "agendaErro", "Somente o administrador pode excluir eventos.");
            return "redirect:/minhas-cooperativas";
        }

        cooperativaEventoRepository.findById(eventoId)
                .filter(evento -> evento.getCooperativa().getCooCodigo().equals(id))
                .ifPresent(cooperativaEventoRepository::delete);
        redirectAttributes.addFlashAttribute(
                "agendaSucesso", "Evento removido da agenda.");
        return "redirect:/minhas-cooperativas/" + id + "#agenda";
    }

    @PostMapping("/{id:\\d+}/documentos")
    @Transactional
    public String adicionarDocumento(
            @PathVariable Long id,
            @RequestParam String nome,
            @RequestParam String url,
            @RequestParam(required = false) String descricao,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "documentosErro", "Somente o administrador pode adicionar documentos.");
            return "redirect:/minhas-cooperativas";
        }

        String nomeLimpo = nome == null ? "" : nome.trim();
        String urlLimpa = url == null ? "" : url.trim();
        String descricaoLimpa = descricao == null ? "" : descricao.trim();
        if (nomeLimpo.isEmpty() || nomeLimpo.length() > 150
                || descricaoLimpa.length() > 500 || !urlValida(urlLimpa)) {
            redirectAttributes.addFlashAttribute(
                    "documentosErro", "Informe um nome e um link válido para o documento.");
            return "redirect:/minhas-cooperativas/" + id + "#documentos";
        }

        CooperativaDocumento documento = new CooperativaDocumento();
        documento.setCooperativa(cooperativa);
        documento.setAdicionadoPor(usuario);
        documento.setNome(nomeLimpo);
        documento.setUrl(urlLimpa);
        documento.setDescricao(descricaoLimpa.isEmpty() ? null : descricaoLimpa);
        cooperativaDocumentoRepository.save(documento);
        redirectAttributes.addFlashAttribute(
                "documentosSucesso", "Documento adicionado.");
        return "redirect:/minhas-cooperativas/" + id + "#documentos";
    }

    @PostMapping("/{id:\\d+}/documentos/{documentoId:\\d+}/excluir")
    @Transactional
    public String excluirDocumento(
            @PathVariable Long id,
            @PathVariable Long documentoId,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute(
                    "documentosErro", "Somente o administrador pode excluir documentos.");
            return "redirect:/minhas-cooperativas";
        }

        cooperativaDocumentoRepository.findById(documentoId)
                .filter(documento -> documento.getCooperativa().getCooCodigo().equals(id))
                .ifPresent(cooperativaDocumentoRepository::delete);
        redirectAttributes.addFlashAttribute(
                "documentosSucesso", "Documento removido.");
        return "redirect:/minhas-cooperativas/" + id + "#documentos";
    }

    @PostMapping("/{id:\\d+}/convites")
    @Transactional
    public String convidar(
            @PathVariable Long id,
            @RequestParam String email,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario remetente = usuarioDaSessao(request);
        if (remetente == null) {
            return "redirect:/login";
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, remetente.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            redirectAttributes.addFlashAttribute("erro", "Somente o administrador pode convidar pessoas.");
            return "redirect:/minhas-cooperativas";
        }

        String emailLimpo = email == null ? "" : email.trim();
        if (emailLimpo.length() > 255
                || !emailLimpo.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$")) {
            redirectAttributes.addFlashAttribute("conviteErro", "Informe um e-mail válido.");
            return "redirect:/minhas-cooperativas/" + id;
        }

        Usuario destinatario = usuarioRepository.findByEmailIgnoreCase(emailLimpo).orElse(null);
        if (destinatario == null) {
            redirectAttributes.addFlashAttribute(
                    "conviteErro", "A pessoa precisa ter uma conta cadastrada com esse e-mail.");
            return "redirect:/minhas-cooperativas/" + id;
        }
        if (destinatario.getUsuCodigo().equals(remetente.getUsuCodigo())) {
            redirectAttributes.addFlashAttribute("conviteErro", "Você já é administrador desta cooperativa.");
            return "redirect:/minhas-cooperativas/" + id;
        }
        if (cooperativa.getMembros().stream()
                .anyMatch(membro -> membro.getUsuCodigo().equals(destinatario.getUsuCodigo()))) {
            redirectAttributes.addFlashAttribute("conviteErro", "Essa pessoa já participa da cooperativa.");
            return "redirect:/minhas-cooperativas/" + id;
        }
        if (notificacaoRepository.existsByDestinatarioUsuCodigoAndCooperativaCooCodigoAndTipoAndStatusConvite(
                destinatario.getUsuCodigo(),
                cooperativa.getCooCodigo(),
                Notificacao.Tipo.CONVITE_COOPERATIVA,
                Notificacao.StatusConvite.PENDENTE)) {
            redirectAttributes.addFlashAttribute("conviteErro", "Já existe um convite pendente para esse e-mail.");
            return "redirect:/minhas-cooperativas/" + id;
        }

        Notificacao convite = new Notificacao();
        convite.setDestinatario(destinatario);
        convite.setRemetente(remetente);
        convite.setCooperativa(cooperativa);
        convite.setTipo(Notificacao.Tipo.CONVITE_COOPERATIVA);
        convite.setStatusConvite(Notificacao.StatusConvite.PENDENTE);
        convite.setLida(false);
        notificacaoRepository.save(convite);
        redirectAttributes.addFlashAttribute("conviteSucesso", "Convite enviado para " + emailLimpo + ".");
        return "redirect:/minhas-cooperativas/" + id;
    }

    @PostMapping("/{id:\\d+}/foto")
    public ResponseEntity<Void> salvarFoto(
            @PathVariable Long id,
            @RequestBody FotoCooperativaRequest body,
            HttpServletRequest request) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }

        Cooperativa cooperativa = cooperativaRepository
                .findByCooCodigoAndDono_FirebaseUid(id, usuario.getFirebaseUid())
                .orElse(null);
        if (cooperativa == null) {
            return ResponseEntity.notFound().build();
        }
        if (body == null || !fotoPertenceAoDono(body.photoUrl(), usuario.getFirebaseUid(), id)) {
            return ResponseEntity.badRequest().build();
        }

        cooperativa.setCooFotoUrl(body.photoUrl());
        cooperativaRepository.save(cooperativa);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/consultar-cnpj")
    public ResponseEntity<?> consultarCnpj(@RequestParam String cnpj) {
        if (!CnpjValidator.valido(cnpj)) {
            return ResponseEntity.badRequest().body(new Mensagem("CNPJ inválido."));
        }

        try {
            DadosCooperativa dados = openCnpjService.consultar(cnpj);
            return ResponseEntity.ok(dados);
        } catch (EmpresaNaoEncontradaException e) {
            return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body(new Mensagem("CNPJ não encontrado na OpenCNPJ."));
        } catch (CnpjNaoElegivelException e) {
            return ResponseEntity.status(HttpStatus.UNPROCESSABLE_CONTENT)
                    .body(new Mensagem(e.getMessage()));
        } catch (ConsultaCnpjIndisponivelException e) {
            return ResponseEntity.status(HttpStatus.BAD_GATEWAY)
                    .body(new Mensagem("A consulta à OpenCNPJ está indisponível. Não é possível verificar a situação e a natureza jurídica do CNPJ."));
        }
    }

    @PostMapping
    public String criar(
            @Valid @ModelAttribute("form") CooperativaForm form,
            BindingResult bindingResult,
            HttpServletRequest request,
            Model model,
            RedirectAttributes redirectAttributes) {

        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        String cnpj = CnpjValidator.normalizar(form.getCooCNPJ());
        if (!cnpj.isEmpty() && !CnpjValidator.valido(cnpj)) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.invalido", "Informe um CNPJ válido.");
        }
        if (bindingResult.hasErrors()) {
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        }

        if (cooperativaRepository.existsByCooCNPJ(cnpj)) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.duplicado", "Já existe uma cooperativa cadastrada com este CNPJ.");
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        }

        DadosCooperativa dadosCnpj;
        try {
            dadosCnpj = openCnpjService.consultar(cnpj);
        } catch (EmpresaNaoEncontradaException e) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.naoEncontrado", "CNPJ não encontrado na OpenCNPJ.");
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        } catch (CnpjNaoElegivelException e) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.naoElegivel", e.getMessage());
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        } catch (ConsultaCnpjIndisponivelException e) {
            bindingResult.rejectValue(
                    "cooCNPJ",
                    "cnpj.consultaIndisponivel",
                    "Não foi possível verificar o CNPJ na OpenCNPJ. Tente novamente mais tarde.");
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        }

        Cooperativa cooperativa = new Cooperativa();
        cooperativa.setCooNome(dadosCnpj.nome());
        cooperativa.setCooCNPJ(cnpj);
        cooperativa.setCooEndereco(dadosCnpj.endereco());
        cooperativa.setCooCidade(dadosCnpj.cidade());
        cooperativa.setCooTelefone(dadosCnpj.telefone().isBlank() ? null : dadosCnpj.telefone());
        cooperativa.setDono(usuario);

        try {
            cooperativaRepository.save(cooperativa);
        } catch (DataIntegrityViolationException e) {
            logger.warn("Falha de integridade ao criar cooperativa para o usuário {}.", usuario.getUsuCodigo(), e);
            bindingResult.reject("cooperativa.naoSalva", "Não foi possível salvar a cooperativa. Verifique se o CNPJ já está cadastrado.");
            carregarPagina(usuario, form, request, model);
            model.addAttribute("firebaseWeb", firebaseWeb);
            return "novaCooperativa";
        }

        redirectAttributes.addFlashAttribute("sucesso", "Cooperativa cadastrada com sucesso.");
        return "redirect:/minhas-cooperativas/" + cooperativa.getCooCodigo();
    }

    private void carregarPagina(
            Usuario usuario,
            CooperativaForm form,
            HttpServletRequest request,
            Model model) {
        List<Cooperativa> cooperativas = cooperativaRepository
                .findAllVisiveisParaUsuario(usuario.getUsuCodigo());
        model.addAttribute("cooperativas", cooperativas);
        model.addAttribute("form", form);
        adicionarTokenCsrf(request, model);
    }

    private void adicionarTokenCsrf(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new IllegalStateException("A sessão autenticada deveria estar disponível em Minhas Cooperativas.");
        }
        model.addAttribute("csrfToken", csrfTokenService.tokenFor(session));
    }

    private Usuario usuarioDaSessao(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null || !(session.getAttribute("uid") instanceof String uid)) {
            return null;
        }
        return usuarioRepository.findByFirebaseUid(uid).orElse(null);
    }

    private String nomeParticipante(Usuario participante) {
        String nome = participante.getNome();
        return nome == null || nome.isBlank() ? participante.getEmail() : nome;
    }

    private boolean fotoPertenceAoDono(String photoUrl, String uid, Long cooperativaId) {
        String bucket = firebaseWeb.getStorageBucket();
        if (photoUrl == null || bucket == null || bucket.isBlank() || uid == null) {
            return false;
        }

        try {
            URI uri = URI.create(photoUrl);
            String prefixoObjeto = "/v0/b/" + bucket + "/o/";
            if (!"https".equals(uri.getScheme())
                    || !"firebasestorage.googleapis.com".equals(uri.getHost())
                    || uri.getRawPath() == null
                    || !uri.getRawPath().startsWith(prefixoObjeto)
                    || uri.getRawQuery() == null
                    || !Pattern.compile("(?:^|&)token=[^&]+(?:&|$)").matcher(uri.getRawQuery()).find()) {
                return false;
            }

            String objeto = URLDecoder.decode(
                    uri.getRawPath().substring(prefixoObjeto.length()), StandardCharsets.UTF_8);
            String padraoObjeto = "^cooperative-photos/" + Pattern.quote(uid)
                    + "/" + cooperativaId + "/photo-[0-9]+\\.(?:jpg|png|webp)$";
            return objeto.matches(padraoObjeto);
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private boolean urlValida(String url) {
        if (url == null || url.length() > 1000) {
            return false;
        }
        try {
            URI uri = URI.create(url);
            return uri.getHost() != null
                    && ("http".equals(uri.getScheme()) || "https".equals(uri.getScheme()));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    public record Mensagem(String mensagem) {
    }

    public record FotoCooperativaRequest(String photoUrl) {
    }
}
