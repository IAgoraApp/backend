package com.iagora.backend.modules.comercial.planoAssinatura;

import com.iagora.backend.exception.RegraNegocioException;
import jakarta.transaction.Transactional;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

@Service
public class PlanoAssinaturaService {
    private final PlanoAssinaturaRepository repository;

    public PlanoAssinaturaService(PlanoAssinaturaRepository repository) {
        this.repository = repository;
    }

    public PlanoAssinatura buscar(Integer id) {
        if (id == null) {
            throw new RegraNegocioException("Informe o identificador", HttpStatus.BAD_REQUEST);
        }
        return repository.findById(id)
            .orElseThrow(() -> new RegraNegocioException("Registro não encontrado", HttpStatus.NOT_FOUND));
    }

    public List<PlanoAssinaturaResponse> listar() {
        return repository.findByAtivoTrueOrderByIdAsc().stream().map(this::resposta).toList();
    }

    public List<PlanoAssinaturaResponse> listar(int tipoConta) {
        return listar().stream()
            .filter(plano -> PlanoComercial.tipoConta(plano.codigoComercial()) == tipoConta)
            .toList();
    }

    @Transactional
    public void disponibilizar(PlanoComercial codigo, PlanoAssinaturaRequest request) {
        if (repository.findByCodigoComercial(codigo.name()).isPresent()) return;
        var item = new PlanoAssinatura();
        item.setCodigoComercial(codigo.name());
        aplicar(item, request);
        repository.save(item);
    }

    public PlanoAssinaturaResponse detalhar(Integer id) {
        return resposta(buscar(id));
    }

    @Transactional
    public PlanoAssinaturaResponse cadastrar(PlanoAssinaturaRequest request) {
        var item = new PlanoAssinatura();
        aplicar(item, request);
        return resposta(repository.save(item));
    }

    @Transactional
    public void atualizar(Integer id, PlanoAssinaturaRequest request) {
        aplicar(buscar(id), request);
    }

    @Transactional
    public void ativar(Integer id) {
        buscar(id).setAtivo(true);
    }

    @Transactional
    public void desativar(Integer id) {
        buscar(id).setAtivo(false);
    }

    private void aplicar(PlanoAssinatura item, PlanoAssinaturaRequest request) {
        if (request.nome() != null) {
            if (request.nome().isBlank() || request.nome().strip().length() > 100) {
                throw new RegraNegocioException("Campo nome inválido", HttpStatus.BAD_REQUEST);
            }
            item.setNome(request.nome().strip());
        }
        if (item.getNome() == null) {
            throw new RegraNegocioException("Campo nome obrigatório", HttpStatus.BAD_REQUEST);
        }
        if (request.descricao() != null) {
            item.setDescricao(request.descricao().strip());
        }
        if (request.preco() != null) {
            if (request.preco().signum() < 0 || request.preco().scale() > 2 || request.preco().precision() - request.preco().scale() > 8) {
                throw new RegraNegocioException("Campo preco inválido", HttpStatus.BAD_REQUEST);
            }
            item.setPreco(request.preco());
        }
        if (item.getPreco() == null) {
            throw new RegraNegocioException("Campo preco obrigatório", HttpStatus.BAD_REQUEST);
        }
        if (request.beneficios() != null) {
            item.setBeneficios(request.beneficios());
        }
        if (request.periodicidade() != null) {
            String periodicidade = request.periodicidade().strip();
            if (periodicidade.length() > 40) {
                throw new RegraNegocioException("Periodicidade inválida", HttpStatus.BAD_REQUEST);
            }
            item.setPeriodicidade(periodicidade.isEmpty() ? null : periodicidade);
        }
        if (request.funcionalidades() != null) {
            var funcionalidades = request.funcionalidades();
            if (!funcionalidades.isArray()) {
                throw new RegraNegocioException("Informe uma lista de funcionalidades", HttpStatus.BAD_REQUEST);
            }
            for (var descricao : funcionalidades) {
                if (!descricao.isString() || descricao.asText().isBlank() || descricao.asText().length() > 150) {
                    throw new RegraNegocioException("Funcionalidade inválida", HttpStatus.BAD_REQUEST);
                }
            }
            item.setFuncionalidades(funcionalidades);
        }
    }

    public PlanoAssinaturaResponse resposta(PlanoAssinatura item) {
        return new PlanoAssinaturaResponse(
            item.getId(),
            item.getNome(),
            item.getDescricao(),
            item.getPreco(),
            item.getBeneficios(),
            item.getPeriodicidade(),
            item.getFuncionalidades(),
            item.getAtivo(),
            item.getCodigoComercial(),
            item.getPreco().signum() > 0 && PlanoComercial.tipoConta(item.getCodigoComercial()) == 1
                ? PlanoComercial.limiteGora(item.getCodigoComercial()) : null
        );
    }
}

