package com.example.meustudio.financeiro.despesa;

import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import jakarta.validation.Valid;

@RestController
@RequestMapping("/financeiro/despesas")
public class DespesaController {
    private final DespesaService service;

    public DespesaController(DespesaService service) {
        this.service = service;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public DespesaResponse criar(@Valid @RequestBody DespesaRequest request) {
        return service.criar(request);
    }

    @GetMapping
    public DespesaPaginaResponse listar(@ModelAttribute DespesaFiltro filtro,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        return service.listar(filtro, page, size);
    }

    @PutMapping("/{id}")
    public DespesaResponse atualizar(@PathVariable UUID id, @Valid @RequestBody DespesaRequest request) {
        return service.atualizar(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@PathVariable UUID id) {
        service.excluir(id);
    }

    @PutMapping("/{id}/pagamento")
    public DespesaResponse pagar(@PathVariable UUID id,
            @Valid @RequestBody PagamentoDespesaRequest request) {
        return service.pagar(id, request);
    }

    @DeleteMapping("/{id}/pagamento")
    public DespesaResponse desfazerPagamento(@PathVariable UUID id) {
        return service.desfazerPagamento(id);
    }

    @PutMapping("/{id}/cancelamento")
    public DespesaResponse cancelar(@PathVariable UUID id) {
        return service.cancelar(id);
    }

    @DeleteMapping("/{id}/cancelamento")
    public DespesaResponse restaurar(@PathVariable UUID id) {
        return service.restaurar(id);
    }
}
