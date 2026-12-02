package br.com.estoke.estoke_api.controller;

import br.com.estoke.estoke_api.dto.VendaRequest;
import br.com.estoke.estoke_api.dto.VendaResponse;
import br.com.estoke.estoke_api.dto.PaginaVendasResponse;
import br.com.estoke.estoke_api.entity.StatusVenda;
import br.com.estoke.estoke_api.service.VendaService;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.time.LocalDate;
import java.util.Map;
import java.util.NoSuchElementException;

@RestController
@RequestMapping("/vendas")
public class VendaController {
    private final VendaService service;

    public VendaController(VendaService service) {
        this.service = service;
    }

    @GetMapping
    public PaginaVendasResponse listar(@RequestParam(required = false) Long numero,
                                      @RequestParam(required = false) String cliente,
                                      @RequestParam(required = false) LocalDate inicio,
                                      @RequestParam(required = false) LocalDate fim,
                                      @RequestParam(required = false) StatusVenda status,
                                      @RequestParam(defaultValue = "0") int pagina,
                                      @RequestParam(defaultValue = "10") int tamanho) {
        Page<VendaResponse> resultado = service.listar(numero, cliente, inicio, fim, status, pagina, tamanho);
        return new PaginaVendasResponse(resultado.getContent(), resultado.getNumber(),
                resultado.getTotalPages(), resultado.getTotalElements());
    }

    @GetMapping("/{id}")
    public VendaResponse buscar(@PathVariable Long id) {
        return service.buscar(id);
    }

    @PostMapping
    public ResponseEntity<VendaResponse> criar(@RequestBody VendaRequest request) {
        VendaResponse venda = service.criar(request);
        return ResponseEntity.created(URI.create("/vendas/" + venda.id())).body(venda);
    }

    @PutMapping("/{id}")
    public VendaResponse atualizar(@PathVariable Long id, @RequestBody VendaRequest request) {
        return service.atualizar(id, request);
    }

    @PatchMapping("/{id}/finalizar")
    public VendaResponse finalizar(@PathVariable Long id) {
        return service.finalizar(id);
    }

    @PatchMapping("/{id}/cancelar")
    public VendaResponse cancelar(@PathVariable Long id) {
        return service.cancelar(id);
    }

    @PostMapping("/{id}/pagamentos")
    public VendaResponse adicionarPagamento(@PathVariable Long id, @RequestBody VendaRequest.Pagamento pagamento) {
        return service.adicionarPagamento(id, pagamento);
    }

    @PatchMapping("/{id}/pagamentos/{pagamentoId}/confirmar")
    public VendaResponse confirmarPagamento(@PathVariable Long id, @PathVariable Long pagamentoId) {
        return service.confirmarPagamento(id, pagamentoId);
    }

    @ExceptionHandler(NoSuchElementException.class)
    public ResponseEntity<Map<String, String>> naoEncontrado(NoSuchElementException exception) {
        return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("mensagem", exception.getMessage()));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<Map<String, String>> invalido(IllegalArgumentException exception) {
        return ResponseEntity.badRequest().body(Map.of("mensagem", exception.getMessage()));
    }
}
