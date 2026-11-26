package com.NexGen.nutriiftm.controller;

import com.NexGen.nutriiftm.config.CsrfTokenService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.NexGen.nutriiftm.model.Cooperativa;
import com.NexGen.nutriiftm.service.CooperativaService;

import lombok.RequiredArgsConstructor;

/**
 * CORREÇÃO BUG #3:
 *   inserirCooperativa.html postava para /inserirCooperativa — rota inexistente.
 *   Adicionados:
 *     GET  /cooperativas/inserir  → formulário de inserção
 *     POST /cooperativas/salvar   → salva (insert ou update)
 *   As rotas legadas de gerenciamento são restritas a administradores e usam
 *   POST com proteção CSRF para operações que alteram dados.
 */
@Controller
@RequestMapping("/cooperativas")
@RequiredArgsConstructor
public class CooperativaController {

    private final CooperativaService service;
    private final CsrfTokenService csrfTokenService;

    @GetMapping
    public String listar(HttpServletRequest request, Model model) {
        model.addAttribute("cooperativas", service.listarTodos());
        adicionarTokenCsrf(request, model);
        return "cooperativas";
    }

    /** Formulário de inserção de nova cooperativa. */
    @GetMapping("/inserir")
    public String formInserir(HttpServletRequest request, Model model) {
        model.addAttribute("cooperativa", new Cooperativa());
        adicionarTokenCsrf(request, model);
        return "inserirCooperativa";
    }

    @GetMapping("/alterar/{id}")
    public String formAlterar(@PathVariable Long id, HttpServletRequest request, Model model) {
        model.addAttribute("cooperativa", service.buscarPorId(id));
        adicionarTokenCsrf(request, model);
        return "alterarCooperativa";
    }

    /** Salva insert ou update — o JPA distingue pelo ID presente ou não. */
    @PostMapping("/salvar")
    public String salvar(Cooperativa cooperativa) {
        service.salvar(cooperativa);
        return "redirect:/cooperativas";
    }

    @PostMapping("/deletar/{id}")
    public String deletar(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            service.deletar(id);
        } catch (DataIntegrityViolationException e) {
            // A cooperativa tem fabricantes (e/ou os fabricantes têm produtos)
            // vinculados a ela — o banco recusa a remoção por causa da FK.
            // Em vez de estourar erro 500, avisamos o usuário de forma clara.
            redirectAttributes.addFlashAttribute("erro",
                    "Não foi possível remover esta cooperativa: ela possui produtores e/ou "
                    + "produtos cadastrados vinculados a ela. Remova ou transfira esses "
                    + "cadastros antes de excluir a cooperativa.");
        }
        return "redirect:/cooperativas";
    }

    private void adicionarTokenCsrf(HttpServletRequest request, Model model) {
        HttpSession session = request.getSession(false);
        if (session == null) {
            throw new IllegalStateException("A sessão autenticada deveria estar disponível no gerenciamento de cooperativas.");
        }
        model.addAttribute("csrfToken", csrfTokenService.tokenFor(session));
    }
}