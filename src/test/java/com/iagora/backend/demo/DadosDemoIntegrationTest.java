package com.iagora.backend.demo;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import com.iagora.backend.modules.identidade.autenticacao.AuthService;
import com.iagora.backend.modules.identidade.autenticacao.CadastroRequest;
import com.iagora.backend.modules.identidade.autenticacao.LoginRequest;
import com.iagora.backend.modules.identidade.autenticacao.LoginResponse;
import com.jayway.jsonpath.JsonPath;
import java.time.LocalDateTime;
import java.util.UUID;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;

@SpringBootTest(properties = {
    "spring.datasource.url=jdbc:h2:mem:demo;MODE=MySQL;DB_CLOSE_DELAY=-1",
    "spring.datasource.driver-class-name=org.h2.Driver",
    "spring.datasource.username=sa",
    "spring.datasource.password=",
    "spring.jpa.hibernate.ddl-auto=create-drop",
    "jwt.secret=MDEyMzQ1Njc4OTAxMjM0NTY3ODkwMTIzNDU2Nzg5MDE=",
    "iagora.pagamentos.teste=true",
    "iagora.demo.enabled=true"
})
@ActiveProfiles("demo")
@AutoConfigureMockMvc
class DadosDemoIntegrationTest {
    private static final String SENHA = UUID.randomUUID().toString();

    @Autowired private DadosDemo dados;
    @Autowired private AuthService auth;
    @Autowired private com.iagora.backend.modules.identidade.autenticacao.UserRepository usuarios;
    @Autowired private JdbcTemplate jdbc;
    @Autowired private MockMvc mvc;
    @Autowired private com.iagora.backend.modules.marketplace.perfilEmpresa.PerfilEmpresaService empresas;
    @Autowired private com.iagora.backend.modules.marketplace.servico.ServicoService servicos;

    @DynamicPropertySource
    static void configurar(DynamicPropertyRegistry propriedades) {
        for (String tipo : new String[]{"A", "B", "C"}) {
            propriedades.add("IAGORA_DEMO_SENHA_" + tipo, () -> SENHA);
        }
    }

    @Test
    void seedIdempotenteSeparaContasEInicializaSeusFluxos() throws Exception {
        var tabelas = new String[]{"users", "produto", "receitas", "receita_item", "aula", "quiz", "questao",
            "alternativa", "plano_publicacao", "plano_assinatura", "comodo", "gasto_preparacao", "servico"};
        var primeiraExecucao = java.util.Arrays.stream(tabelas).map(this::contagem).toList();
        assertThat(primeiraExecucao).containsExactly(4, 9, 4, 8, 6, 6, 6, 18, 1, 3, 2, 1, 4);
        dados.run(new DefaultApplicationArguments());
        assertThat(java.util.Arrays.stream(tabelas).map(this::contagem).toList()).isEqualTo(primeiraExecucao);

        var a = login(ContasDemo.EMAIL_A);
        var b = login(ContasDemo.EMAIL_B);
        var c = login(ContasDemo.EMAIL_C);
        String casas = mvc.perform(get("/casas/user/{id}", a.id()).header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andReturn().getResponse().getContentAsString();
        int casa = JsonPath.read(casas, "$[0].id");
        mvc.perform(get("/comodos/casa/{id}", casa).header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2));
        mvc.perform(get("/comodos/casa/{id}", casa).header("Authorization", bearer(b)))
            .andExpect(status().isForbidden());
        mvc.perform(get("/meu-dinheiro/gastos").header("Authorization", bearer(b)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").value("Transporte mensal"));
        var nova = auth.cadastrar(new CadastroRequest("novo@iagora.example", SENHA, 1));
        var novaConta = usuarios.findById(nova.id()).orElseThrow();
        novaConta.confirmarEmail();
        usuarios.save(novaConta);
        mvc.perform(get("/meu-dinheiro/gastos").header("Authorization", bearer(login(nova.email()))))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(0));
        mvc.perform(get("/empresas/meus-servicos").header("Authorization", bearer(c)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].statusPublicacao").value("rascunho"));

        mvc.perform(get("/planos-assinatura"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(2))
            .andExpect(jsonPath("$[0].nome").value("Casa em Ordem"))
            .andExpect(jsonPath("$[0].preco").value(32.90))
            .andExpect(jsonPath("$[0].limiteMensalGora").value(150))
            .andExpect(jsonPath("$[1].nome").value("Independência"))
            .andExpect(jsonPath("$[1].preco").value(47.90))
            .andExpect(jsonPath("$[1].limiteMensalGora").value(300));
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.length()").value(3))
            .andExpect(jsonPath("$[0].titulo").value(org.hamcrest.Matchers.startsWith("[Demo] ")));
        String planosEmpresa = mvc.perform(get("/planos-assinatura").param("empresa", "true"))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").value("Holofote"))
            .andExpect(jsonPath("$[0].preco").value(49.90))
            .andReturn().getResponse().getContentAsString();
        int holofote = JsonPath.read(planosEmpresa, "$[0].id");
        String escolha = "{\"planoId\":" + holofote + "}";
        mvc.perform(post("/assinaturas").header("Authorization", bearer(a))
            .contentType("application/json").content(escolha)).andExpect(status().isForbidden());

        empresas.aprovar(empresas.buscarDoUsuario(c.id()).getId());
        int servico = servicos.meusServicos(c.id()).getFirst().id();
        servicos.enviarValidacao(servico, c.id());
        servicos.aprovar(servico);
        String publicacoes = mvc.perform(get("/planos-publicacao").header("Authorization", bearer(c)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].nome").value("Vitrine"))
            .andExpect(jsonPath("$[0].preco").value(0))
            .andReturn().getResponse().getContentAsString();
        int vitrine = JsonPath.read(publicacoes, "$[0].id");
        mvc.perform(post("/servicos/{id}/publicacoes", servico).header("Authorization", bearer(c))
            .contentType("application/json").content("{\"planoId\":" + vitrine + "}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.status").value("ativa"))
            .andExpect(jsonPath("$.fim").isEmpty());
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].holofote").value(false));

        String inscricao = mvc.perform(post("/assinaturas").header("Authorization", bearer(c))
            .contentType("application/json").content(escolha)).andExpect(status().isCreated())
            .andReturn().getResponse().getContentAsString();
        int assinatura = JsonPath.read(inscricao, "$.id");
        String cobranca = mvc.perform(post("/pagamentos").header("Authorization", bearer(c))
            .contentType("application/json").content("{\"assinaturaId\":" + assinatura + "}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.valor").value(49.90))
            .andReturn().getResponse().getContentAsString();
        int pagamento = JsonPath.read(cobranca, "$.id");
        mvc.perform(post("/pagamentos/{id}/confirmar", pagamento).header("Authorization", bearer(c)))
            .andExpect(status().isNoContent());
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].holofote").value(true));
        String pedido = mvc.perform(post("/servicos/{id}/contratar", servico).header("Authorization", bearer(a))
            .contentType("application/json").content("{\"descricao\":\"Compra de teste do Holofote\"}"))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int contratado = JsonPath.read(pedido, "$.id");
        String caminhoProposta = "/contratacoes/" + contratado + "/propostas";
        String proposta = mvc.perform(post(caminhoProposta).header("Authorization", bearer(c))
            .contentType("application/json").content("""
                {"dataAgendamento":"%s","valor":100.00}
                """.formatted(LocalDateTime.now().plusDays(2))))
            .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        int propostaId = JsonPath.read(proposta, "$.id");
        mvc.perform(patch(caminhoProposta + "/" + propostaId + "/confirmar").header("Authorization", bearer(a)))
            .andExpect(status().isNoContent());
        mvc.perform(post("/contratacoes/{id}/compra-teste", contratado).header("Authorization", bearer(a))
            .contentType("application/json").content("{\"valor\":100.00}"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.taxaComissao").value(12))
            .andExpect(jsonPath("$.valorComissao").value(12)).andExpect(jsonPath("$.valorRepasse").value(88));
        jdbc.update("update assinatura set proxima_cobranca = ? where id = ?",
            LocalDateTime.now().minusDays(1), assinatura);
        mvc.perform(get("/assinaturas/minha").header("Authorization", bearer(c)))
            .andExpect(status().isOk()).andExpect(jsonPath("$.status").value("atrasada"));
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].holofote").value(false));
        String renovacao = mvc.perform(post("/pagamentos").header("Authorization", bearer(c))
            .contentType("application/json").content("{\"assinaturaId\":" + assinatura + "}"))
            .andExpect(status().isCreated()).andExpect(jsonPath("$.valor").value(49.90))
            .andReturn().getResponse().getContentAsString();
        int pagamentoRenovacao = JsonPath.read(renovacao, "$.id");
        mvc.perform(post("/pagamentos/{id}/confirmar", pagamentoRenovacao).header("Authorization", bearer(c)))
            .andExpect(status().isNoContent());
        var proximaMensalidade = jdbc.queryForObject(
            "select proxima_cobranca from assinatura where id = ?", LocalDateTime.class, assinatura);
        assertThat(proximaMensalidade.toLocalDate()).isEqualTo(LocalDateTime.now().plusMonths(1).toLocalDate());
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].holofote").value(true));
        mvc.perform(patch("/assinaturas/{id}/cancelar", assinatura).header("Authorization", bearer(c)))
            .andExpect(status().isNoContent());
        mvc.perform(get("/servicos").header("Authorization", bearer(a)))
            .andExpect(status().isOk()).andExpect(jsonPath("$[0].holofote").value(false));
    }

    private int contagem(String tabela) {
        return jdbc.queryForObject("select count(*) from " + tabela, Integer.class);
    }

    private LoginResponse login(String email) {
        return auth.logar(new LoginRequest(email, SENHA));
    }

    private String bearer(LoginResponse login) {
        return "Bearer " + login.token();
    }
}
