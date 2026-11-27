package br.com.pontedobem.controller;

import br.com.pontedobem.dto.solicitacao.SolicitacaoCadastroDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoRespostaDTO;
import br.com.pontedobem.dto.doacoes.doacaoEfetivada.DoacaoEfetivadaRespostaDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoEntregaDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoRecusaDTO;
import br.com.pontedobem.service.SolicitacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/solicitacoes")
@Tag(name = "Solicitações", description = "Solicitações de itens de doação")
public class SolicitacaoController {

    private final SolicitacaoService solicitacaoService;

    public SolicitacaoController(SolicitacaoService solicitacaoService) {
        this.solicitacaoService = solicitacaoService;
    }

    @PostMapping
    public ResponseEntity<SolicitacaoRespostaDTO> cadastrar(
            @Valid @RequestBody SolicitacaoCadastroDTO dto,
            Authentication authentication
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(solicitacaoService.cadastrar(dto, authentication));
    }

    @GetMapping
    public ResponseEntity<List<SolicitacaoRespostaDTO>> listar(
            Authentication authentication
    ) {
        return ResponseEntity.ok(solicitacaoService.listar(authentication));
    }

    @PostMapping("/{id}/aprovar")
    public ResponseEntity<SolicitacaoRespostaDTO> aprovar(@PathVariable Long id) {
        return ResponseEntity.ok(solicitacaoService.aprovar(id));
    }

    @PostMapping("/{id}/concluir-entrega")
    public ResponseEntity<DoacaoEfetivadaRespostaDTO> concluirEntrega(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) SolicitacaoEntregaDTO dto
    ) {
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(solicitacaoService.concluirEntrega(id, dto));
    }

    @PostMapping("/{id}/recusar")
    public ResponseEntity<SolicitacaoRespostaDTO> recusar(
            @PathVariable Long id,
            @Valid @RequestBody(required = false) SolicitacaoRecusaDTO dto
    ) {
        return ResponseEntity.ok(solicitacaoService.recusar(id, dto));
    }
}
