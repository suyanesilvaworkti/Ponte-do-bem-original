package br.com.pontedobem.controller;

import br.com.pontedobem.dto.doacoes.itemDoacoes.ItemDoacaoCadastroDTO;
import br.com.pontedobem.dto.doacoes.itemDoacoes.ItemDoacaoRespostaDTO;
import br.com.pontedobem.dto.doacoes.itemDoacoes.ItemDoacaoStatusDTO;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.enums.CategoriaItem;
import br.com.pontedobem.enums.StatusItemDoacao;
import br.com.pontedobem.service.ItemDoacaoService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.security.core.Authentication;

import java.util.List;

@RestController
@RequestMapping("/api/itens-doacao")
@Tag(
        name = "Itens de Doação",
        description = "Gerenciamento dos itens de doação"
)
public class ItemDoacaoController {

    private final ItemDoacaoService itemDoacaoService;

    public ItemDoacaoController(ItemDoacaoService itemDoacaoService) {
        this.itemDoacaoService = itemDoacaoService;
    }

    @PostMapping
    public ResponseEntity<ItemDoacaoRespostaDTO> cadastrarItemDoacao(
            @Valid @RequestBody ItemDoacaoCadastroDTO dto,
            Authentication authentication
    ) {
        ItemDoacao itemDoacao = itemDoacaoService.cadastrarItemDoacao(dto, authentication);
        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(new ItemDoacaoRespostaDTO(itemDoacao));
    }

    @GetMapping
    public ResponseEntity<List<ItemDoacaoRespostaDTO>> listarDisponiveis(
            @RequestParam(required = false) CategoriaItem categoria
    ) {
        List<ItemDoacaoRespostaDTO> resposta =
                itemDoacaoService.listarDisponiveis(categoria)
                        .stream()
                        .map(ItemDoacaoRespostaDTO::new)
                        .toList();

        return ResponseEntity.ok(resposta);
    }

    @GetMapping("/gerenciamento")
    public ResponseEntity<List<ItemDoacaoRespostaDTO>> listarParaGerenciamento(
            @RequestParam(required = false) CategoriaItem categoria,
            @RequestParam(required = false) StatusItemDoacao status,
            Authentication authentication
    ) {
        return ResponseEntity.ok(itemDoacaoService.listarParaGerenciamento(authentication, categoria, status)
                .stream().map(ItemDoacaoRespostaDTO::new).toList());
    }

    @GetMapping("/{id}")
    public ResponseEntity<ItemDoacaoRespostaDTO> buscarPorId(
            @PathVariable Long id,
            Authentication authentication
    ) {
        ItemDoacao itemDoacao = itemDoacaoService.buscarPorId(id, authentication);
        return ResponseEntity.ok(new ItemDoacaoRespostaDTO(itemDoacao));
    }

    @PutMapping("/{id}")
    public ResponseEntity<ItemDoacaoRespostaDTO> atualizarItemDoacao(
            @PathVariable Long id,
            @Valid @RequestBody ItemDoacaoCadastroDTO dto,
            Authentication authentication
    ) {
        ItemDoacao itemDoacao =
                itemDoacaoService.atualizarItemDoacao(id, dto, authentication);

        return ResponseEntity.ok(new ItemDoacaoRespostaDTO(itemDoacao));
    }

    @PatchMapping("/{id}/status")
    public ResponseEntity<ItemDoacaoRespostaDTO> atualizarStatus(
            @PathVariable Long id,
            @Valid @RequestBody ItemDoacaoStatusDTO dto,
            Authentication authentication
    ) {
        ItemDoacao itemDoacao =
                itemDoacaoService.atualizarStatus(id, dto.getStatus(), authentication);
        return ResponseEntity.ok(new ItemDoacaoRespostaDTO(itemDoacao));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> desativarItemDoacao(
            @PathVariable Long id,
            Authentication authentication
    ) {
        itemDoacaoService.desativarItemDoacao(id, authentication);
        return ResponseEntity.noContent().build();
    }
}
