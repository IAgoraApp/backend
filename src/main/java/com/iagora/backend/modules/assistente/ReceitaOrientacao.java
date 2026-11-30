package com.iagora.backend.modules.assistente;

import com.iagora.backend.modules.assistente.AssistenteController.Pedido;
import com.iagora.backend.modules.assistente.GeminiService.Resposta;
import java.text.Normalizer;
import java.math.BigDecimal;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;
import tools.jackson.databind.JsonNode;
import tools.jackson.databind.node.JsonNodeFactory;

final class ReceitaOrientacao {
  private static final Pattern PEDIDO_RECEITA = Pattern.compile("\\breceita\\s+(?:de|do|da)\\b");
  private static final Pattern PREPARO = Pattern.compile(
    "\\b(?:fazer|preparar|cozinhar|assar|ingredientes?|modo de preparo|como faz|o que (?:preciso|vou precisar)|oq (?:preciso|vou precisar))\\b");
  private static final Pattern CULINARIA = Pattern.compile(
    "\\b(?:receita|bolo|biscoito|torta|pao|brigadeiro|sobremesa|panqueca|sopa|salada|arroz|feijao|frango|peixe|macarrao|lasanha|pizza|omelete|carne|ingredientes?)\\b");
  private static final Pattern REGISTRO = Pattern.compile(
    "\\b(?:salv[aeor]|guarde|guardar|registr[aeor]|cadastr[aeor]|adicion[aeor]|anot[aeor]|rascunho|favorit[aeor]|publique|agend[aeor]|lancamento|despesa|gastei|recebi|comprei|financas|faturamento|quanto custa|quanto gastei)\\b|r\\$");
  private static final Pattern SALVAR = Pattern.compile(
    "\\b(?:salv[aeor]|guarde|guardar|registr[aeor]|cadastr[aeor]|adicion[aeor]|anot[aeor]|rascunho|favorit[aeor]|publique)\\b");
  private static final Pattern CONTINUACAO = Pattern.compile(
    "(?:nao(?: tenho| quero| ha)?|nenhum(?:a)?|sem restricoes?|qualquer receita|pode ser|pode fazer|sim|so me (?:ensine|diga))[.! ]*");
  private static final Pattern UNIDADE = Pattern.compile("(.+?)\\s*\\(([^()]+)\\)$");
  private static final Pattern COLHER = Pattern.compile("^colher(?:es)?(\\s+de\\s+.+)$");

  private ReceitaOrientacao() {}

  static int inicio(Pedido pedido) {
    var mensagens = pedido.mensagens();
    int ultimo = mensagens.size() - 1;
    if (pedidoDireto(mensagens.get(ultimo).texto())) return ultimo;
    if (!CONTINUACAO.matcher(normalizar(mensagens.get(ultimo).texto())).matches()) return -1;
    for (int i = ultimo - 1; i >= 0; i--) {
      var mensagem = mensagens.get(i);
      if (!mensagem.papel().equals("usuario")) continue;
      if (pedidoDireto(mensagem.texto())) return i;
      if (!CONTINUACAO.matcher(normalizar(mensagem.texto())).matches()) return -1;
    }
    return -1;
  }

  private static boolean pedidoDireto(String texto) {
    String pergunta = normalizar(texto);
    return !REGISTRO.matcher(pergunta).find() && (
      PEDIDO_RECEITA.matcher(pergunta).find()
      || PREPARO.matcher(pergunta).find() && CULINARIA.matcher(pergunta).find());
  }

  static boolean pediuSalvar(Pedido pedido) {
    var mensagens = pedido.mensagens();
    for (int i = mensagens.size() - 1; i >= 0; i--) {
      var mensagem = mensagens.get(i);
      if (!mensagem.papel().equals("usuario")) continue;
      String texto = normalizar(mensagem.texto());
      if (SALVAR.matcher(texto).find()) return true;
      if (pedidoDireto(texto)) return false;
    }
    return false;
  }

  static Resposta montar(JsonNode receita) {
    String nome = receita.path("nome").asText("").strip();
    String preparo = formatarPreparo(receita);
    var ingredientes = receita.path("ingredientes");
    if (nome.isBlank() || preparo.isBlank() || !ingredientes.isArray() || ingredientes.isEmpty()
        || ingredientes.size() > 30) return null;

    var texto = new StringBuilder(nome).append("\n\nIngredientes\n");
    for (var ingrediente : ingredientes) {
      String item = ingrediente.path("nomeItem").asText("").strip();
      var quantidade = ingrediente.path("quantidade");
      if (item.isBlank() || !quantidade.isNumber() || quantidade.decimalValue().signum() <= 0) return null;
      var valor = quantidade.decimalValue();
      texto.append("• ").append(valor.stripTrailingZeros().toPlainString().replace('.', ',')).append(' ');
      var unidade = UNIDADE.matcher(item);
      texto.append(unidade.matches() ? medida(unidade.group(2), valor) + " de " + unidade.group(1) : item).append('\n');
    }
    texto.append("\nModo de preparo\n").append(preparo);
    var rascunho = JsonNodeFactory.instance.objectNode();
    rascunho.put("nome", nome);
    rascunho.put("preparo", preparo);
    rascunho.set("ingredientes", ingredientes);
    return new Resposta(texto.toString(), List.of(), null, null, null, rascunho);
  }

  private static String formatarPreparo(JsonNode receita) {
    var passos = receita.path("passos");
    if (!passos.isArray()) return receita.path("preparo").asText("").strip();
    var texto = new StringBuilder();
    int numero = 0;
    for (var passo : passos) {
      String instrucao = passo.asText("").strip();
      if (instrucao.isEmpty()) continue;
      if (numero > 0) texto.append('\n');
      texto.append(++numero).append(". ").append(instrucao);
    }
    return texto.toString();
  }

  private static String medida(String unidade, BigDecimal quantidade) {
    boolean plural = quantidade.compareTo(BigDecimal.ONE) > 0;
    var colher = COLHER.matcher(unidade);
    if (colher.matches()) return (plural ? "colheres" : "colher") + colher.group(1);
    if (unidade.equals("xícara") || unidade.equals("xícaras")) return plural ? "xícaras" : "xícara";
    if (unidade.equals("unidade") || unidade.equals("unidades")) return plural ? "unidades" : "unidade";
    return unidade;
  }

  private static String normalizar(String texto) {
    return Normalizer.normalize(texto.strip(), Normalizer.Form.NFD)
      .replaceAll("\\p{M}", "").toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
  }
}
