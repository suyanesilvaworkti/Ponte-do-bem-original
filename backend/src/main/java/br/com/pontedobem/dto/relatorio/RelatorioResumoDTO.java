package br.com.pontedobem.dto.relatorio;

import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.enums.NivelPrioridade;

import java.util.List;
import java.util.Map;

public class RelatorioResumoDTO {

    private final long totalDoacoesEfetivadas;
    private final long totalUnidadesEntregues;
    private final Map<String, Long> itensPorStatus;
    private final Map<String, Long> solicitacoesPorStatus;
    private final List<BeneficiarioPendente> beneficiariosPrioritarios;

    public RelatorioResumoDTO(
            long totalDoacoesEfetivadas,
            long totalUnidadesEntregues,
            Map<String, Long> itensPorStatus,
            Map<String, Long> solicitacoesPorStatus,
            List<BeneficiarioPendente> beneficiariosPrioritarios
    ) {
        this.totalDoacoesEfetivadas = totalDoacoesEfetivadas;
        this.totalUnidadesEntregues = totalUnidadesEntregues;
        this.itensPorStatus = itensPorStatus;
        this.solicitacoesPorStatus = solicitacoesPorStatus;
        this.beneficiariosPrioritarios = beneficiariosPrioritarios;
    }

    public long getTotalDoacoesEfetivadas() {
        return totalDoacoesEfetivadas;
    }

    public long getTotalUnidadesEntregues() {
        return totalUnidadesEntregues;
    }

    public Map<String, Long> getItensPorStatus() {
        return itensPorStatus;
    }

    public Map<String, Long> getSolicitacoesPorStatus() {
        return solicitacoesPorStatus;
    }

    public List<BeneficiarioPendente> getBeneficiariosPrioritarios() {
        return beneficiariosPrioritarios;
    }

    public static class BeneficiarioPendente {

        private final Long beneficiarioId;
        private final String beneficiarioNome;
        private final NivelPrioridade nivelPrioridade;
        private final long solicitacoesPendentes;

        public BeneficiarioPendente(Beneficiario beneficiario, long solicitacoesPendentes) {
            this.beneficiarioId = beneficiario.getId();
            this.beneficiarioNome = beneficiario.getNome();
            this.nivelPrioridade = beneficiario.getNivelPrioridade();
            this.solicitacoesPendentes = solicitacoesPendentes;
        }

        public Long getBeneficiarioId() {
            return beneficiarioId;
        }

        public String getBeneficiarioNome() {
            return beneficiarioNome;
        }

        public NivelPrioridade getNivelPrioridade() {
            return nivelPrioridade;
        }

        public long getSolicitacoesPendentes() {
            return solicitacoesPendentes;
        }
    }
}
