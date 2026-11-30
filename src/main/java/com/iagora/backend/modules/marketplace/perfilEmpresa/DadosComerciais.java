package com.iagora.backend.modules.marketplace.perfilEmpresa;

import com.iagora.backend.exception.RegraNegocioException;
import java.util.Locale;
import java.util.regex.Pattern;
import org.springframework.http.HttpStatus;

final class DadosComerciais {
    private static final Pattern CNPJ = Pattern.compile(
        "(?:[0-9A-Z]{12}[0-9]{2}|[0-9A-Z]{2}\\.[0-9A-Z]{3}\\.[0-9A-Z]{3}/[0-9A-Z]{4}-[0-9]{2})"
    );
    private static final Pattern TELEFONE = Pattern.compile(
        "(1[1-9]|2[12478]|3[1-578]|4[1-9]|5[1345]|6[1-9]|7[134579]|8[1-9]|9[1-9])([2-5][0-9]{7}|9[0-9]{8})"
    );

    private DadosComerciais() {}

    static String cnpj(String entrada) {
        String valor = entrada.strip().toUpperCase(Locale.ROOT);
        if (CNPJ.matcher(valor).matches()) {
            String semMascara = valor.replaceAll("[./-]", "");
            if (!semMascara.matches("([0-9])\\1{13}")
                && digito(semMascara.substring(0, 12)) == semMascara.charAt(12) - '0'
                && digito(semMascara.substring(0, 13)) == semMascara.charAt(13) - '0') {
                return semMascara;
            }
        }
        throw new RegraNegocioException("Informe um CNPJ válido.", HttpStatus.BAD_REQUEST);
    }

    private static int digito(String base) {
        int soma = 0;
        for (int i = 0; i < base.length(); i++) {
            soma += (base.charAt(i) - '0') * (2 + (base.length() - 1 - i) % 8);
        }
        int resto = soma % 11;
        return resto < 2 ? 0 : 11 - resto;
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
