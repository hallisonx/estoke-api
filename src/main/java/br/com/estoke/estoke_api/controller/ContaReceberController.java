package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.ContaReceberResponse;
import br.com.estoke.estoke_api.service.ContaReceberService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/contas-a-receber")
public class ContaReceberController {

    private final ContaReceberService service;

    public ContaReceberController(ContaReceberService service) {
        this.service = service;
    }

    @GetMapping
    public List<ContaReceberResponse> listar() {
        return service.listar();
    }
}
