package br.com.pontedobem.controller;

import br.com.pontedobem.dto.relatorio.RelatorioResumoDTO;
import br.com.pontedobem.service.RelatorioService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/relatorios")
@Tag(name = "Relatórios", description = "Relatórios simples da rede solidária")
public class RelatorioController {

    private final RelatorioService relatorioService;

    public RelatorioController(RelatorioService relatorioService) {
        this.relatorioService = relatorioService;
    }

    @GetMapping("/resumo")
    public ResponseEntity<RelatorioResumoDTO> resumo() {
        return ResponseEntity.ok(relatorioService.gerarResumo());
    }
}
