package br.com.pontedobem.dto.doacoes.itemDoacoes;

import br.com.pontedobem.enums.StatusItemDoacao;
import jakarta.validation.constraints.NotNull;

public class ItemDoacaoStatusDTO {

    @NotNull(message = "O status é obrigatório")
    private StatusItemDoacao status;

    public StatusItemDoacao getStatus() {
        return status;
    }

    public void setStatus(StatusItemDoacao status) {
        this.status = status;
    }
}
