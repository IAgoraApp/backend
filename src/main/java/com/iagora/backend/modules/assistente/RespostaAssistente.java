package com.iagora.backend.modules.assistente;

import com.iagora.backend.modules.assistente.AssistenteController.Pedido;
import com.iagora.backend.modules.assistente.GeminiService.Link;
import com.iagora.backend.modules.assistente.GeminiService.Resposta;
import java.text.Normalizer;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.ObjectNode;

final class RespostaAssistente {
    static final Map<String, Link> PAGINAS = Map.ofEntries(
        Map.entry("cozinha", new Link("Cozinha", "/cozinha")),
        Map.entry("compras", new Link("Compras", "/cozinha?visao=compras")),
        Map.entry("despensa", new Link("Despensa", "/despensa")),
        Map.entry("rotina", new Link("Rotina", "/rotina")),
        Map.entry("limpeza", new Link("Limpeza", "/limpeza")),
        Map.entry("financas", new Link("Finanças", "/financas")),
        Map.entry("financas-b", new Link("Finanças", "/financas-b")),
        Map.entry("jornada", new Link("Minha jornada", "/minhajornada")),
        Map.entry("aprendendo", new Link("Aprendendo", "/aprendendo")),
        Map.entry("moradia", new Link("Encontrar casa", "/encontrar-casa")),
        Map.entry("servicos", new Link("Empresas e serviços", "/marketplace"))
    );
    private static final Pattern CATEGORIA = Pattern.compile(
        "\\bcategoria\\s*[:=]?\\s*(?:(?:chamada|como|de|da|do)\\s+)?(?:[\"“']([^\"”']+)[\"”']|([^,.!?;\\n]+))",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);
    private static final Pattern COMPLEMENTO = Pattern.compile(
        "\\s+(?=(?:para|com|hoje|amanhã|ontem|às|no dia|no valor|e marque|e salve)\\b)",
        Pattern.CASE_INSENSITIVE | Pattern.UNICODE_CASE);

    private RespostaAssistente() {}

    static Resposta montar(JsonNode saida, JsonNode dados, Pedido pedido) {
        boolean preparacao = Boolean.TRUE.equals(pedido.preparacao());
        String pergunta = pedido.mensagens().getLast().texto();
        String consulta = normalizar(pergunta);
        var links = new LinkedHashMap<String, Link>();
        JsonNode rotina = dados.path("rotina");
        if (consulta.contains("receita") || consulta.contains("cozinha")) incluir(links, "cozinha");
        if (consulta.contains("tarefa") || consulta.contains("rotina")) incluir(links, "rotina");
        if (preparacao && (consulta.contains("checklist") || consulta.contains("mudanca"))
            && !consulta.contains("simula")) incluir(links, "jornada");
        if (consulta.contains("simula") || consulta.contains("financa")
            || consulta.contains("acompanhar") && (consulta.contains("gasto") || consulta.contains("orcamento"))) {
            incluir(links, preparacao ? "financas-b" : "financas");
        }
        if (!rotina.path("temTarefas").asBoolean(false)
            && consulta.matches("quero (?:fazer |organizar |agendar )?(?:uma )?(?:limpeza|faxina)[!. ]*")) {
            incluir(links, "rotina");
            return new Resposta(
                "Você ainda não tem tarefas na Rotina. Cadastre suas atividades lá para eu sugerir horários sem tarefas agendadas.",
                List.copyOf(links.values()), null, null, null);
        }

        String mensagem = saida.path("texto").asText("").strip();
        String acao = saida.path("acao").asText("");
        JsonNode tarefa = acao.equals("tarefa") ? saida.path("tarefa") : null;
        JsonNode lancamento = acao.equals("lancamento") ? saida.path("lancamento") : null;
        JsonNode receita = acao.equals("receita") ? saida.get("receita") : null;
        JsonNode limpeza = acao.equals("limpeza") ? saida.path("limpeza") : null;
        JsonNode compra = acao.equals("compra") ? saida.path("compra") : null;
        if (receita != null && receita.isObject() && !ReceitaOrientacao.pediuSalvar(pedido)) {
            var orientacao = ReceitaOrientacao.montar(receita);
            if (orientacao != null) return orientacao;
            receita = null;
        }
        if (tarefa != null || lancamento != null) {
            boolean financeira = lancamento != null;
            JsonNode candidata = financeira ? lancamento : tarefa;
            var categorias = financeira ? dados.path("financas").path("categorias") : rotina.path("categorias");
            var resultado = resolverCategoria(categorias, candidata, saida, pedido);
            if (resultado.erro() != null) {
                Link link = financeira
                    ? new Link("Categorias em Finanças", (preparacao ? "/financas-b/registros" : "/financas") + "?visao=categorias")
                    : new Link("Categorias em Rotina", "/rotina?visao=categorias");
                links.put(link.rota(), link);
                return new Resposta(resultado.erro(), List.copyOf(links.values()), null, null, null);
            }
            if (candidata instanceof ObjectNode proposta) {
                proposta.put("categoriaId", resultado.categoria().path("id").asInt());
                proposta.put("categoria", resultado.categoria().path("nome").asText());
                if (financeira) {
                    tarefa = null;
                    mensagem = "Revise os dados do lançamento antes de confirmar.";
                } else {
                    lancamento = null;
                    mensagem = "Revise os dados da tarefa antes de confirmar.";
                    for (JsonNode horario : rotina.path("horariosSemTarefaRegistrada")) {
                        if (mesmoHorario(horario.asText(), proposta.path("prazo").asText())) {
                            mensagem = "O horário proposto está sem tarefa registrada na sua Rotina. Confira os dados antes de confirmar.";
                            break;
                        }
                    }
                }
                receita = null;
            }
        } else if (limpeza != null && limpeza.isObject()) {
            var comodo = localizar(dados.path("limpeza").path("comodos"), limpeza.path("comodoId").asInt(0));
            if (comodo == null || !normalizar(comodo.path("nome").asText())
                .equals(normalizar(limpeza.path("comodo").asText()))) {
                limpeza = null;
                mensagem = "Não encontrei esse cômodo na sua conta. Escolha um cômodo cadastrado na área Limpeza.";
            } else {
                mensagem = "Confira o cômodo e a data antes de adicionar a atividade de limpeza.";
                incluir(links, "limpeza");
            }
        } else if (compra != null && compra.isObject()) {
            var lista = localizar(dados.path("compras").path("listas"), compra.path("listaId").asInt(0));
            if (lista == null || !normalizar(lista.path("nome").asText())
                .equals(normalizar(compra.path("lista").asText()))) {
                compra = null;
                mensagem = "Não encontrei essa lista na sua conta. Escolha uma lista cadastrada na Cozinha.";
            } else {
                mensagem = "Confira o item, a quantidade e a lista antes de adicionar.";
                incluir(links, "compras");
            }
        } else if (receita != null && receita.isObject()) {
            mensagem = "Confira a receita antes de salvar como rascunho na Cozinha.";
        }

        for (var pagina : saida.path("paginas")) {
            String chave = pagina.asText("");
            if (chave.equals("financas") || chave.equals("financas-b")) {
                incluir(links, preparacao ? "financas-b" : "financas");
            } else if (preparacao || !List.of("jornada", "aprendendo", "moradia").contains(chave)) {
                incluir(links, chave);
            }
        }
        return new Resposta(mensagem, links.values().stream().limit(4).toList(),
            receita, tarefa != null && tarefa.isObject() ? tarefa : null,
            lancamento != null && lancamento.isObject() ? lancamento : null, null,
            limpeza != null && limpeza.isObject() ? limpeza : null,
            compra != null && compra.isObject() ? compra : null);
    }

    private static JsonNode localizar(JsonNode itens, int id) {
        if (id < 1 || !itens.isArray()) return null;
        for (JsonNode item : itens) if (item.path("id").asInt() == id) return item;
        return null;
    }

    private static boolean mesmoHorario(String horario, String prazo) {
        return !horario.isBlank() && (horario.equals(prazo) || (horario + ":00").equals(prazo));
    }

    private static void incluir(Map<String, Link> links, String chave) {
        Link link = PAGINAS.get(chave);
        if (link != null) links.putIfAbsent(link.rota(), link);
    }

    private record Selecao(JsonNode categoria, String erro) {}

    private static Selecao resolverCategoria(JsonNode categorias, JsonNode proposta, JsonNode saida, Pedido pedido) {
        var candidatas = new ArrayList<JsonNode>();
        categorias.forEach(candidatas::add);
        if (candidatas.isEmpty()) {
            return new Selecao(null, "Cadastre uma categoria na área indicada abaixo para eu preparar o registro.");
        }

        String texto = pedido.mensagens().getLast().texto().strip();
        String solicitada = categoriaExpressa(texto);
        if (solicitada == null) {
            var escolha = candidatas.stream()
                .filter(item -> normalizar(texto).equals(normalizar(item.path("nome").asText())))
                .findFirst();
            if (escolha.isPresent()) return new Selecao(escolha.get(), null);
            String citada = saida.path("categoriaSolicitada").asText("").strip();
            if (!citada.isBlank() && pedido.mensagens().stream().anyMatch(msg ->
                msg.papel().equals("usuario") && normalizar(msg.texto()).contains(normalizar(citada)))) {
                solicitada = citada;
            }
        }

        if (solicitada != null) {
            String nome = normalizar(solicitada);
            var iguais = candidatas.stream()
                .filter(item -> normalizar(item.path("nome").asText()).equals(nome))
                .toList();
            if (iguais.size() == 1) return new Selecao(iguais.getFirst(), null);
            if (iguais.isEmpty()) {
                return alternativas(candidatas, "A categoria “" + solicitada + "” não está cadastrada na sua conta.");
            }
        }

        int id = proposta.path("categoriaId").asInt(0);
        for (JsonNode item : candidatas) {
            if (id == item.path("id").asInt()) return new Selecao(item, null);
        }
        if (!proposta.isObject()) return new Selecao(null, null);
        return alternativas(candidatas, null);
    }

    private static Selecao alternativas(List<JsonNode> categorias, String motivo) {
        List<String> nomes = categorias.stream().map(item -> item.path("nome").asText())
            .distinct().limit(8).toList();
        return new Selecao(null, (motivo == null ? "" : motivo + " ")
            + "Escolha uma categoria disponível: " + String.join(", ", nomes) + ".");
    }

    private static String categoriaExpressa(String texto) {
        var captura = CATEGORIA.matcher(texto);
        if (!captura.find()) return null;
        String nome = captura.group(1) != null
            ? captura.group(1) : COMPLEMENTO.split(captura.group(2).strip(), 2)[0];
        nome = nome.strip();
        return nome.isBlank() || nome.length() > 150 ? null : nome;
    }

    private static String normalizar(String valor) {
        return Normalizer.normalize(valor.strip(), Normalizer.Form.NFD)
            .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
    }
}
