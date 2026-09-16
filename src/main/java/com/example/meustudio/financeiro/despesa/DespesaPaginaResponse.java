package com.example.meustudio.financeiro.despesa;

import java.util.List;

import org.springframework.data.domain.Page;

public record DespesaPaginaResponse(
        List<DespesaResponse> content,
        int page,
        int size,
        long totalElements,
        int totalPages) {
    static DespesaPaginaResponse fromPage(Page<DespesaResponse> page) {
        return new DespesaPaginaResponse(page.getContent(), page.getNumber(), page.getSize(),
                page.getTotalElements(), page.getTotalPages());
    }
}
