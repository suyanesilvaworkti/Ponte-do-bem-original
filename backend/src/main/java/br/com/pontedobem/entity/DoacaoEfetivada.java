package br.com.pontedobem.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;

import java.time.LocalDateTime;

@Entity
@Table(name = "def_doacao_efetivada")
public class DoacaoEfetivada {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "def_id")
    private Long id;

    @OneToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "sco_id", nullable = false, unique = true)
    private Solicitacao solicitacao;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ido_id", nullable = false)
    private ItemDoacao item;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ddr_id", nullable = false)
    private Doador doador;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bno_id", nullable = false)
    private Beneficiario beneficiario;

    @Column(name = "def_quantidade", nullable = false)
    private Integer quantidade;

    @Column(name = "def_data", nullable = false)
    private LocalDateTime data;

    @Column(name = "def_observacoes", columnDefinition = "TEXT")
    private String observacoes;

    protected DoacaoEfetivada() {
    }

    public DoacaoEfetivada(Solicitacao solicitacao, String observacoes) {
        this.solicitacao = solicitacao;
        this.item = solicitacao.getItem();
        this.doador = solicitacao.getItem().getDoador();
        this.beneficiario = solicitacao.getBeneficiario();
        this.quantidade = solicitacao.getQuantidadeSolicitada();
        this.data = LocalDateTime.now();
        this.observacoes = observacoes;
    }

    public Long getId() {
        return id;
    }

    public Solicitacao getSolicitacao() {
        return solicitacao;
    }

    public ItemDoacao getItem() {
        return item;
    }

    public Doador getDoador() {
        return doador;
    }

    public Beneficiario getBeneficiario() {
        return beneficiario;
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
