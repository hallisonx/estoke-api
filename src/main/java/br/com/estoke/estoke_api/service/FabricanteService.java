package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.entity.FabricanteEntity;
import br.com.estoke.estoke_api.repository.FabricanteRepository;
import org.springframework.stereotype.Service;

import java.util.List;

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
        if (fabricante.getNome() == null || fabricante.getNome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }

        fabricante.setNome(fabricante.getNome().trim());
        if (fabricanteRepository.existsByNomeIgnoreCase(fabricante.getNome())) {
            throw new IllegalArgumentException("Já existe um fabricante cadastrado com este nome.");
        }

        fabricante.setId(null);
        return fabricanteRepository.save(fabricante);
    }
}
