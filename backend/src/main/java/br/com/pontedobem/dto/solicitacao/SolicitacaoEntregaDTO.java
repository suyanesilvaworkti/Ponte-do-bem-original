package br.com.pontedobem.dto.solicitacao;

import jakarta.validation.constraints.Size;

public class SolicitacaoEntregaDTO {

    @Size(max = 4000, message = "As observações devem ter no máximo 4000 caracteres")
    private String observacoes;

    public String getObservacoes() {
        return observacoes;
    }

    public void setObservacoes(String observacoes) {
        this.observacoes = observacoes;
    }
}
