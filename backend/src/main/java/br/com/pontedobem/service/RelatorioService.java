package br.com.pontedobem.service;

import br.com.pontedobem.dto.relatorio.RelatorioResumoDTO;
import br.com.pontedobem.entity.DoacaoEfetivada;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.entity.Solicitacao;
import br.com.pontedobem.enums.StatusItemDoacao;
import br.com.pontedobem.enums.StatusSolicitacao;
import br.com.pontedobem.repository.DoacaoEfetivadaRepository;
import br.com.pontedobem.repository.ItemDoacaoRepository;
import br.com.pontedobem.repository.SolicitacaoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Service
public class RelatorioService {

    private final ItemDoacaoRepository itemDoacaoRepository;
    private final SolicitacaoRepository solicitacaoRepository;
    private final DoacaoEfetivadaRepository doacaoEfetivadaRepository;

    public RelatorioService(
            ItemDoacaoRepository itemDoacaoRepository,
            SolicitacaoRepository solicitacaoRepository,
            DoacaoEfetivadaRepository doacaoEfetivadaRepository
    ) {
        this.itemDoacaoRepository = itemDoacaoRepository;
        this.solicitacaoRepository = solicitacaoRepository;
        this.doacaoEfetivadaRepository = doacaoEfetivadaRepository;
    }

    @Transactional(readOnly = true)
    public RelatorioResumoDTO gerarResumo() {
        List<ItemDoacao> itens = itemDoacaoRepository.findByAtivoTrue();
        List<Solicitacao> solicitacoes = solicitacaoRepository.findAllByOrderByIdDesc();
        List<DoacaoEfetivada> doacoes = doacaoEfetivadaRepository.findAllByOrderByIdDesc();

        Map<String, Long> itensPorStatus = new LinkedHashMap<>();
        for (StatusItemDoacao status : StatusItemDoacao.values()) {
            itensPorStatus.put(
                    status.name(),
                    itens.stream().filter(item -> item.getStatus() == status).count()
            );
        }

        Map<String, Long> solicitacoesPorStatus = new LinkedHashMap<>();
        for (StatusSolicitacao status : StatusSolicitacao.values()) {
            solicitacoesPorStatus.put(
                    status.name(),
                    solicitacoes.stream().filter(s -> s.getStatus() == status).count()
            );
        }

        Map<Long, List<Solicitacao>> pendentesPorBeneficiario = solicitacoes.stream()
                .filter(s -> s.getStatus() == StatusSolicitacao.PENDENTE)
                .collect(Collectors.groupingBy(s -> s.getBeneficiario().getId()));

        List<RelatorioResumoDTO.BeneficiarioPendente> prioritarios =
                pendentesPorBeneficiario.values().stream()
                        .map(lista -> new RelatorioResumoDTO.BeneficiarioPendente(
                                lista.get(0).getBeneficiario(),
                                lista.size()
                        ))
                        .sorted(Comparator
                                .comparingInt((RelatorioResumoDTO.BeneficiarioPendente b) ->
                                        b.getNivelPrioridade().getPeso())
                                .reversed()
                                .thenComparing(Comparator.comparingLong(
                                        RelatorioResumoDTO.BeneficiarioPendente::getSolicitacoesPendentes
                                ).reversed()))
                        .toList();

        long totalUnidades = doacoes.stream()
                .mapToLong(doacao -> doacao.getQuantidade())
                .sum();

        return new RelatorioResumoDTO(
                doacoes.size(),
                totalUnidades,
                itensPorStatus,
                solicitacoesPorStatus,
                prioritarios
        );
    }
}
