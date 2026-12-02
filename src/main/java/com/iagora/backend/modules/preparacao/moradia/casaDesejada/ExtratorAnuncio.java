package com.iagora.backend.modules.preparacao.moradia.casaDesejada;

import com.iagora.backend.exception.RegraNegocioException;
import java.net.URI;
import java.net.http.*;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.*;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

final class ExtratorAnuncio {
    private static final Set<String> FONTES = Set.of(
        "zapimoveis.com.br", "www.zapimoveis.com.br", "vivareal.com.br", "www.vivareal.com.br",
        "olx.com.br", "www.olx.com.br", "quintoandar.com.br", "www.quintoandar.com.br");
    private static final HttpClient CLIENTE = HttpClient.newBuilder()
        .connectTimeout(Duration.ofSeconds(4)).followRedirects(HttpClient.Redirect.NEVER).build();
    private static final Pattern META = Pattern.compile("<meta\\s+[^>]{1,3000}>", Pattern.CASE_INSENSITIVE);
    private static final Pattern ATRIBUTO = Pattern.compile("([\\w:-]+)\\s*=\\s*(['\"])(.*?)\\2", Pattern.DOTALL);
    private static final Map<String, String> CAMPOS = Map.of(
        "og:title", "titulo", "og:image", "foto", "product:price:amount", "valor",
        "og:locality", "localizacao", "og:region", "regiao");
    private static final Map<String, String> NUMEROS = Map.of(
        "floorSize", "area", "numberOfBedrooms", "quartos",
        "condominiumFee", "condominio", "propertyTax", "iptu", "price", "valor");

    static URI validarUrlOpcional(String valor) {
        if (valor == null || valor.isBlank()) return null;
        try {
            URI uri = URI.create(valor.strip());
            if (valor.length() <= 2048 && "https".equalsIgnoreCase(uri.getScheme())
                    && uri.getHost() != null && uri.getUserInfo() == null
                    && (uri.getPort() == -1 || uri.getPort() == 443)) return uri;
        } catch (IllegalArgumentException ignored) {}
        throw new RegraNegocioException("Informe um link HTTPS válido.", HttpStatus.BAD_REQUEST);
    }

    static Map<String, Object> extrair(String link) {
        URI uri = validarUrlOpcional(link);
        if (uri == null) return Map.of("aviso", "Informe o link do anúncio ou preencha os dados manualmente.");
        if (!FONTES.contains(uri.getHost().toLowerCase(Locale.ROOT))) {
            return Map.of("aviso", "Fonte sem extração automática. Você pode salvar o link e preencher os dados necessários.");
        }
        try {
            var request = HttpRequest.newBuilder(uri).timeout(Duration.ofSeconds(6))
                .header("Accept", "text/html").GET().build();
            var resposta = CLIENTE.send(request, HttpResponse.BodyHandlers.ofInputStream());
            try (var corpo = resposta.body()) {
                if (resposta.statusCode() != 200 || !resposta.headers().firstValue("Content-Type")
                        .orElse("").toLowerCase(Locale.ROOT).contains("text/html")) return indisponivel();
                String html = new String(corpo.readNBytes(524288), StandardCharsets.UTF_8);
                Map<String, Object> resultado = new LinkedHashMap<>();
                var tags = META.matcher(html);
                while (tags.find()) {
                    var attrs = ATRIBUTO.matcher(tags.group());
                    Map<String, String> atributos = new HashMap<>();
                    while (attrs.find()) atributos.put(attrs.group(1).toLowerCase(Locale.ROOT), attrs.group(3));
                    String propriedade = atributos.getOrDefault("property", atributos.getOrDefault("name", ""));
                    String campo = CAMPOS.get(propriedade);
                    String conteudo = atributos.getOrDefault("content", "").strip();
                    if (campo != null && !conteudo.isBlank()) {
                        if ("foto".equals(campo)) {
                            try { validarUrlOpcional(conteudo); } catch (RegraNegocioException invalid) { continue; }
                        }
                        resultado.putIfAbsent(campo, conteudo.replace("&amp;", "&").replace("&quot;", "\""));
                    }
                }
                if (resultado.containsKey("regiao") && resultado.containsKey("localizacao")) {
                    resultado.put("localizacao", resultado.get("localizacao") + ", " + resultado.get("regiao"));
                }
                resultado.remove("regiao");
                NUMEROS.forEach((chave, campo) -> {
                    var valor = Pattern.compile("\"" + chave + "\"\\s*:\\s*(?:\\{[^{}]{0,160}?\"value\"\\s*:\\s*)?\"?([0-9]{1,10}(?:\\.[0-9]{1,2})?)(?![0-9.])").matcher(html);
                    if (valor.find()) resultado.putIfAbsent(campo, valor.group(1));
                });
                if (resultado.isEmpty()) return indisponivel();
                return resultado;
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            return indisponivel();
        } catch (java.io.IOException | IllegalArgumentException ex) {
            return indisponivel();
        }
    }

    private static Map<String, Object> indisponivel() {
        return Map.of("aviso", "O anúncio não liberou dados para leitura. Informe somente o que você puder conferir.");
    }
}
