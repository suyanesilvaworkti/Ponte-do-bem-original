package br.com.pontedobem.service;

import br.com.pontedobem.dto.doacoes.doacaoEfetivada.DoacaoEfetivadaRespostaDTO;
import br.com.pontedobem.entity.DoacaoEfetivada;
import br.com.pontedobem.repository.DoacaoEfetivadaRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class DoacaoEfetivadaService {

    private final DoacaoEfetivadaRepository doacaoEfetivadaRepository;

    public DoacaoEfetivadaService(
            DoacaoEfetivadaRepository doacaoEfetivadaRepository
    ) {
        this.doacaoEfetivadaRepository = doacaoEfetivadaRepository;
    }

    @Transactional(readOnly = true)
    public List<DoacaoEfetivadaRespostaDTO> listar(Authentication authentication) {
        List<DoacaoEfetivada> doacoes;

        if (temPerfil(authentication, "ROLE_ADMIN")) {
            doacoes = doacaoEfetivadaRepository.findAllByOrderByIdDesc();
        } else if (temPerfil(authentication, "ROLE_DOADOR")) {
            doacoes = doacaoEfetivadaRepository
                    .findByDoadorUsuarioEmailOrderByIdDesc(authentication.getName());
        } else {
            doacoes = doacaoEfetivadaRepository
                    .findByBeneficiarioUsuarioEmailOrderByIdDesc(authentication.getName());
        }

        return doacoes.stream().map(DoacaoEfetivadaRespostaDTO::new).toList();
    }

    private boolean temPerfil(Authentication authentication, String perfil) {
        return authentication.getAuthorities().stream()
                .anyMatch(authority -> authority.getAuthority().equals(perfil));
    }
}
