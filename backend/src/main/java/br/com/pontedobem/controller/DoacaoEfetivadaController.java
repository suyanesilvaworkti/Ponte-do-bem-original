package br.com.pontedobem.controller;

import br.com.pontedobem.dto.doacoes.doacaoEfetivada.DoacaoEfetivadaRespostaDTO;
import br.com.pontedobem.service.DoacaoEfetivadaService;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/doacoes-efetivadas")
@Tag(name = "Doações Efetivadas", description = "Entregas concluídas da rede solidária")
public class DoacaoEfetivadaController {

    private final DoacaoEfetivadaService doacaoEfetivadaService;

    public DoacaoEfetivadaController(DoacaoEfetivadaService doacaoEfetivadaService) {
        this.doacaoEfetivadaService = doacaoEfetivadaService;
    }

    @GetMapping
    public ResponseEntity<List<DoacaoEfetivadaRespostaDTO>> listar(
            Authentication authentication
    ) {
        return ResponseEntity.ok(doacaoEfetivadaService.listar(authentication));
    }
}
