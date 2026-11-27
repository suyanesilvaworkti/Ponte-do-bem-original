package br.com.pontedobem.dto.doacoes.doacaoEfetivada;

import br.com.pontedobem.entity.DoacaoEfetivada;

import java.time.LocalDateTime;

public class DoacaoEfetivadaRespostaDTO {

    private final Long id;
    private final Long solicitacaoId;
    private final Long itemId;
    private final String itemNome;
    private final Long doadorId;
    private final String doadorNome;
    private final Long beneficiarioId;
    private final String beneficiarioNome;
    private final Integer quantidade;
    private final LocalDateTime data;
    private final String observacoes;

    public DoacaoEfetivadaRespostaDTO(DoacaoEfetivada doacao) {
        this.id = doacao.getId();
        this.solicitacaoId = doacao.getSolicitacao().getId();
        this.itemId = doacao.getItem().getId();
        this.itemNome = doacao.getItem().getNome();
        this.doadorId = doacao.getDoador().getId();
        this.doadorNome = doacao.getDoador().getNome();
        this.beneficiarioId = doacao.getBeneficiario().getId();
        this.beneficiarioNome = doacao.getBeneficiario().getNome();
        this.quantidade = doacao.getQuantidade();
        this.data = doacao.getData();
        this.observacoes = doacao.getObservacoes();
    }

    public Long getId() {
        return id;
    }

    public Long getSolicitacaoId() {
        return solicitacaoId;
    }

    public Long getItemId() {
        return itemId;
    }

    public String getItemNome() {
        return itemNome;
    }

    public Long getDoadorId() {
        return doadorId;
    }

    public String getDoadorNome() {
        return doadorNome;
    }

    public Long getBeneficiarioId() {
        return beneficiarioId;
    }

    public String getBeneficiarioNome() {
        return beneficiarioNome;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public LocalDateTime getData() {
        return data;
    }

    public String getObservacoes() {
        return observacoes;
    }
}
