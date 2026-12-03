package br.com.estoke.estoke_api.dto;

import java.time.LocalDate;
import java.time.LocalDateTime;

public record ClienteResponse(
        Long id,
        String nome,
        String cpf,
        LocalDate dataNascimento,
        String enderecoResidencial,
        String enderecoTrabalho,
        String telefone,
        String email,
        boolean ativo,
        LocalDateTime dataCadastro) {
}
