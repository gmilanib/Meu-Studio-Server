package com.example.meustudio.financeiro.resultado;

import java.math.BigDecimal;
import java.util.List;

public record ResultadoFinanceiroResponse(
        BigDecimal faturamentoTotal,
        BigDecimal despesaTotal,
        BigDecimal saldo,
        List<Ponto> pontos) {

    public record Ponto(String periodo, BigDecimal faturamento, BigDecimal despesas, BigDecimal saldo) {}
}
