package br.com.pontedobem.service;

import br.com.pontedobem.dto.doacoes.doacaoEfetivada.DoacaoEfetivadaRespostaDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoCadastroDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoEntregaDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoRespostaDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoRecusaDTO;
import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.entity.DoacaoEfetivada;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.entity.Solicitacao;
import br.com.pontedobem.enums.StatusItemDoacao;
import br.com.pontedobem.enums.StatusSolicitacao;
import br.com.pontedobem.exception.RecursoNaoEncontradoException;
import br.com.pontedobem.exception.RegraNegocioException;
import br.com.pontedobem.exception.SolicitacaoJaDecididaException;
import br.com.pontedobem.repository.BeneficiarioRepository;
import br.com.pontedobem.repository.DoacaoEfetivadaRepository;
import br.com.pontedobem.repository.ItemDoacaoRepository;
import br.com.pontedobem.repository.SolicitacaoRepository;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class SolicitacaoService {

    private final SolicitacaoRepository solicitacaoRepository;
    private final BeneficiarioRepository beneficiarioRepository;
    private final ItemDoacaoRepository itemDoacaoRepository;
    private final DoacaoEfetivadaRepository doacaoEfetivadaRepository;

    public SolicitacaoService(
            SolicitacaoRepository solicitacaoRepository,
            BeneficiarioRepository beneficiarioRepository,
            ItemDoacaoRepository itemDoacaoRepository,
            DoacaoEfetivadaRepository doacaoEfetivadaRepository
    ) {
        this.solicitacaoRepository = solicitacaoRepository;
        this.beneficiarioRepository = beneficiarioRepository;
        this.itemDoacaoRepository = itemDoacaoRepository;
        this.doacaoEfetivadaRepository = doacaoEfetivadaRepository;
    }

    @Transactional
    public SolicitacaoRespostaDTO cadastrar(
            SolicitacaoCadastroDTO dto,
            Authentication authentication
    ) {
        boolean administrador = isAdmin(authentication);
        Beneficiario beneficiario;

        if (administrador) {
            if (dto.getBeneficiarioId() == null) {
                throw new RegraNegocioException(
                        "O ADMIN deve selecionar o beneficiário da solicitação."
                );
            }
            beneficiario = beneficiarioRepository.findById(dto.getBeneficiarioId())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Beneficiário não encontrado. ID: " + dto.getBeneficiarioId()
                    ));
            if (!beneficiario.isAtivo()) {
                throw new RegraNegocioException(
                        "Não é possível solicitar itens para um beneficiário inativo."
                );
            }
        } else {
            if (dto.getBeneficiarioId() != null) {
                throw new AccessDeniedException(
                        "O beneficiário autenticado não pode informar outro beneficiário."
                );
            }
            beneficiario = beneficiarioRepository.findByUsuarioEmail(authentication.getName())
                    .orElseThrow(() -> new RecursoNaoEncontradoException(
                            "Não há um beneficiário ativo vinculado à conta autenticada."
                    ));
            if (!beneficiario.isAtivo()) {
                throw new RegraNegocioException(
                        "O cadastro de beneficiário está inativo."
                );
            }
        }

        ItemDoacao item = itemDoacaoRepository.findById(dto.getItemId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de doação não encontrado. ID: " + dto.getItemId()
                ));

        if (!item.isAtivo() || item.getStatus() != StatusItemDoacao.DISPONIVEL) {
            throw new RegraNegocioException(
                    "O item selecionado não está disponível para solicitação."
            );
        }
        if (dto.getQuantidadeSolicitada() > item.getQuantidade()) {
            throw new RegraNegocioException(
                    "A quantidade solicitada não pode exceder a quantidade disponível."
            );
        }

        Solicitacao solicitacao = new Solicitacao(
                beneficiario,
                item,
                dto.getQuantidadeSolicitada(),
                dto.getJustificativa().trim()
        );
        return new SolicitacaoRespostaDTO(solicitacaoRepository.save(solicitacao));
    }

    @Transactional(readOnly = true)
    public List<SolicitacaoRespostaDTO> listar(Authentication authentication) {
        if (isDoador(authentication)) {
            return solicitacaoRepository
                    .findByItemDoadorUsuarioEmailOrderByIdDesc(authentication.getName())
                    .stream()
                    .map(SolicitacaoRespostaDTO::new)
                    .toList();
        }

        if (!isAdmin(authentication)) {
            return solicitacaoRepository
                    .findByBeneficiarioUsuarioEmailOrderByIdDesc(authentication.getName())
                    .stream()
                    .map(SolicitacaoRespostaDTO::new)
                    .toList();
        }

        Comparator<Solicitacao> ordem = Comparator
                .comparing((Solicitacao s) -> s.getStatus() != StatusSolicitacao.PENDENTE)
                .thenComparing(Comparator.comparingInt(
                        (Solicitacao s) -> s.getBeneficiario().getNivelPrioridade().getPeso()
                ).reversed())
                .thenComparing(Comparator.comparing(Solicitacao::getId).reversed());

        return solicitacaoRepository.findAllByOrderByIdDesc()
                .stream()
                .sorted(ordem)
                .map(SolicitacaoRespostaDTO::new)
                .toList();
    }

    @Transactional
    public SolicitacaoRespostaDTO aprovar(Long id) {
        Solicitacao solicitacao = buscarPendenteParaDecisao(id);
        ItemDoacao item = buscarItemParaAtualizacao(solicitacao.getItem().getId());
        validarDisponibilidade(item, solicitacao);

        solicitacao.aprovar();
        solicitacaoRepository.save(solicitacao);
        atualizarStatusItem(item);
        return new SolicitacaoRespostaDTO(solicitacao);
    }

    @Transactional
    public SolicitacaoRespostaDTO recusar(Long id, SolicitacaoRecusaDTO dto) {
        Solicitacao solicitacao = buscarPendenteParaDecisao(id);
        String motivo = dto == null || dto.getMotivoRecusa() == null
                ? null
                : dto.getMotivoRecusa().trim();
        solicitacao.recusar(motivo == null || motivo.isEmpty() ? null : motivo);
        return new SolicitacaoRespostaDTO(solicitacaoRepository.save(solicitacao));
    }

    @Transactional
    public DoacaoEfetivadaRespostaDTO concluirEntrega(
            Long id,
            SolicitacaoEntregaDTO dto
    ) {
        Solicitacao solicitacao = solicitacaoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Solicitação não encontrada. ID: " + id
                ));

        if (solicitacao.getStatus() != StatusSolicitacao.APROVADA) {
            throw new RegraNegocioException(
                    "Somente solicitações aprovadas podem ter a entrega concluída."
            );
        }

        ItemDoacao item = buscarItemParaAtualizacao(solicitacao.getItem().getId());
        boolean itemEntregavel = item.isAtivo()
                && (item.getStatus() == StatusItemDoacao.DISPONIVEL
                || item.getStatus() == StatusItemDoacao.RESERVADO);
        if (!itemEntregavel) {
            throw new RegraNegocioException(
                    "O item não está disponível para entrega."
            );
        }
        if (solicitacao.getQuantidadeSolicitada() > item.getQuantidade()) {
            throw new RegraNegocioException(
                    "Estoque insuficiente para concluir a entrega."
            );
        }

        item.setQuantidade(item.getQuantidade() - solicitacao.getQuantidadeSolicitada());
        solicitacao.atender();
        solicitacaoRepository.save(solicitacao);
        atualizarStatusItem(item);

        String observacoes = dto == null || dto.getObservacoes() == null
                ? null
                : dto.getObservacoes().trim();
        DoacaoEfetivada doacao = new DoacaoEfetivada(
                solicitacao,
                observacoes == null || observacoes.isEmpty() ? null : observacoes
        );
        return new DoacaoEfetivadaRespostaDTO(doacaoEfetivadaRepository.save(doacao));
    }

    private Solicitacao buscarPendenteParaDecisao(Long id) {
        Solicitacao solicitacao = solicitacaoRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Solicitação não encontrada. ID: " + id
                ));
        if (solicitacao.getStatus() != StatusSolicitacao.PENDENTE) {
            throw new SolicitacaoJaDecididaException(
                    "A solicitação já foi analisada e não pode receber outra decisão."
            );
        }
        return solicitacao;
    }

    private ItemDoacao buscarItemParaAtualizacao(Long itemId) {
        return itemDoacaoRepository.findByIdForUpdate(itemId)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Item de doação não encontrado. ID: " + itemId
                ));
    }

    private void validarDisponibilidade(ItemDoacao item, Solicitacao solicitacao) {
        if (!item.isAtivo() || item.getStatus() != StatusItemDoacao.DISPONIVEL) {
            throw new RegraNegocioException(
                    "O item solicitado não está mais disponível."
            );
        }

        long reservada = solicitacaoRepository.somarQuantidadePorItemEStatus(
                item.getId(),
                StatusSolicitacao.APROVADA
        );
        long livre = item.getQuantidade() - reservada;
        if (solicitacao.getQuantidadeSolicitada() > livre) {
            throw new RegraNegocioException(
                    "Quantidade indisponível. Restam "
                            + Math.max(livre, 0)
                            + " unidade(s) sem reserva."
            );
        }
    }

    private void atualizarStatusItem(ItemDoacao item) {
        if (item.getQuantidade() <= 0) {
            item.setStatus(StatusItemDoacao.ENTREGUE);
        } else {
            long reservada = solicitacaoRepository.somarQuantidadePorItemEStatus(
                    item.getId(),
                    StatusSolicitacao.APROVADA
            );
            item.setStatus(
                    reservada >= item.getQuantidade()
                            ? StatusItemDoacao.RESERVADO
                            : StatusItemDoacao.DISPONIVEL
            );
        }
        itemDoacaoRepository.save(item);
    }

    private boolean isAdmin(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_ADMIN"));
    }

    private boolean isDoador(Authentication authentication) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals("ROLE_DOADOR"));
    }
}
