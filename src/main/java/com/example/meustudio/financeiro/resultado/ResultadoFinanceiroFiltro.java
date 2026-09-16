package com.example.meustudio.financeiro.resultado;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;

import com.example.meustudio.shared.BusinessException;

public record ResultadoFinanceiroFiltro(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
        AgrupamentoFinanceiro agrupamento) {

    public ResultadoFinanceiroFiltro validar() {
        if (data != null && (dataInicio != null || dataFim != null))
            throw new BusinessException("Informe data ou intervalo de datas, nunca ambos");
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim))
            throw new BusinessException("dataInicio deve ser anterior ou igual a dataFim");
        if (agrupamento == null) throw new BusinessException("O agrupamento é obrigatório");
        return this;
    }

    public LocalDate inicio() { return data != null ? data : dataInicio; }
    public LocalDate fim() { return data != null ? data : dataFim; }
}
