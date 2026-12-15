package com.NexGen.nutriiftm.controller;

import com.NexGen.nutriiftm.config.CsrfTokenService;
import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.Notificacao;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.NotificacaoRepository;
import com.NexGen.nutriiftm.repository.UsuarioRepository;
import com.NexGen.nutriiftm.service.PerfilService;
import com.NexGen.nutriiftm.service.PerfilService.PerfilView;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.io.IOException;
import java.util.List;
import java.util.Map;
import java.util.NoSuchElementException;

@Controller
@RequiredArgsConstructor
public class PerfilController {

    private final PerfilService perfilService;
    private final CsrfTokenService csrfTokenService;
    private final UsuarioRepository usuarioRepository;
    private final NotificacaoRepository notificacaoRepository;

    @GetMapping("/perfil")
    public String meuPerfil(@RequestParam(defaultValue = "0") int pagina,
                            HttpServletRequest request, Model model) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return "redirect:/login";
        }
        return perfilService.carregarPerfil(null, uid, pagina)
                .map(view -> montarPagina(view, model, request))
                .orElse("redirect:/login");
    }

    @GetMapping("/perfil/{id:\\d+}")
    public String perfilPublico(@PathVariable Long id,
                                HttpServletRequest request, Model model) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return "redirect:/login";
        }
        return perfilService.carregarPerfil(id, uid, 0)
                .map(view -> montarPagina(view, model, request))
                .orElse("redirect:/perfil");
    }

    @GetMapping({"/perfil/salvar", "/perfil/foto"})
    public void getEmRotaPost() {
        throw new ResponseStatusException(HttpStatus.METHOD_NOT_ALLOWED);
    }

    @PostMapping("/perfil/salvar")
    public String salvarPerfil(@RequestParam(required = false) String cidade,
                               @RequestParam(required = false) String estado,
                               HttpServletRequest request,
                               RedirectAttributes redirectAttributes) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return "redirect:/login";
        }
        try {
            perfilService.atualizarLocalizacao(uid, cidade, estado);
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("erroPerfil", e.getMessage());
            return "redirect:/perfil#editar";
        } catch (NoSuchElementException e) {
            return "redirect:/login";
        }
        redirectAttributes.addFlashAttribute("sucessoPerfil", "Perfil atualizado.");
        return "redirect:/perfil";
    }

    @PostMapping(value = "/perfil/foto", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<Map<String, String>> salvarFoto(@RequestParam("foto") MultipartFile foto,
                                                          HttpServletRequest request) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        try {
            String url = perfilService.atualizarFoto(uid, foto);
            return ResponseEntity.ok(Map.of("photoUrl", url));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.badRequest().body(Map.of("erro", e.getMessage()));
        } catch (NoSuchElementException e) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        } catch (IOException e) {
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(Map.of("erro", "Não foi possível salvar a imagem no servidor."));
        }
    }

    @PostMapping("/perfil/seguir/{id}")
    public String seguir(
            @PathVariable Long id,
            @RequestParam(required = false) String retorno,
            HttpServletRequest request) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return "redirect:/login";
        }
        perfilService.seguir(uid, id);
        return retornoSeguro(retorno, "/perfil");
    }

    @PostMapping("/perfil/deixar-de-seguir/{id}")
    public String deixarDeSeguir(@PathVariable Long id, HttpServletRequest request) {
        String uid = uidDaSessao(request);
        if (uid == null) {
            return "redirect:/login";
        }
        perfilService.deixarDeSeguir(uid, id);
        return "redirect:/perfil";
    }

    @PostMapping("/perfil/notificacoes/marcar-lidas")
    @Transactional
    public ResponseEntity<Void> marcarNotificacoesComoLidas(
            HttpServletRequest request,
            @RequestHeader(value = "X-Requested-With", required = false) String requestedWith) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED).build();
        }
        List<Notificacao> naoLidas =
                notificacaoRepository.findAllByDestinatarioUsuCodigoAndLidaFalse(usuario.getUsuCodigo());
        naoLidas.forEach(notificacao -> notificacao.setLida(true));
        notificacaoRepository.saveAll(naoLidas);
        if ("XMLHttpRequest".equals(requestedWith)) {
            return ResponseEntity.noContent().build();
        }
        return ResponseEntity.status(HttpStatus.FOUND)
                .header("Location", "/perfil?aba=notificacoes")
                .build();
    }

    @PostMapping("/perfil/notificacoes/{id}/responder")
    @Transactional
    public String responderConvite(
            @PathVariable Long id,
            @RequestParam String resposta,
            HttpServletRequest request,
            RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        Notificacao notificacao = notificacaoRepository
                .findByNotCodigoAndDestinatarioUsuCodigo(id, usuario.getUsuCodigo())
                .orElse(null);
        if (notificacao == null
                || notificacao.getTipo() != Notificacao.Tipo.CONVITE_COOPERATIVA
                || notificacao.getStatusConvite() != Notificacao.StatusConvite.PENDENTE) {
            redirectAttributes.addFlashAttribute("erroNotificacao", "Este convite não está mais disponível.");
            return "redirect:/perfil?aba=notificacoes";
        }

        if ("aceitar".equals(resposta)) {
            Cooperativa cooperativa = notificacao.getCooperativa();
            if (cooperativa == null) {
                redirectAttributes.addFlashAttribute("erroNotificacao", "A cooperativa deste convite não está disponível.");
                return "redirect:/perfil?aba=notificacoes";
            }
            cooperativa.getMembros().add(usuario);
            notificacao.setStatusConvite(Notificacao.StatusConvite.ACEITO);
            notificacao.setLida(true);
            return "redirect:/minhas-cooperativas/" + cooperativa.getCooCodigo();
        }
        if ("recusar".equals(resposta)) {
            notificacao.setStatusConvite(Notificacao.StatusConvite.RECUSADO);
            notificacao.setLida(true);
            return "redirect:/perfil?aba=notificacoes";
        }

        redirectAttributes.addFlashAttribute("erroNotificacao", "Resposta de convite inválida.");
        return "redirect:/perfil?aba=notificacoes";
    }

    private String uidDaSessao(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null && session.getAttribute("uid") instanceof String uid) {
            return uid;
        }
        return null;
    }

    private Usuario usuarioDaSessao(HttpServletRequest request) {
        String uid = uidDaSessao(request);
        return uid == null ? null : usuarioRepository.findByFirebaseUid(uid).orElse(null);
    }

    /** Copia os dados do service para o Model, com os mesmos nomes que o perfil.html já usa. */
    private String montarPagina(PerfilView v, Model model, HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new IllegalStateException("A sessão autenticada deveria estar disponível no perfil.");
        }
        model.addAttribute("usuarioPerfil", v.usuarioPerfil());
        model.addAttribute("proprioPerfil", v.proprioPerfil());
        model.addAttribute("rotulos", v.rotulos());
        model.addAttribute("seguindo", v.usuarioPerfil().getSeguindo());
        model.addAttribute("seguidores", v.usuarioPerfil().getSeguidores());
        model.addAttribute("seguindoIds", v.seguindoIds());
        model.addAttribute("pessoasParaSeguir", v.pessoasPage().getContent());
        model.addAttribute("paginaPessoas", v.pessoasPage());
        model.addAttribute("totalRotulos", v.totalRotulos());
        model.addAttribute("totalSeguindo", v.totalSeguindo());
        model.addAttribute("totalSeguidores", v.totalSeguidores());
        model.addAttribute("membroDesde", v.membroDesde());
        model.addAttribute("csrfToken", csrfTokenService.tokenFor(session));
        model.addAttribute("notificacoes", v.notificacoes());
        model.addAttribute("notificacoesNaoLidas", v.notificacoesNaoLidas());
        return "perfil";
    }

    private String retornoSeguro(String retorno, String padrao) {
        if (retorno != null && retorno.matches("^/minhas-cooperativas/[0-9]+#participantes$")) {
            return "redirect:" + retorno;
        }
        return "redirect:" + padrao;
    }
}
