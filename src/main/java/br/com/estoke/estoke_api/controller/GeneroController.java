package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.entity.Genero;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Arrays;
import java.util.List;

@RestController
@RequestMapping("/generos")
public class GeneroController {

    @GetMapping
    public List<String> listar() {
        return Arrays.stream(Genero.values())
                .map(Genero::getValor)
                .toList();
    }
}
