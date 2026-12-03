package br.com.estoke.estoke_api.service;

import br.com.estoke.estoke_api.dto.ClienteRequest;
import br.com.estoke.estoke_api.entity.ClienteEntity;
import br.com.estoke.estoke_api.repository.ClienteRepository;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.NoSuchElementException;

@Service
public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService(ClienteRepository clienteRepository) {
        this.clienteRepository = clienteRepository;
    }

    public ClienteEntity criar(ClienteRequest request) {
        validar(request);
        if (clienteRepository.existsByCpf(request.cpf())) {
            throw new IllegalArgumentException("Já existe um cliente cadastrado com este CPF.");
        }

        ClienteEntity cliente = new ClienteEntity();
        atualizarDados(cliente, request);
        return clienteRepository.save(cliente);
    }

    public List<ClienteEntity> listar() {
        return clienteRepository.findAll();
    }

    public ClienteEntity buscarPorId(Long id) {
        return clienteRepository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Cliente não encontrado."));
    }

    public ClienteEntity atualizar(Long id, ClienteRequest request) {
        validar(request);
        ClienteEntity cliente = buscarPorId(id);
        if (clienteRepository.existsByCpfAndIdNot(request.cpf(), id)) {
            throw new IllegalArgumentException("Já existe um cliente cadastrado com este CPF.");
        }

        atualizarDados(cliente, request);
        return clienteRepository.save(cliente);
    }

    public void excluirLogicamente(Long id) {
        ClienteEntity cliente = buscarPorId(id);
        cliente.setAtivo(false);
        clienteRepository.save(cliente);
    }

    private void atualizarDados(ClienteEntity cliente, ClienteRequest request) {
        cliente.setNome(request.nome().trim());
        cliente.setCpf(request.cpf());
        cliente.setDataNascimento(request.dataNascimento());
        cliente.setEnderecoResidencial(request.enderecoResidencial());
        cliente.setEnderecoTrabalho(request.enderecoTrabalho());
        cliente.setTelefone(request.telefone());
        cliente.setEmail(request.email() == null || request.email().isBlank() ? null : request.email().trim());
    }

    private void validar(ClienteRequest request) {
        if (request.nome() == null || request.nome().isBlank()) {
            throw new IllegalArgumentException("Nome é obrigatório.");
        }
        if (request.cpf() == null || !request.cpf().matches("\\d{11}")) {
            throw new IllegalArgumentException("CPF deve conter exatamente 11 dígitos numéricos.");
        }
        if (request.email() != null && !request.email().isBlank()) {
            String email = request.email().trim();
            if (email.length() > 254 || !email.matches("[^\\s@]+@[^\\s@]+")) {
                throw new IllegalArgumentException("Informe um e-mail válido.");
            }
        }
    }
}
