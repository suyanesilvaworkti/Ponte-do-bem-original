package br.com.pontedobem.entity;

import br.com.pontedobem.enums.CategoriaItem;
import br.com.pontedobem.enums.EstadoConservacao;
import br.com.pontedobem.enums.StatusItemDoacao;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import jakarta.persistence.Column;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.EnumType;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.FetchType;
import jakarta.persistence.PrePersist;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

import java.time.LocalDateTime;

@Entity
@Table(name = "ido_item_doacao")
public class ItemDoacao {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name="ido_id")
    private Long id;

    @Column(name="ido_nome", nullable = false, length = 150)
    private String nome;

    @Enumerated(EnumType.STRING)
    @Column(name = "ido_categoria", nullable = false)
    private CategoriaItem categoriaItem;

    @Column(name = "ido_descricao", columnDefinition = "TEXT")
    private String descricao;

    @NotNull(message = "A quantidade é obrigatória.")
    @Min(value = 0, message = "A quantidade não pode ser negativa.")
    @Column(name = "ido_quantidade", nullable = false)
    private Integer quantidade;

    @Enumerated(EnumType.STRING)
    @Column(name = "ido_estado_conservacao", nullable = false)
    private EstadoConservacao estadoConservacao;

    @Column(name = "ido_data_cadastro", nullable = false)
    private LocalDateTime dataCadastro;

    @Enumerated(EnumType.STRING)
    @Column(name = "ido_status", nullable = false)
    private StatusItemDoacao status = StatusItemDoacao.DISPONIVEL;

    @Column(name = "ido_ativo", nullable = false)
    private boolean ativo = true;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "psa_id", nullable = false)
    private Doador doador;

    protected ItemDoacao(){}

    public ItemDoacao(
            String nome,
            CategoriaItem categoriaItem,
            String descricao,
            EstadoConservacao estadoConservacao,
            Integer quantidade,
            Doador doador
    ) {
        this.nome = nome;
        this.categoriaItem = categoriaItem;
        this.descricao = descricao;
        this.estadoConservacao = estadoConservacao;
        this.quantidade = quantidade;
        this.doador = doador;
    }

    @PrePersist
    protected void prePersist(){
        this.dataCadastro = LocalDateTime.now();
        if (this.status == null) {
            this.status = StatusItemDoacao.DISPONIVEL;
        }
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public CategoriaItem getCategoriaItem() {
        return categoriaItem;
    }

    public String getDescricao() {
        return descricao;
    }

    public Integer getQuantidade() {
        return quantidade;
    }

    public EstadoConservacao getEstadoConservacao() {
        return estadoConservacao;
    }

    public LocalDateTime getDataCadastro() {
        return dataCadastro;
    }

    public StatusItemDoacao getStatus() {
        return status;
    }

    public boolean isAtivo(){
        return ativo;
    }

    public Doador getDoador() {
        return doador;
    }

    public void setDoador(Doador doador) {
        this.doador = doador;
    }

    public void setEstadoConservacao(EstadoConservacao estadoConservacao) {
        this.estadoConservacao = estadoConservacao;
    }

    public void setQuantidade(Integer quantidade) {
        this.quantidade = quantidade;
    }

    public void setDescricao(String descricao) {
        this.descricao = descricao;
    }

    public void setCategoriaItem(CategoriaItem categoriaItem) {
        this.categoriaItem = categoriaItem;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public void setAtivo(boolean ativo){
        this.ativo = ativo;
    }

    public void setStatus(StatusItemDoacao status) {
        this.status = status;
    }
}
