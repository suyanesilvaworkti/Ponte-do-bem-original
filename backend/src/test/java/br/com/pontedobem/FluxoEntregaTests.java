package br.com.pontedobem;

import br.com.pontedobem.dto.solicitacao.SolicitacaoCadastroDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoRespostaDTO;
import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.entity.Doador;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.enums.CategoriaItem;
import br.com.pontedobem.enums.EstadoConservacao;
import br.com.pontedobem.enums.StatusItemDoacao;
import br.com.pontedobem.enums.StatusSolicitacao;
import br.com.pontedobem.exception.RegraNegocioException;
import br.com.pontedobem.repository.BeneficiarioRepository;
import br.com.pontedobem.repository.DoacaoEfetivadaRepository;
import br.com.pontedobem.repository.DoadorRepository;
import br.com.pontedobem.repository.ItemDoacaoRepository;
import br.com.pontedobem.repository.SolicitacaoRepository;
import br.com.pontedobem.service.SolicitacaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

@SpringBootTest
@Transactional
class FluxoEntregaTests {

    @Autowired
    private SolicitacaoService solicitacaoService;

    @Autowired
    private BeneficiarioRepository beneficiarioRepository;

    @Autowired
    private DoadorRepository doadorRepository;

    @Autowired
    private ItemDoacaoRepository itemDoacaoRepository;

    @Autowired
    private SolicitacaoRepository solicitacaoRepository;

    @Autowired
    private DoacaoEfetivadaRepository doacaoEfetivadaRepository;

    @Test
    void entregaAtualizaEstoqueEStatusDoItem() {
        Doador doador = doadorRepository.save(
                new Doador("Doador da entrega", null, "doador.entrega@test.local", null)
        );
        Beneficiario beneficiario = beneficiarioRepository.save(
                new Beneficiario("Beneficiario da entrega", null, "beneficiario.entrega@test.local", null, null)
        );
        ItemDoacao item = itemDoacaoRepository.save(new ItemDoacao(
                "Arroz", CategoriaItem.ALIMENTOS, "Pacotes", EstadoConservacao.NOVO, 5, doador
        ));
        Authentication admin = autenticacaoAdmin();

        SolicitacaoRespostaDTO primeira = solicitacaoService.cadastrar(
                dto(beneficiario.getId(), item.getId(), 2), admin
        );
        solicitacaoService.aprovar(primeira.getId());
        assertEquals(StatusItemDoacao.DISPONIVEL, item.getStatus());
        assertEquals(5, item.getQuantidade().intValue());

        solicitacaoService.concluirEntrega(primeira.getId(), null);
        assertEquals(3, item.getQuantidade().intValue());
        assertEquals(
                StatusSolicitacao.ATENDIDA,
                solicitacaoRepository.findById(primeira.getId()).orElseThrow().getStatus()
        );
        assertEquals(1, doacaoEfetivadaRepository.count());

        SolicitacaoRespostaDTO segunda = solicitacaoService.cadastrar(
                dto(beneficiario.getId(), item.getId(), 3), admin
        );
        solicitacaoService.aprovar(segunda.getId());
        assertEquals(StatusItemDoacao.RESERVADO, item.getStatus());
        assertEquals(3, item.getQuantidade().intValue());

        assertThrows(RegraNegocioException.class, () ->
                solicitacaoService.cadastrar(dto(beneficiario.getId(), item.getId(), 1), admin)
        );

        solicitacaoService.concluirEntrega(segunda.getId(), null);
        assertEquals(0, item.getQuantidade().intValue());
        assertEquals(StatusItemDoacao.ENTREGUE, item.getStatus());
        assertEquals(2, doacaoEfetivadaRepository.count());

        assertThrows(RegraNegocioException.class, () ->
                solicitacaoService.concluirEntrega(segunda.getId(), null)
        );
    }

    private SolicitacaoCadastroDTO dto(Long beneficiarioId, Long itemId, int quantidade) {
        SolicitacaoCadastroDTO dto = new SolicitacaoCadastroDTO();
        dto.setBeneficiarioId(beneficiarioId);
        dto.setItemId(itemId);
        dto.setQuantidadeSolicitada(quantidade);
        dto.setJustificativa("Necessário para a família.");
        return dto;
    }

    private Authentication autenticacaoAdmin() {
        return new UsernamePasswordAuthenticationToken(
                "admin.entrega@test.local",
                null,
                List.of(new SimpleGrantedAuthority("ROLE_ADMIN"))
        );
    }
}
