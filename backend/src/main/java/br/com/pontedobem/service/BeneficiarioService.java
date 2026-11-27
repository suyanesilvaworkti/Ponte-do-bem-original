package br.com.pontedobem.service;

import br.com.pontedobem.dto.pessoa.beneficiario.BeneficiarioCadastroDTO;
import br.com.pontedobem.dto.pessoa.beneficiario.BeneficiarioRespostaDTO;
import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.entity.TipoBeneficiario;
import br.com.pontedobem.enums.PerfilUsuario;
import br.com.pontedobem.exception.EmailJaCadastradoException;
import br.com.pontedobem.exception.RecursoNaoEncontradoException;
import br.com.pontedobem.repository.BeneficiarioRepository;
import br.com.pontedobem.repository.PessoaRepository;
import br.com.pontedobem.repository.TipoBeneficiarioRepository;
import br.com.pontedobem.repository.UsuarioRepository;
import br.com.pontedobem.entity.Usuario;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Comparator;
import java.util.List;

@Service
public class BeneficiarioService {

    private final BeneficiarioRepository beneficiarioRepository;
    private final PessoaRepository pessoaRepository;
    private final TipoBeneficiarioRepository tipoBeneficiarioRepository;
    private final UsuarioService usuarioService;
    private final UsuarioRepository usuarioRepository;

    public BeneficiarioService(
            BeneficiarioRepository beneficiarioRepository,
            PessoaRepository pessoaRepository,
            TipoBeneficiarioRepository tipoBeneficiarioRepository,
            UsuarioService usuarioService,
            UsuarioRepository usuarioRepository
    ){
        this.beneficiarioRepository = beneficiarioRepository;
        this.pessoaRepository = pessoaRepository;
        this.tipoBeneficiarioRepository = tipoBeneficiarioRepository;
        this.usuarioService = usuarioService;
        this.usuarioRepository = usuarioRepository;
    }

    public List<Beneficiario> listarTodos(){
        return this.beneficiarioRepository.findByAtivoTrue()
                .stream()
                .sorted(Comparator
                        .comparingInt((Beneficiario b) -> b.getNivelPrioridade().getPeso())
                        .reversed()
                        .thenComparing(Beneficiario::getNome, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    public Beneficiario buscarPorId(Long id){
        Beneficiario beneficiario = this.beneficiarioRepository.findWithTipoBeneficiarioById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Beneficiario não encontrado. ID: " + id
                ));

        if (!beneficiario.isAtivo()) {
            throw new RecursoNaoEncontradoException(
                    "Beneficiário desativado. ID: " + id
            );
        }

        return beneficiario;
    }

    private TipoBeneficiario buscarTipoBeneficiario(Long id) {

        TipoBeneficiario tipoBeneficiario = tipoBeneficiarioRepository
                .findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Tipo de beneficiário não encontrado. ID: " + id
                ));

        if (!tipoBeneficiario.isAtivo()) {
            throw new RecursoNaoEncontradoException(
                    "O tipo de beneficiário informado está desativado."
            );
        }

        return tipoBeneficiario;
    }

    @Transactional
    public Beneficiario cadastrarBeneficiario(BeneficiarioCadastroDTO dto){

        if(this.pessoaRepository.existsByEmail(dto.getEmail())){
            throw new EmailJaCadastradoException(
                    "Não foi possível concluir o cadastro com os dados informados."
            );
        }

        TipoBeneficiario tipoBeneficiario = this.tipoBeneficiarioRepository
                .findById(dto.getTipoBeneficiarioId())
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Tipo de beneficiario não encontra. ID: "
                                + dto.getTipoBeneficiarioId()
                ));

        if(!tipoBeneficiario.isAtivo()){
            throw new RecursoNaoEncontradoException(
                    "O tipo de beneficiario informado esta desativado."
            );
        }

        Beneficiario beneficiario = new Beneficiario(
                dto.getNome(),
                dto.getTelefone(),
                dto.getEmail(),
                dto.getEndereco(),
                tipoBeneficiario
        );

        beneficiario.setNivelPrioridade(dto.getNivelPrioridade());

        usuarioService.criarUsuarioProvisorioParaPessoa(
                beneficiario,
                PerfilUsuario.BENEFICIARIO
        );

        return this.beneficiarioRepository.save(beneficiario);
    }

    @Transactional
    public BeneficiarioRespostaDTO atualizarBeneficiario(
            Long id,
            BeneficiarioCadastroDTO dto
    ) {

        Beneficiario beneficiario = buscarPorId(id);

        if (this.pessoaRepository.existsByEmailAndIdNot(dto.getEmail(), id)) {
            throw new EmailJaCadastradoException(
                    "Não foi possível concluir o cadastro com os dados informados."
            );
        }

        Usuario usuarioVinculado = beneficiario.getUsuario();
        Usuario usuarioComEmail = usuarioRepository.findByEmail(dto.getEmail()).orElse(null);
        if (usuarioComEmail != null
                && (usuarioVinculado == null
                || !usuarioComEmail.getId().equals(usuarioVinculado.getId()))) {
            throw new EmailJaCadastradoException(
                    "Não foi possível concluir o cadastro com os dados informados."
            );
        }

        TipoBeneficiario tipoBeneficiario =
                buscarTipoBeneficiario(dto.getTipoBeneficiarioId());

        beneficiario.setNome(dto.getNome());
        beneficiario.setTelefone(dto.getTelefone());
        beneficiario.setEmail(dto.getEmail());
        beneficiario.setEndereco(dto.getEndereco());
        beneficiario.setTipoBeneficiario(tipoBeneficiario);
        if (dto.getNivelPrioridade() != null) {
            beneficiario.setNivelPrioridade(dto.getNivelPrioridade());
        }

        if (usuarioVinculado != null) {
            usuarioVinculado.setNome(dto.getNome());
            usuarioVinculado.setEmail(dto.getEmail());
            usuarioRepository.save(usuarioVinculado);
        }

        Beneficiario beneficiarioSalvo =
                beneficiarioRepository.save(beneficiario);

        return new BeneficiarioRespostaDTO(beneficiarioSalvo);
    }

    @Transactional
    public void desativarBeneficiario(Long id){
        Beneficiario beneficiario = buscarPorId(id);

        beneficiario.setAtivo(false);

        Usuario usuario = beneficiario.getUsuario();
        if (usuario != null) {
            usuario.setAtivo(false);
            usuarioRepository.save(usuario);
        }

        beneficiarioRepository.save(beneficiario);
    }
}
