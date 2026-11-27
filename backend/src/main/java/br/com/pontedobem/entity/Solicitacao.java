package br.com.pontedobem.entity;

import br.com.pontedobem.enums.StatusSolicitacao;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

@Entity
@Table(name = "sco_solicitacao")
public class Solicitacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "sco_id")
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "bno_id", nullable = false)
    private Beneficiario beneficiario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ido_id", nullable = false)
    private ItemDoacao item;

    @NotNull
    @Min(1)
    @Column(name = "sco_quantidade_solicitada", nullable = false)
    private Integer quantidadeSolicitada;

    @NotBlank
    @Column(name = "sco_justificativa", nullable = false, columnDefinition = "TEXT")
    private String justificativa;

    @Column(name = "sco_motivo_recusa", columnDefinition = "TEXT")
    private String motivoRecusa;

    @Enumerated(EnumType.STRING)
    @Column(name = "sco_status", nullable = false, length = 40)
    private StatusSolicitacao status = StatusSolicitacao.PENDENTE;

    protected Solicitacao() {
    }

    public Solicitacao(
            Beneficiario beneficiario,
            ItemDoacao item,
            Integer quantidadeSolicitada,
            String justificativa
    ) {
        this.beneficiario = beneficiario;
        this.item = item;
        this.quantidadeSolicitada = quantidadeSolicitada;
        this.justificativa = justificativa;
        this.status = StatusSolicitacao.PENDENTE;
    }

    @PrePersist
    protected void prePersist() {
        if (this.status == null) {
            this.status = StatusSolicitacao.PENDENTE;
        }
    }

    public Long getId() {
        return id;
    }

    public Beneficiario getBeneficiario() {
        return beneficiario;
    }

    public ItemDoacao getItem() {
        return item;
    }

    public Integer getQuantidadeSolicitada() {
        return quantidadeSolicitada;
    }

    public String getJustificativa() {
        return justificativa;
    }

    public StatusSolicitacao getStatus() {
        return status;
    }

    public String getMotivoRecusa() {
        return motivoRecusa;
    }

    public void aprovar() {
        this.status = StatusSolicitacao.APROVADA;
        this.motivoRecusa = null;
    }

    public void atender() {
        this.status = StatusSolicitacao.ATENDIDA;
    }

    public void recusar(String motivoRecusa) {
        this.status = StatusSolicitacao.RECUSADA;
        this.motivoRecusa = motivoRecusa;
    }
}
