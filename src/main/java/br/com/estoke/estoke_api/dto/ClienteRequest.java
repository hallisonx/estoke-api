package br.com.estoke.estoke_api.dto;

import java.time.LocalDate;

public record ClienteRequest(
        String nome,
        String cpf,
        LocalDate dataNascimento,
        String enderecoResidencial,
        String enderecoTrabalho,
        String telefone,
        String email) {
}
