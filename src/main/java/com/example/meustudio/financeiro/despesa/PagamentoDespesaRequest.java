package com.example.meustudio.financeiro.despesa;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record PagamentoDespesaRequest(
        @NotNull(message = "A data do pagamento é obrigatória") LocalDate dataPagamento,
        @NotNull(message = "O valor pago é obrigatório")
        @Positive(message = "O valor pago deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Valor pago deve ter no máximo 10 inteiros e 2 casas decimais")
        BigDecimal valorPago,
        @NotBlank(message = "O meio de pagamento é obrigatório")
        @Size(max = 30, message = "Meio de pagamento deve ter no máximo 30 caracteres")
        String meioDePagamento) {
}
