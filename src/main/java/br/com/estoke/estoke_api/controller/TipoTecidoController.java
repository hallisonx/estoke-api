package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.entity.TipoTecido;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/tipos-tecido")
public class TipoTecidoController {

    @GetMapping
    public List<String> listar() {
        return Arrays.stream(TipoTecido.values())
                .map(TipoTecido::getValor)
                .toList();
    }
}
