
package br.com.pontedobem.dto.pessoa.beneficiario;

import br.com.pontedobem.enums.NivelPrioridade;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public class BeneficiarioCadastroDTO {

    @NotBlank(message = "Nome é obrigatório")
    @Size(max = 150, message = "O nome deve ter no máximo 150 caracteres")
    private String nome;

    @NotBlank(message = "Telefone é obrigatório")
    @Size(max = 20, message = "O telefone deve ter no máximo 20 caracteres")
    private String telefone;

    @NotBlank(message = "Email é obrigatório")
    @Size(max = 150, message = "O email pode conter no máximo 150 caracteres")
    @Email(message = "Informe um email válido")
    private String email;

    @NotBlank(message = "Endereço é obrigatório")
    @Size(max = 255, message = "O endereço pode conter no máximo 255 caracteres")
    private String endereco;

    @NotNull(message = "Tipo de beneficiário é obrigatório")
    @Positive(message = "Informe um ID de tipo de beneficiário válido")
    private Long tipoBeneficiarioId;

    private NivelPrioridade nivelPrioridade;

    public BeneficiarioCadastroDTO() {}

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = nome;
    }

    public String getTelefone() {
        return telefone;
    }

    public Long getTipoBeneficiarioId() {
        return tipoBeneficiarioId;
    }

    public void setTelefone(String telefone) {
        this.telefone = telefone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getEndereco() {
        return endereco;
    }

    public void setEndereco(String endereco) {
        this.endereco = endereco;
    }

    public NivelPrioridade getNivelPrioridade() {
        return nivelPrioridade;
    }

    public void setNivelPrioridade(NivelPrioridade nivelPrioridade) {
        this.nivelPrioridade = nivelPrioridade;
    }

    public void setTipoBeneficiarioId(Long tipoBeneficiarioId) {
        this.tipoBeneficiarioId = tipoBeneficiarioId;
    }
}
