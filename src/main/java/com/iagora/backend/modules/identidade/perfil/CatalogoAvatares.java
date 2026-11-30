package com.iagora.backend.modules.identidade.perfil;

import com.iagora.backend.exception.RegraNegocioException;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Objects;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class CatalogoAvatares {
    public static final String PADRAO = "/images/perfil-padrao.svg";
    private final List<Avatar> avatares;

    public CatalogoAvatares() throws IOException {
        var resolver = new PathMatchingResourcePatternResolver();
        var encontrados = Arrays.stream(resolver.getResources("classpath*:static/images/avatares/*"))
            .map(Resource::getFilename)
            .filter(Objects::nonNull)
            .filter(nome -> nome.matches("[a-z0-9]+(?:-[a-z0-9]+)*\\.(?:png|webp|jpg|jpeg)"))
            .distinct()
            .sorted()
            .toList();

        var catalogo = new ArrayList<Avatar>();
        catalogo.add(new Avatar(PADRAO, "Avatar padrão"));
        for (String arquivo : encontrados) {
            String nome = arquivo.substring(0, arquivo.lastIndexOf('.')).replace('-', ' ');
            catalogo.add(new Avatar("/images/avatares/" + arquivo, "Avatar " + nome));
        }
        avatares = List.copyOf(catalogo);
    }

    public record Avatar(String foto, String nome) {}

    public List<Avatar> listar() {
        return avatares;
    }

    String exibir(String foto) {
        return existe(foto) ? foto : PADRAO;
    }

    String paraSalvar(String foto) {
        if (foto.isBlank()) return PADRAO;
        if (!existe(foto)) {
            throw new RegraNegocioException("Escolha um avatar da plataforma.", HttpStatus.BAD_REQUEST);
        }
        return foto;
    }

    private boolean existe(String foto) {
        return avatares.stream().anyMatch(avatar -> avatar.foto().equals(foto));
    }
}
