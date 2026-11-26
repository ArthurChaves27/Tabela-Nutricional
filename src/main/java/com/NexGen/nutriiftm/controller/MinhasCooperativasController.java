package com.NexGen.nutriiftm.controller;

import com.NexGen.nutriiftm.config.CsrfTokenService;
import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.model.Usuario;
import com.NexGen.nutriiftm.repository.CooperativaRepository;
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
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/minhas-cooperativas")
@RequiredArgsConstructor
public class MinhasCooperativasController {

    private static final Logger logger = LoggerFactory.getLogger(MinhasCooperativasController.class);

    private final CooperativaRepository cooperativaRepository;
    private final UsuarioRepository usuarioRepository;
    private final OpenCnpjService openCnpjService;
    private final CsrfTokenService csrfTokenService;

    @GetMapping
    public String listar(HttpServletRequest request, Model model) {
        Usuario usuario = usuarioDaSessao(request);
        if (usuario == null) {
            return "redirect:/login";
        }

        model.addAttribute("cooperativas", cooperativaRepository
                .findAllByDonoUsuCodigoOrderByCooNomeAsc(usuario.getUsuCodigo()));
        model.addAttribute("form", new CooperativaForm());
        adicionarTokenCsrf(request, model);
        return "minhasCooperativas";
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
            return ResponseEntity.unprocessableEntity().body(new Mensagem(e.getMessage()));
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
            return "minhasCooperativas";
        }

        if (cooperativaRepository.existsByCooCNPJ(cnpj)) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.duplicado", "Já existe uma cooperativa cadastrada com este CNPJ.");
            carregarPagina(usuario, form, request, model);
            return "minhasCooperativas";
        }

        DadosCooperativa dadosCnpj;
        try {
            dadosCnpj = openCnpjService.consultar(cnpj);
        } catch (EmpresaNaoEncontradaException e) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.naoEncontrado", "CNPJ não encontrado na OpenCNPJ.");
            carregarPagina(usuario, form, request, model);
            return "minhasCooperativas";
        } catch (CnpjNaoElegivelException e) {
            bindingResult.rejectValue("cooCNPJ", "cnpj.naoElegivel", e.getMessage());
            carregarPagina(usuario, form, request, model);
            return "minhasCooperativas";
        } catch (ConsultaCnpjIndisponivelException e) {
            bindingResult.rejectValue(
                    "cooCNPJ",
                    "cnpj.consultaIndisponivel",
                    "Não foi possível verificar o CNPJ na OpenCNPJ. Tente novamente mais tarde.");
            carregarPagina(usuario, form, request, model);
            return "minhasCooperativas";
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
            return "minhasCooperativas";
        }

        redirectAttributes.addFlashAttribute("sucesso", "Cooperativa cadastrada com sucesso.");
        return "redirect:/minhas-cooperativas";
    }

    private void carregarPagina(
            Usuario usuario,
            CooperativaForm form,
            HttpServletRequest request,
            Model model) {
        List<Cooperativa> cooperativas = cooperativaRepository
                .findAllByDonoUsuCodigoOrderByCooNomeAsc(usuario.getUsuCodigo());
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

    public record Mensagem(String mensagem) {
    }
}
