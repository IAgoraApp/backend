package com.iagora.backend.modules.identidade.perfil;

import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
public class AvatarController {
    private final CatalogoAvatares catalogo;

    public AvatarController(CatalogoAvatares catalogo) {
        this.catalogo = catalogo;
    }

    @GetMapping("/avatares")
    public List<CatalogoAvatares.Avatar> listar() {
        return catalogo.listar();
    }
}
