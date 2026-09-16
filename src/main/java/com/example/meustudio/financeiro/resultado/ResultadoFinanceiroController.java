package com.example.meustudio.financeiro.resultado;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/financeiro/relatorio/resultado")
public class ResultadoFinanceiroController {
    private final ResultadoFinanceiroService service;

    public ResultadoFinanceiroController(ResultadoFinanceiroService service) {
        this.service = service;
    }

    @GetMapping
    public ResultadoFinanceiroResponse consultar(@ModelAttribute ResultadoFinanceiroFiltro filtro) {
        return service.consultar(filtro);
    }
}
