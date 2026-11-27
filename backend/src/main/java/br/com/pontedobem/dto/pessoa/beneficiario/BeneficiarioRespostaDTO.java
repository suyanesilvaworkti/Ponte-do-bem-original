package br.com.pontedobem.dto.pessoa.beneficiario;

import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.enums.NivelPrioridade;

public class BeneficiarioRespostaDTO {

    private Long id;
    private String nome;
    private String telefone;
    private String email;
    private String endereco;
    private Long tipoBeneficiarioId;
    private String tipoBeneficiarioNome;
    private boolean ativo;
    private NivelPrioridade nivelPrioridade;

    public BeneficiarioRespostaDTO(Beneficiario beneficiario){
        var tipoBeneficiario = beneficiario.getTipoBeneficiario();

        this.id = beneficiario.getId();
        this.nome = beneficiario.getNome();
        this.telefone = beneficiario.getTelefone();
        this.email = beneficiario.getEmail();
        this.endereco = beneficiario.getEndereco();
        this.tipoBeneficiarioId = tipoBeneficiario == null ? null : tipoBeneficiario.getId();
        this.tipoBeneficiarioNome = tipoBeneficiario == null ? null : tipoBeneficiario.getNome();
        this.ativo = beneficiario.isAtivo();
        this.nivelPrioridade = beneficiario.getNivelPrioridade();
    }

    public Long getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public String getEmail() {
        return email;
    }

    public String getEndereco() {
        return endereco;
    }

    public Long getTipoBeneficiarioId() {
        return tipoBeneficiarioId;
    }

    public String getTipoBeneficiarioNome() {
        return tipoBeneficiarioNome;
    }

    public NivelPrioridade getNivelPrioridade() {
        return nivelPrioridade;
    }

    public boolean isAtivo() {
        return ativo;
    }
}
