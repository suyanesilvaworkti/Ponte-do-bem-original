package br.com.pontedobem.entity;

import br.com.pontedobem.enums.NivelPrioridade;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "bno_beneficiario")
public class Beneficiario extends Pessoa {

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "tbo_id", nullable = true)
    private TipoBeneficiario tipoBeneficiario;

    @Enumerated(EnumType.STRING)
    @Column(name = "bno_nivel_prioridade", length = 20)
    private NivelPrioridade nivelPrioridade = NivelPrioridade.MEDIA;

    protected Beneficiario(){
        super();
    }

    public Beneficiario(
            String nome,
            String telefone,
            String email,
            String endereco,
            TipoBeneficiario tipoBeneficiario
    ) {
        super(nome, telefone, email, endereco);
        this.tipoBeneficiario = tipoBeneficiario;
    }

    public TipoBeneficiario getTipoBeneficiario(){
        return this.tipoBeneficiario;
    }

    public void setTipoBeneficiario(TipoBeneficiario tipoBeneficiario){
        this.tipoBeneficiario = tipoBeneficiario;
    }

    public NivelPrioridade getNivelPrioridade() {
        return this.nivelPrioridade == null
                ? NivelPrioridade.MEDIA
                : this.nivelPrioridade;
    }

    public void setNivelPrioridade(NivelPrioridade nivelPrioridade) {
        this.nivelPrioridade = nivelPrioridade == null
                ? NivelPrioridade.MEDIA
                : nivelPrioridade;
    }
}
