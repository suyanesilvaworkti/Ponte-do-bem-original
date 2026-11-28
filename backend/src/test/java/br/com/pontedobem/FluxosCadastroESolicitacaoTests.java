package br.com.pontedobem;

import br.com.pontedobem.dto.pessoa.beneficiario.BeneficiarioCadastroDTO;
import br.com.pontedobem.dto.pessoa.doador.DoadorCadastroDTO;
import br.com.pontedobem.dto.solicitacao.SolicitacaoCadastroDTO;
import br.com.pontedobem.dto.usuario.UsuarioCadastroDTO;
import br.com.pontedobem.entity.Beneficiario;
import br.com.pontedobem.entity.Doador;
import br.com.pontedobem.entity.ItemDoacao;
import br.com.pontedobem.entity.TipoBeneficiario;
import br.com.pontedobem.entity.Usuario;
import br.com.pontedobem.enums.CategoriaItem;
import br.com.pontedobem.enums.EstadoConservacao;
import br.com.pontedobem.enums.PerfilUsuario;
import br.com.pontedobem.exception.EmailJaCadastradoException;
import br.com.pontedobem.exception.RecursoNaoEncontradoException;
import br.com.pontedobem.repository.BeneficiarioRepository;
import br.com.pontedobem.repository.DoadorRepository;
import br.com.pontedobem.repository.ItemDoacaoRepository;
import br.com.pontedobem.repository.TipoBeneficiarioRepository;
import br.com.pontedobem.repository.UsuarioRepository;
import br.com.pontedobem.service.BeneficiarioService;
import br.com.pontedobem.service.DoadorService;
import br.com.pontedobem.service.SolicitacaoService;
import br.com.pontedobem.service.UsuarioService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

@SpringBootTest
@Transactional
class FluxosCadastroESolicitacaoTests {

    @Autowired
    private WebApplicationContext context;

    private final ObjectMapper objectMapper = new ObjectMapper();

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private BeneficiarioRepository beneficiarioRepository;

    @Autowired
    private DoadorRepository doadorRepository;

    @Autowired
    private ItemDoacaoRepository itemDoacaoRepository;

    @Autowired
    private TipoBeneficiarioRepository tipoBeneficiarioRepository;

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private BeneficiarioService beneficiarioService;

    @Autowired
    private DoadorService doadorService;

    @Autowired
    private SolicitacaoService solicitacaoService;

    @Autowired
    private PasswordEncoder passwordEncoder;

    private MockMvc mockMvc;

    @BeforeEach
    void configurarMockMvc() {
        mockMvc = MockMvcBuilders.webAppContextSetup(context)
                .apply(springSecurity())
                .build();
    }

    @Test
    void cadastroPublicoCriaBeneficiarioEDoadorSemCamposAdicionais() throws Exception {
        String beneficiarioJson = """
                {"nome":"Ana Beneficiaria","email":"ana.beneficiaria@test.local","senha":"senha-segura-1"}
                """;
        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(beneficiarioJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("BENEFICIARIO"))
                .andExpect(jsonPath("$.deveAlterarSenha").value(false));

        Beneficiario beneficiario = beneficiarioRepository
                .findByUsuarioEmail("ana.beneficiaria@test.local")
                .orElseThrow();
        assertEquals("Ana Beneficiaria", beneficiario.getNome());
        assertNull(beneficiario.getTelefone());
        assertNull(beneficiario.getTipoBeneficiario());

        String doadorJson = """
                {"nome":"Bruno Doador","email":"bruno.doador@test.local","senha":"senha-segura-2"}
                """;
        mockMvc.perform(post("/api/usuarios/doadores")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(doadorJson))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.perfil").value("DOADOR"))
                .andExpect(jsonPath("$.deveAlterarSenha").value(false));

        assertTrue(doadorRepository.findByAtivoTrue().stream()
                .anyMatch(doador -> doador.getEmail().equals("bruno.doador@test.local")));
    }

    @Test
    void cadastroAdministrativoDePessoaCriaContaProvisoriaCriptografada() {
        TipoBeneficiario tipo = tipoBeneficiarioRepository.save(
                new TipoBeneficiario("Família", "Cadastro de teste")
        );

        BeneficiarioCadastroDTO beneficiarioDTO = new BeneficiarioCadastroDTO();
        beneficiarioDTO.setNome("Carla Beneficiaria");
        beneficiarioDTO.setTelefone("11999990000");
        beneficiarioDTO.setEmail("carla.admin@test.local");
        beneficiarioDTO.setEndereco("Rua de teste");
        beneficiarioDTO.setTipoBeneficiarioId(tipo.getId());
        Beneficiario beneficiario = beneficiarioService.cadastrarBeneficiario(beneficiarioDTO);

        Usuario contaBeneficiario = usuarioRepository.findByEmail(beneficiario.getEmail()).orElseThrow();
        assertEquals(beneficiario.getId(), beneficiarioRepository
                .findByUsuarioEmail(contaBeneficiario.getEmail()).orElseThrow().getId());
        assertEquals(PerfilUsuario.BENEFICIARIO, contaBeneficiario.getPerfil());
        assertTrue(contaBeneficiario.isDeveAlterarSenha());
        assertTrue(passwordEncoder.matches(beneficiario.getNome(), contaBeneficiario.getPassword()));
        assertFalse(beneficiario.getNome().equals(contaBeneficiario.getPassword()));

        beneficiarioDTO.setEmail("carla.atualizada@test.local");
        beneficiarioDTO.setNome("Carla Atualizada");
        beneficiarioService.atualizarBeneficiario(beneficiario.getId(), beneficiarioDTO);
        assertTrue(usuarioRepository.findByEmail("carla.admin@test.local").isEmpty());
        assertEquals("Carla Atualizada", usuarioRepository
                .findByEmail("carla.atualizada@test.local").orElseThrow().getNome());
        beneficiarioService.desativarBeneficiario(beneficiario.getId());
        assertFalse(usuarioRepository.findByEmail("carla.atualizada@test.local")
                .orElseThrow().isAtivo());

        DoadorCadastroDTO doadorDTO = new DoadorCadastroDTO();
        doadorDTO.setNome("Diego Doador");
        doadorDTO.setTelefone("11999990001");
        doadorDTO.setEmail("diego.admin@test.local");
        doadorDTO.setEndereco("Avenida de teste");
        Doador doador = doadorService.cadastrarDoador(doadorDTO);

        Usuario contaDoador = usuarioRepository.findByEmail(doador.getEmail()).orElseThrow();
        assertEquals(PerfilUsuario.DOADOR, contaDoador.getPerfil());
        assertTrue(contaDoador.isDeveAlterarSenha());
        assertTrue(passwordEncoder.matches(doador.getNome(), contaDoador.getPassword()));

        doadorDTO.setEmail("diego.atualizado@test.local");
        doadorDTO.setNome("Diego Atualizado");
        doadorService.atualizarDoador(doador.getId(), doadorDTO);
        assertTrue(usuarioRepository.findByEmail("diego.admin@test.local").isEmpty());
        assertEquals("Diego Atualizado", usuarioRepository
                .findByEmail("diego.atualizado@test.local").orElseThrow().getNome());
        doadorService.desativarDoador(doador.getId());
        assertFalse(usuarioRepository.findByEmail("diego.atualizado@test.local")
                .orElseThrow().isAtivo());
    }

    @Test
    void previneContaDuplicadaEEmailJaUtilizado() throws Exception {
        UsuarioCadastroDTO dto = usuarioDTO(
                "Elisa Beneficiaria", "elisa.duplicada@test.local", "senha-segura-3"
        );
        usuarioService.cadastrarUsuario(dto);
        assertThrows(EmailJaCadastradoException.class, () ->
                usuarioService.cadastrarUsuario(dto)
        );
        assertEquals(1, beneficiarioRepository.findByAtivoTrue().stream()
                .filter(beneficiario -> beneficiario.getEmail().equals(dto.getEmail()))
                .count());

        mockMvc.perform(post("/api/usuarios")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(dto)))
                .andExpect(status().isConflict());
    }

    @Test
    void trocaSenhaProvisoriaLiberaAcessoEEmiteNovoToken() throws Exception {
        DoadorCadastroDTO dto = new DoadorCadastroDTO();
        dto.setNome("Fabio Doador");
        dto.setTelefone("11999990002");
        dto.setEmail("fabio.provisorio@test.local");
        dto.setEndereco("Rua provisória");
        doadorService.cadastrarDoador(dto);

        String tokenProvisorio = login(dto.getEmail(), dto.getNome());
        mockMvc.perform(get("/api/itens-doacao").header("Authorization", bearer(tokenProvisorio)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/usuarios")
                        .header("Authorization", bearer(tokenProvisorio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isForbidden());

        String trocaJson = """
                {"novaSenha":"senha-nova-segura"}
                """;
        MvcResult resultadoTroca = mockMvc.perform(post("/api/auth/alterar-senha")
                        .header("Authorization", bearer(tokenProvisorio))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(trocaJson))
                .andExpect(status().isOk())
                .andReturn();
        String novoToken = objectMapper.readTree(
                resultadoTroca.getResponse().getContentAsString()
        ).get("accessToken").asText();

        mockMvc.perform(get("/api/itens-doacao").header("Authorization", bearer(novoToken)))
                .andExpect(status().isOk());
        String tokenAposNovoLogin = login(dto.getEmail(), "senha-nova-segura");
        mockMvc.perform(get("/api/itens-doacao")
                        .header("Authorization", bearer(tokenAposNovoLogin)))
                .andExpect(status().isOk());
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(java.util.Map.of(
                                "email", dto.getEmail(),
                                "senha", dto.getNome()
                        ))))
                .andExpect(status().isUnauthorized());

        Usuario usuario = usuarioRepository.findByEmail(dto.getEmail()).orElseThrow();
        assertFalse(usuario.isDeveAlterarSenha());
        assertTrue(passwordEncoder.matches("senha-nova-segura", usuario.getPassword()));
        assertFalse(passwordEncoder.matches(dto.getNome(), usuario.getPassword()));
    }

    @Test
    void beneficiarioSolicitaEmNomeProprioEAdminPodeEscolherBeneficiario() throws Exception {
        UsuarioCadastroDTO cadastro = usuarioDTO(
                "Gabriela Beneficiaria", "gabriela.solicita@test.local", "senha-segura-4"
        );
        Usuario usuarioBeneficiario = usuarioService.cadastrarUsuario(cadastro);
        Beneficiario beneficiario = beneficiarioRepository
                .findByUsuarioEmail(usuarioBeneficiario.getEmail()).orElseThrow();
        ItemDoacao item = criarItem("Cobertor", 5);
        String tokenBeneficiario = login(cadastro.getEmail(), cadastro.getSenha());

        mockMvc.perform(get("/api/itens-doacao").header("Authorization", bearer(tokenBeneficiario)))
                .andExpect(status().isOk());
        String pedidoBeneficiario = """
                {"itemId":%d,"quantidadeSolicitada":2,"justificativa":"Preciso para minha família."}
                """.formatted(item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoBeneficiario))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.beneficiarioId").value(beneficiario.getId()))
                .andExpect(jsonPath("$.status").value("PENDENTE"));

        UsuarioCadastroDTO segundaConta = usuarioDTO(
                "Helena Beneficiaria", "helena.solicita@test.local", "senha-segura-5"
        );
        usuarioService.cadastrarUsuario(segundaConta);
        Long outroBeneficiarioId = beneficiarioRepository
                .findByUsuarioEmail(segundaConta.getEmail()).orElseThrow().getId();
        String pedidoEmNomeDeOutro = """
                {"beneficiarioId":%d,"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Tentativa inválida."}
                """.formatted(outroBeneficiarioId, item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoEmNomeDeOutro))
                .andExpect(status().isForbidden());

        UsuarioCadastroDTO cadastroDoador = usuarioDTO(
                "Doador sem permissão", "doador.sempermissao@test.local", "senha-segura-7"
        );
        usuarioService.cadastrarUsuario(cadastroDoador, PerfilUsuario.DOADOR);
        String tokenDoador = login(cadastroDoador.getEmail(), cadastroDoador.getSenha());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenDoador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoBeneficiario))
                .andExpect(status().isForbidden());

        String tokenAdmin = criarEAutenticarAdmin();
        String pedidoAdmin = """
                {"beneficiarioId":%d,"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Pedido registrado pela equipe."}
                """.formatted(outroBeneficiarioId, item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoAdmin))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.beneficiarioId").value(outroBeneficiarioId));
        mockMvc.perform(get("/api/solicitacoes").header("Authorization", bearer(tokenAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[1].id").exists());
        mockMvc.perform(get("/api/solicitacoes").header("Authorization", bearer(tokenBeneficiario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1));
    }

    @Test
    void rejeitaQuantidadeInvalidaJustificativaAusenteEItemIndisponivel() throws Exception {
        UsuarioCadastroDTO cadastro = usuarioDTO(
                "Iris Beneficiaria", "iris.validacao@test.local", "senha-segura-6"
        );
        usuarioService.cadastrarUsuario(cadastro);
        String token = login(cadastro.getEmail(), cadastro.getSenha());
        ItemDoacao item = criarItem("Kit de higiene", 2);

        String quantidadeZero = """
                {"itemId":%d,"quantidadeSolicitada":0,"justificativa":"Necessário."}
                """.formatted(item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(quantidadeZero))
                .andExpect(status().isBadRequest());

        String semJustificativa = """
                {"itemId":%d,"quantidadeSolicitada":1,"justificativa":"  "}
                """.formatted(item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(semJustificativa))
                .andExpect(status().isBadRequest());

        String excesso = """
                {"itemId":%d,"quantidadeSolicitada":3,"justificativa":"Necessário."}
                """.formatted(item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(excesso))
                .andExpect(status().isBadRequest());

        item.setStatus(br.com.pontedobem.enums.StatusItemDoacao.RESERVADO);
        itemDoacaoRepository.save(item);
        String itemReservado = """
                {"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Necessário."}
                """.formatted(item.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemReservado))
                .andExpect(status().isBadRequest());
    }

    @Test
    void impedeSolicitacaoQuandoBeneficiarioNaoTemUsuarioAssociado() {
        TipoBeneficiario tipo = tipoBeneficiarioRepository.save(
                new TipoBeneficiario("Apoio", "Teste")
        );
        Beneficiario beneficiario = beneficiarioRepository.save(
                new Beneficiario("Joana sem conta", "11999990003", "joana.semconta@test.local", "Rua", tipo)
        );
        assertNotNull(beneficiario.getId());

        ItemDoacao item = criarItem("Cesta", 2);
        SolicitacaoCadastroDTO dto = new SolicitacaoCadastroDTO();
        dto.setItemId(item.getId());
        dto.setQuantidadeSolicitada(1);
        dto.setJustificativa("Preciso do item.");
        UsernamePasswordAuthenticationToken authentication =
                new UsernamePasswordAuthenticationToken(
                        "joana.semconta@test.local",
                        null,
                        java.util.List.of(new SimpleGrantedAuthority("ROLE_BENEFICIARIO"))
                );
        assertThrows(RecursoNaoEncontradoException.class, () ->
                solicitacaoService.cadastrar(dto, authentication)
        );
    }

    @Test
    void adminDecideSolicitacaoUmaUnicaVezEBeneficiarioRecebeMotivoDaRecusa() throws Exception {
        UsuarioCadastroDTO cadastro = usuarioDTO(
                "Marina Beneficiaria", "marina.decisao@test.local", "senha-segura-8"
        );
        usuarioService.cadastrarUsuario(cadastro);
        String tokenBeneficiario = login(cadastro.getEmail(), cadastro.getSenha());
        ItemDoacao item = criarItem("Cobertor para decisão", 4);
        String pedido = """
                {"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Preciso deste item."}
                """.formatted(item.getId());
        MvcResult criado = mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedido))
                .andExpect(status().isCreated())
                .andReturn();
        long primeiraSolicitacao = objectMapper.readTree(
                criado.getResponse().getContentAsString()
        ).get("id").asLong();

        String tokenDoador = criarTokenDoador("Doador sem decisão", "doador.decisao@test.local");
        mockMvc.perform(post("/api/solicitacoes/{id}/aprovar", primeiraSolicitacao)
                        .header("Authorization", bearer(tokenDoador)))
                .andExpect(status().isForbidden());
        mockMvc.perform(post("/api/solicitacoes/{id}/aprovar", primeiraSolicitacao)
                        .header("Authorization", bearer(tokenBeneficiario)))
                .andExpect(status().isForbidden());

        String tokenAdmin = criarEAutenticarAdmin();
        mockMvc.perform(post("/api/solicitacoes/{id}/aprovar", primeiraSolicitacao)
                        .header("Authorization", bearer(tokenAdmin)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("APROVADA"));
        mockMvc.perform(post("/api/solicitacoes/{id}/recusar", primeiraSolicitacao)
                        .header("Authorization", bearer(tokenAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isConflict());

        MvcResult segundoPedido = mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedido))
                .andExpect(status().isCreated())
                .andReturn();
        long segundaSolicitacao = objectMapper.readTree(
                segundoPedido.getResponse().getContentAsString()
        ).get("id").asLong();
        mockMvc.perform(post("/api/solicitacoes/{id}/recusar", segundaSolicitacao)
                        .header("Authorization", bearer(tokenAdmin))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"motivoRecusa\":\"Item reservado para outra família.\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("RECUSADA"))
                .andExpect(jsonPath("$.motivoRecusa").value("Item reservado para outra família."));
        mockMvc.perform(get("/api/solicitacoes").header("Authorization", bearer(tokenBeneficiario)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].motivoRecusa").value("Item reservado para outra família."));
    }

    @Test
    void doadorVeSomenteSolicitacoesDosPropriosItensEmModoSomenteLeitura() throws Exception {
        UsuarioCadastroDTO cadastroDoador = usuarioDTO(
                "Doador proprietário", "doador.proprietario@test.local", "senha-segura-10"
        );
        usuarioService.cadastrarUsuario(cadastroDoador, PerfilUsuario.DOADOR);
        Doador doador = doadorRepository.findByAtivoTrue().stream()
                .filter(pessoa -> pessoa.getEmail().equals(cadastroDoador.getEmail()))
                .findFirst()
                .orElseThrow();
        Doador outroDoador = doadorRepository.save(
                new Doador("Outro proprietário", null, "outro.proprietario@test.local", null)
        );
        UsuarioCadastroDTO cadastroBeneficiario = usuarioDTO(
                "Beneficiária da solicitação", "beneficiaria.doador@test.local", "senha-segura-11"
        );
        usuarioService.cadastrarUsuario(cadastroBeneficiario);
        String tokenBeneficiario = login(
                cadastroBeneficiario.getEmail(),
                cadastroBeneficiario.getSenha()
        );
        ItemDoacao itemProprio = itemDoacaoRepository.save(new ItemDoacao(
                "Item do doador", CategoriaItem.ALIMENTOS, "", EstadoConservacao.NOVO, 2, doador
        ));
        ItemDoacao itemAlheio = itemDoacaoRepository.save(new ItemDoacao(
                "Item de outro doador", CategoriaItem.ALIMENTOS, "", EstadoConservacao.NOVO, 2, outroDoador
        ));
        String pedidoProprio = """
                {"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Pedido para item próprio."}
                """.formatted(itemProprio.getId());
        String pedidoAlheio = """
                {"itemId":%d,"quantidadeSolicitada":1,"justificativa":"Pedido para item alheio."}
                """.formatted(itemAlheio.getId());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoProprio))
                .andExpect(status().isCreated());
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenBeneficiario))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoAlheio))
                .andExpect(status().isCreated());

        String tokenDoador = login(cadastroDoador.getEmail(), cadastroDoador.getSenha());
        mockMvc.perform(get("/api/solicitacoes")
                        .header("Authorization", bearer(tokenDoador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].itemNome").value("Item do doador"))
                .andExpect(jsonPath("$[0].beneficiarioNome").value("Beneficiária da solicitação"));
        mockMvc.perform(post("/api/solicitacoes")
                        .header("Authorization", bearer(tokenDoador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(pedidoProprio))
                .andExpect(status().isForbidden());
    }

    @Test
    void doadorListaEAlteraSomenteOsPropriosItens() throws Exception {
        UsuarioCadastroDTO cadastro = usuarioDTO(
                "Nina Doadora", "nina.itens@test.local", "senha-segura-9"
        );
        usuarioService.cadastrarUsuario(cadastro, PerfilUsuario.DOADOR);
        Doador outroDoador = doadorRepository.save(
                new Doador("Outro doador", null, "outro.doador@test.local", null)
        );
        ItemDoacao itemAlheio = itemDoacaoRepository.save(new ItemDoacao(
                "Item alheio", CategoriaItem.ALIMENTOS, "", EstadoConservacao.NOVO, 2, outroDoador
        ));
        String tokenDoador = login(cadastro.getEmail(), cadastro.getSenha());

        mockMvc.perform(get("/api/itens-doacao/gerenciamento")
                        .header("Authorization", bearer(tokenDoador)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        String itemProprio = """
                {"nome":"Meu item","categoriaItem":"ALIMENTOS","descricao":"","quantidade":3,"estadoConservacao":"NOVO"}
                """;
        mockMvc.perform(post("/api/itens-doacao")
                        .header("Authorization", bearer(tokenDoador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(itemProprio))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.doadorNome").value("Nina Doadora"));

        String alteracao = """
                {"nome":"Item tomado","categoriaItem":"ALIMENTOS","descricao":"","quantidade":1,"estadoConservacao":"NOVO"}
                """;
        mockMvc.perform(put("/api/itens-doacao/{id}", itemAlheio.getId())
                        .header("Authorization", bearer(tokenDoador))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(alteracao))
                .andExpect(status().isForbidden());
    }

    private ItemDoacao criarItem(String nome, Integer quantidade) {
        Doador doador = doadorRepository.save(
                new Doador("Doador de itens", "11999991111", "itens@test.local", "Rua dos itens")
        );
        return itemDoacaoRepository.save(new ItemDoacao(
                nome,
                CategoriaItem.ALIMENTOS,
                "Item para teste",
                EstadoConservacao.NOVO,
                quantidade,
                doador
        ));
    }

    private UsuarioCadastroDTO usuarioDTO(String nome, String email, String senha) {
        UsuarioCadastroDTO dto = new UsuarioCadastroDTO();
        dto.setNome(nome);
        dto.setEmail(email);
        dto.setSenha(senha);
        return dto;
    }

    private String criarEAutenticarAdmin() throws Exception {
        Usuario admin = new Usuario(
                "Administradora de teste",
                "admin.solicitacoes@test.local",
                passwordEncoder.encode("senha-admin-segura")
        );
        admin.setPerfil(PerfilUsuario.ADMIN);
        usuarioRepository.save(admin);
        return login(admin.getEmail(), "senha-admin-segura");
    }

    private String criarTokenDoador(String nome, String email) throws Exception {
        UsuarioCadastroDTO cadastro = usuarioDTO(nome, email, "senha-segura-doador");
        usuarioService.cadastrarUsuario(cadastro, PerfilUsuario.DOADOR);
        return login(cadastro.getEmail(), cadastro.getSenha());
    }

    private String login(String email, String senha) throws Exception {
        String json = objectMapper.writeValueAsString(java.util.Map.of(
                "email", email,
                "senha", senha
        ));
        MvcResult resultado = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(json))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode resposta = objectMapper.readTree(resultado.getResponse().getContentAsString());
        return resposta.get("accessToken").asText();
    }

    private String bearer(String token) {
        return "Bearer " + token;
    }
}
