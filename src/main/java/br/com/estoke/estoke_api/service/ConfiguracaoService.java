package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.ConfiguracaoRequest;
import br.com.estoke.estoke_api.entity.ConfiguracaoEntity;
import br.com.estoke.estoke_api.repository.ConfiguracaoRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ConfiguracaoService {

    private final ConfiguracaoRepository configuracaoRepository;

    public ConfiguracaoService(ConfiguracaoRepository configuracaoRepository) {
        this.configuracaoRepository = configuracaoRepository;
    }

    public ConfiguracaoEntity criar(ConfiguracaoRequest request) {
        validar(request);
        String chave = request.chave().trim();
        if (configuracaoRepository.existsByChave(chave)) {
            throw new IllegalArgumentException("Já existe uma configuração cadastrada com esta chave.");
        }
        ConfiguracaoEntity configuracao = new ConfiguracaoEntity();
        atualizarDados(configuracao, request, chave);
        return configuracaoRepository.save(configuracao);
    }

    public List<ConfiguracaoEntity> listar() {
        return configuracaoRepository.findAll();
    }

    public ConfiguracaoEntity buscarPorId(Long id) {
        return configuracaoRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Configuração não encontrada."));
    }

    public ConfiguracaoEntity atualizar(Long id, ConfiguracaoRequest request) {
        validar(request);
        ConfiguracaoEntity configuracao = buscarPorId(id);
        String chave = request.chave().trim();
        if (configuracaoRepository.existsByChaveAndIdNot(chave, id)) {
            throw new IllegalArgumentException("Já existe uma configuração cadastrada com esta chave.");
        }
        atualizarDados(configuracao, request, chave);
        return configuracaoRepository.save(configuracao);
    }

    public void excluirLogicamente(Long id) {
        ConfiguracaoEntity configuracao = buscarPorId(id);
        configuracao.setAtivo(false);
        configuracaoRepository.save(configuracao);
    }

    private void atualizarDados(ConfiguracaoEntity configuracao, ConfiguracaoRequest request, String chave) {
        configuracao.setChave(chave);
        configuracao.setValor(request.valor());
        configuracao.setDescricao(request.descricao());
        if (request.ativo() != null) {
            configuracao.setAtivo(request.ativo());
        }
    }

    private void validar(ConfiguracaoRequest request) {
        if (request.chave() == null || request.chave().isBlank()) {
            throw new IllegalArgumentException("Chave é obrigatória.");
        }
        if (request.chave().trim().length() > 255) {
            throw new IllegalArgumentException("Chave deve ter no máximo 255 caracteres.");
        }
        if (request.valor() == null) {
            throw new IllegalArgumentException("Valor é obrigatório.");
        }
    }
}
