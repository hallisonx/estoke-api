package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.repository.FabricanteRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class FabricanteService {

    private final FabricanteRepository fabricanteRepository;

    public FabricanteService(FabricanteRepository fabricanteRepository) {
        this.fabricanteRepository = fabricanteRepository;
    }

    public List<FabricanteEntity> listar() {
        return fabricanteRepository.findAll();
    }

    public FabricanteEntity cadastrar(FabricanteEntity fabricante) {
        validarNome(fabricante);
        if (fabricanteRepository.existsByNomeIgnoreCase(fabricante.getNome())) {
            throw new IllegalArgumentException("Já existe um fabricante cadastrado com este nome.");
        }

        fabricante.setId(null);
        fabricante.setAtivo(true);
        return fabricanteRepository.save(fabricante);
    }

    public FabricanteEntity atualizar(Long id, FabricanteEntity dados) {
        validarNome(dados);
        FabricanteEntity fabricante = fabricanteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Fabricante não encontrado."));
        if (fabricanteRepository.existsByNomeIgnoreCaseAndIdNot(dados.getNome(), id)) {
            throw new IllegalArgumentException("Já existe um fabricante cadastrado com este nome.");
        }

        fabricante.setNome(dados.getNome());
        fabricante.setCnpj(dados.getCnpj());
        fabricante.setEstado(dados.getEstado());
        fabricante.setCidade(dados.getCidade());
        fabricante.setTelefone(dados.getTelefone());
        fabricante.setAtivo(dados.isAtivo());
        return fabricanteRepository.save(fabricante);
    }

    public void inativar(Long id) {
        FabricanteEntity fabricante = fabricanteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Fabricante não encontrado."));
        fabricante.setAtivo(false);
        fabricanteRepository.save(fabricante);
    }

    private void validarNome(FabricanteEntity fabricante) {
        if (fabricante.getNome() == null || fabricante.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        fabricante.setNome(fabricante.getNome().trim());
    }
}
