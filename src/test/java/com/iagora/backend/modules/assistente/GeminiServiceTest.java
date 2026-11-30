package com.iagora.backend.modules.assistente;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.iagora.backend.exception.RegraNegocioException;
import com.iagora.backend.modules.assistente.AssistenteController.Mensagem;
import com.iagora.backend.modules.assistente.AssistenteController.Pedido;
import java.net.http.HttpClient;
import java.net.http.HttpHeaders;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.springframework.http.HttpStatus;
import tools.jackson.databind.ObjectMapper;

class GeminiServiceTest {
    private final ObjectMapper json = new ObjectMapper();
    private final HttpClient http = mock(HttpClient.class);
    private final GeminiService gemini = new GeminiService(json, "chave-de-teste", "gemini-flash-teste", http);
    private final Map<String, Object> dados = Map.of(
        "financas", Map.of("categorias", List.of(Map.of("id", 1, "nome", "Outros"), Map.of("id", 2, "nome", "Alimentação"))),
        "rotina", Map.of("temTarefas", true, "horariosSemTarefaRegistrada", List.of("2026-12-05T15:00"),
            "categorias", List.of(Map.of("id", 7, "nome", "Casa")))
    );

    @Test
    void recupera503ComTimeoutEUsaCategoriaExplicitamentePedida() throws Exception {
        responderCom(resposta(503, null), resposta(200, """
            {"texto":"Proposta","acao":"lancamento","lancamento":{
              "nome":"Compra no mercado","tipo":"despesa","valor":80,"data":"2026-11-29","pago":true,"categoriaId":1}}
            """));
        var resultado = gemini.responder(pedido("Acabei de gastar R$ 80 no mercado na categoria Alimentação.", false), dados);
        assertThat(resultado.lancamento().path("categoriaId").asInt()).isEqualTo(2);
        assertThat(resultado.lancamento().path("categoria").asText()).isEqualTo("Alimentação");
        assertThat(resultado.lancamento().path("tipo").asText()).isEqualTo("despesa");
        var requisicoes = ArgumentCaptor.forClass(HttpRequest.class);
        verify(http, times(2)).send(requisicoes.capture(), any());
        assertThat(requisicoes.getAllValues()).allMatch(pedido -> pedido.timeout().orElseThrow().equals(Duration.ofSeconds(7)));
    }

    @Test
    void informaCategoriaInexistenteEOfereceAlternativasSemProposta() throws Exception {
        responderCom(resposta(200, """
            {"texto":"Proposta","acao":"lancamento","lancamento":{
              "nome":"Trabalho","tipo":"receita","valor":500,"data":"2026-11-29","pago":true,"categoriaId":1}}
            """));
        var resultado = gemini.responder(pedido("Hoje recebi R$ 500 de um trabalho na categoria Freelance.", true), dados);
        assertThat(resultado.lancamento()).isNull();
        assertThat(resultado.texto()).contains("Freelance", "Alimentação", "Outros");
        assertThat(resultado.links()).anyMatch(link -> link.rota().equals("/financas-b/registros?visao=categorias"));
    }

    @Test
    void incluiRotasReaisDaJornadaFinancasRotinaECozinha() throws Exception {
        var resposta = resposta(200, """
            {"texto":"Consulte a área do aplicativo.","acao":"orientacao","paginas":["destino-inexistente"]}
            """);
        responderCom(resposta, resposta, resposta, resposta);
        assertThat(gemini.responder(pedido("Onde acompanho o checklist de mudança?", true), dados).links())
            .extracting(GeminiService.Link::rota).containsExactly("/minhajornada");
        assertThat(gemini.responder(pedido("Como simular os gastos da mudança?", true), dados).links())
            .extracting(GeminiService.Link::rota).containsExactly("/financas-b");
        assertThat(gemini.responder(pedido("Onde vejo minhas tarefas e receitas?", false), dados).links())
            .extracting(GeminiService.Link::rota).containsExactlyInAnyOrder("/rotina", "/cozinha");
        assertThat(gemini.responder(pedido("Quero fazer uma limpeza!", false), Map.of()).links())
            .extracting(GeminiService.Link::rota).containsExactly("/rotina");
    }

    @Test
    void ensinaReceitaNaPrimeiraRespostaENaoMisturaFinancasNaContinuacao() throws Exception {
        var resposta = resposta(200, """
            {"receita":{"nome":"Bolo de chocolate","passos":["Misture.","Asse a 180 °C."],
              "ingredientes":[{"nomeItem":"farinha (xícaras)","quantidade":2},
              {"nomeItem":"óleo (xícaras)","quantidade":0.5}]},
              "acao":"lancamento","paginas":["financas-b"]}
            """);
        responderCom(resposta, resposta);
        String pergunta = "Quero ajuda para fazer um bolo de chocolate, não sei como fazer e oq eu preciso ter.";
        var primeiro = gemini.responder(pedido(pergunta, true), Map.of());
        var continuacao = gemini.responder(new Pedido(List.of(new Mensagem("usuario", pergunta),
            new Mensagem("assistente", "Você tem alguma restrição alimentar?"),
            new Mensagem("usuario", "Não tenho")), true), Map.of());
        for (var resultado : List.of(primeiro, continuacao)) {
            assertThat(resultado.texto()).contains("Ingredientes", "2 xícaras de farinha",
                "0,5 xícara de óleo", "Modo de preparo\n1. Misture.\n2. Asse a 180 °C.");
            assertThat(resultado.links()).isEmpty();
            assertThat(resultado.receita()).isNull();
            assertThat(resultado.lancamento()).isNull();
        }
    }

    @Test
    void ofereceRascunhoQuandoOPedidoEDeSalvarUmaReceita() throws Exception {
        responderCom(resposta(200, """
            {"texto":"Preparei a receita.","acao":"receita",
              "receita":{"nome":"Bolo de chocolate","preparo":"Misture e asse.",
                "ingredientes":[{"nomeItem":"farinha (xícaras)","quantidade":2}]}}
            """));
        var resultado = gemini.responder(pedido("Salve uma receita de bolo de chocolate na Cozinha.", false), dados);
        assertThat(resultado.receita().path("nome").asText()).isEqualTo("Bolo de chocolate");
        assertThat(resultado.texto()).contains("rascunho");
    }

    @Test
    void encerraQuandoEsgotaAsTentativas() throws Exception {
        var falha = resposta(503, null);
        responderCom(falha, falha, falha);
        assertThatThrownBy(() -> gemini.responder(pedido("Preciso de ajuda", false), dados))
            .isInstanceOfSatisfying(RegraNegocioException.class,
                erro -> assertThat(erro.getStatus()).isEqualTo(HttpStatus.SERVICE_UNAVAILABLE));
        verify(http, times(3)).send(any(), any());
    }

    @Test
    void naoRepeteAoAtingirLimiteDeCota() throws Exception {
        responderCom(resposta(429, null));
        assertThatThrownBy(() -> gemini.responder(pedido("Preciso de ajuda", false), dados))
            .isInstanceOfSatisfying(RegraNegocioException.class,
                erro -> assertThat(erro.getStatus()).isEqualTo(HttpStatus.TOO_MANY_REQUESTS));
        verify(http).send(any(), any());
    }

    private Pedido pedido(String texto, boolean preparacao) {
        return new Pedido(List.of(new Mensagem("usuario", texto)), preparacao);
    }

    @SafeVarargs
    private void responderCom(HttpResponse<String> primeira, HttpResponse<String>... respostas) throws Exception {
        when(http.send(any(), ArgumentMatchers.<HttpResponse.BodyHandler<String>>any())).thenReturn(primeira, respostas);
    }

    @SuppressWarnings("unchecked")
    private HttpResponse<String> resposta(int status, String resposta) {
        HttpResponse<String> http = mock(HttpResponse.class);
        when(http.statusCode()).thenReturn(status);
        when(http.headers()).thenReturn(HttpHeaders.of(Map.of(), (nome, valor) -> true));
        if (resposta != null) {
            when(http.body()).thenReturn(json.writeValueAsString(Map.of("candidates", List.of(
                Map.of("content", Map.of("parts", List.of(Map.of("text", resposta))))
            ))));
        }
        return http;
    }
}
