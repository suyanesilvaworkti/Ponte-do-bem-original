package br.com.pontedobem.service;

import br.com.pontedobem.dto.doacoes.itemDoacoes.ItemDoacaoCadastroDTO;
import br.com.pontedobem.entity.Doador;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.enums.CategoriaItem;
import br.com.pontedobem.enums.StatusItemDoacao;
import br.com.pontedobem.exception.RecursoNaoEncontradoException;
import br.com.pontedobem.exception.RegraNegocioException;
import br.com.pontedobem.repository.DoadorRepository;
import br.com.pontedobem.repository.ItemDoacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class ItemDoacaoService {

    private final ItemDoacaoRepository itemDoacaoRepository;
    private final DoadorRepository doadorRepository;

    public ItemDoacaoService(
            ItemDoacaoRepository itemDoacaoRepository,
            DoadorRepository doadorRepository
    ) {
        this.itemDoacaoRepository = itemDoacaoRepository;
        this.doadorRepository = doadorRepository;
    }

    public List<ItemDoacao> listarTodos() {
        return itemDoacaoRepository.findByAtivoTrue();
    }

    public List<ItemDoacao> listarDisponiveis(CategoriaItem categoria) {
        return listarDisponiveis().stream()
                .filter(item -> categoria == null || item.getCategoriaItem() == categoria)
                .toList();
    }

    public List<ItemDoacao> listarDisponiveis() {
        return itemDoacaoRepository.findByStatusAndAtivoTrue(
                StatusItemDoacao.DISPONIVEL
        );
    }

    public List<ItemDoacao> listarParaGerenciamento(
            Authentication authentication,
            CategoriaItem categoria,
            StatusItemDoacao status
    ) {
        return listarParaGerenciamento(authentication).stream()
                .filter(item -> categoria == null || item.getCategoriaItem() == categoria)
                .filter(item -> status == null || item.getStatus() == status)
                .toList();
    }

    public List<ItemDoacao> listarParaGerenciamento(Authentication authentication) {
        if (isAdmin(authentication)) {
            return itemDoacaoRepository.findByAtivoTrue();
        }
        Doador doador = buscarDoadorAutenticado(authentication);
        return itemDoacaoRepository.findByDoadorIdAndAtivoTrue(doador.getId());
    }

    public List<ItemDoacao> listarPorDoador(Long doadorId) {
        buscarDoadorAtivo(doadorId);
        return itemDoacaoRepository.findByDoadorIdAndAtivoTrue(doadorId);
    }

    public ItemDoacao buscarPorId(Long id) {
        ItemDoacao itemDoacao = itemDoacaoRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de doação não encontrado. ID: " + id
                ));

        if (!itemDoacao.isAtivo()) {
            throw new RecursoNaoEncontradoException(
                    "Item de doação desativado. ID: " + id
            );
        }

        return itemDoacao;
    }

    public ItemDoacao buscarPorId(Long id, Authentication authentication) {
        ItemDoacao item = buscarPorId(id);
        if (isAdmin(authentication)) return item;
        if (isBeneficiario(authentication)) {
            if (item.getStatus() != StatusItemDoacao.DISPONIVEL) {
                throw new RecursoNaoEncontradoException("Item de doação não encontrado. ID: " + id);
            }
            return item;
        }
        Doador doador = buscarDoadorAutenticado(authentication);
        validarProprietario(item, doador);
        return item;
    }

    @Transactional
    public ItemDoacao cadastrarItemDoacao(ItemDoacaoCadastroDTO dto, Authentication authentication) {
        Doador doador = resolverDoador(dto.getDoadorId(), authentication);

        ItemDoacao itemDoacao = new ItemDoacao(
                dto.getNome(),
                dto.getCategoriaItem(),
                dto.getDescricao(),
                dto.getEstadoConservacao(),
                dto.getQuantidade(),
                doador
        );

        return itemDoacaoRepository.save(itemDoacao);
    }

    @Transactional
    public ItemDoacao atualizarItemDoacao(
            Long id,
            ItemDoacaoCadastroDTO dto,
            Authentication authentication
    ) {
        ItemDoacao itemDoacao = buscarPorId(id);
        Doador doador;
        if (isAdmin(authentication)) {
            doador = buscarDoadorAtivo(dto.getDoadorId());
        } else {
            doador = buscarDoadorAutenticado(authentication);
            validarProprietario(itemDoacao, doador);
            if (dto.getDoadorId() != null && !dto.getDoadorId().equals(doador.getId())) {
                throw new AccessDeniedException("O doador não pode transferir itens para outra conta.");
            }
        }

        itemDoacao.setNome(dto.getNome());
        itemDoacao.setCategoriaItem(dto.getCategoriaItem());
        itemDoacao.setDescricao(dto.getDescricao());
        itemDoacao.setEstadoConservacao(dto.getEstadoConservacao());
        itemDoacao.setQuantidade(dto.getQuantidade());
        itemDoacao.setDoador(doador);

        return itemDoacaoRepository.save(itemDoacao);
    }

    @Transactional
    public void desativarItemDoacao(Long id, Authentication authentication) {
        ItemDoacao itemDoacao = buscarPorId(id);
        if (!isAdmin(authentication)) {
            validarProprietario(itemDoacao, buscarDoadorAutenticado(authentication));
        }
        itemDoacao.setAtivo(false);
        itemDoacao.setStatus(StatusItemDoacao.INATIVO);
        itemDoacaoRepository.save(itemDoacao);
    }

    @Transactional
    public ItemDoacao atualizarStatus(
            Long id,
            StatusItemDoacao status,
            Authentication authentication
    ) {
        if (status == null || status == StatusItemDoacao.INATIVO) {
            throw new RegraNegocioException(
                    "Informe um status válido: DISPONIVEL, RESERVADO, ENTREGUE ou CANCELADO."
            );
        }
        ItemDoacao itemDoacao = buscarPorId(id);
        if (!isAdmin(authentication)) {
            validarProprietario(itemDoacao, buscarDoadorAutenticado(authentication));
        }
        itemDoacao.setStatus(status);
        return itemDoacaoRepository.save(itemDoacao);
    }

    private Doador buscarDoadorAtivo(Long id) {
        if (id == null) {
            throw new RegraNegocioException("O ADMIN deve selecionar um doador.");
        }
        Doador doador = doadorRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Doador não encontrado. ID: " + id
                ));

        if (!doador.isAtivo()) {
            throw new RecursoNaoEncontradoException(
                    "O doador informado está desativado."
            );
        }

        return doador;
    }

    private Doador resolverDoador(Long doadorId, Authentication authentication) {
        return isAdmin(authentication)
                ? buscarDoadorAtivo(doadorId)
                : buscarDoadorAutenticado(authentication);
    }

    private Doador buscarDoadorAutenticado(Authentication authentication) {
        return doadorRepository.findByUsuarioEmail(authentication.getName())
                .filter(Doador::isAtivo)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Não há um doador ativo vinculado à conta autenticada."
                ));
    }

    private void validarProprietario(ItemDoacao item, Doador doador) {
        if (!item.getDoador().getId().equals(doador.getId())) {
            throw new AccessDeniedException("Este item pertence a outro doador.");
        }
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean isBeneficiario(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_BENEFICIARIO"));
    }
}
