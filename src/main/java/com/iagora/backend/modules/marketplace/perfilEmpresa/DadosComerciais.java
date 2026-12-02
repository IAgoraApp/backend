package com.iagora.backend.modules.marketplace.perfilEmpresa;

import com.iagora.backend.exception.RegraNegocioException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

final class DadosComerciais {
    private static final Pattern TELEFONE = Pattern.compile(
        "(1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])([2-5][0-9]{7}|9[0-9]{8})"
    );

    private DadosComerciais() {}

    static String cnpjOpcional(String entrada) {
        if (entrada == null || entrada.isBlank()) return null;
        String valor = entrada.strip().toUpperCase(Locale.ROOT).replaceAll("[./-]", "");
        if (valor.length() > 18) {
            throw new RegraNegocioException("CNPJ excede o tamanho permitido.", HttpStatus.BAD_REQUEST);
        }
        return valor.isBlank() ? null : valor;
    }

    static String telefone(String entrada) {
        String valor = entrada.strip();
        if (!valor.matches("(?:\\+55\\s*)?(?:\\([0-9]{2}\\)|[0-9]{2})\\s*[0-9]{4,5}[- ]?[0-9]{4}")) {
            throw telefoneInvalido();
        }
        String numero = valor.replaceAll("[^0-9]", "");
        if (valor.startsWith("+55")) numero = numero.substring(2);
        var partes = TELEFONE.matcher(numero);
        if (!partes.matches() || partes.group(2).matches("([0-9])\\1+")) {
            throw telefoneInvalido();
        }
        return numero;
    }

    private static RegraNegocioException telefoneInvalido() {
        return new RegraNegocioException("Informe um telefone comercial válido com DDD.", HttpStatus.BAD_REQUEST);
    }
}
