package com.example.meustudio.financeiro.despesa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

public record DespesaResponse(
        UUID id,
        String descricao,
        String categoria,
        TipoDespesa tipo,
        SituacaoDespesa situacao,
        BigDecimal valorPrevisto,
        LocalDate vencimento,
        LocalDate dataPagamento,
        BigDecimal valorPago,
        String meioDePagamento,
        String fornecedor,
        String observacoes) {

    public static DespesaResponse fromEntity(Despesa despesa, LocalDate hoje) {
        return new DespesaResponse(despesa.getId(), despesa.getDescricao(), despesa.getCategoria(),
                despesa.getTipo(), despesa.situacaoEfetiva(hoje), despesa.getValorPrevisto(),
                despesa.getVencimento(), despesa.getDataPagamento(), despesa.getValorPago(),
                despesa.getMeioDePagamento(), despesa.getFornecedor(), despesa.getObservacoes());
    }
}
