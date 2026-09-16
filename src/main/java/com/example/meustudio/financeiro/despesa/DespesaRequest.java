package com.example.meustudio.financeiro.despesa;

import java.math.BigDecimal;
import java.time.LocalDate;

import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Digits;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

public record DespesaRequest(
        @NotBlank(message = "A descrição é obrigatória")
        @Size(max = 160, message = "Descrição deve ter no máximo 160 caracteres") String descricao,
        @NotBlank(message = "A categoria é obrigatória")
        @Size(max = 80, message = "Categoria deve ter no máximo 80 caracteres") String categoria,
        @NotNull(message = "O tipo é obrigatório") TipoDespesa tipo,
        @NotNull(message = "A situação é obrigatória") SituacaoDespesa situacao,
        @NotNull(message = "O valor previsto é obrigatório")
        @Positive(message = "O valor previsto deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Valor previsto deve ter no máximo 10 inteiros e 2 casas decimais")
        BigDecimal valorPrevisto,
        @NotNull(message = "O vencimento é obrigatório") LocalDate vencimento,
        LocalDate dataPagamento,
        @Positive(message = "O valor pago deve ser maior que zero")
        @Digits(integer = 10, fraction = 2, message = "Valor pago deve ter no máximo 10 inteiros e 2 casas decimais")
        BigDecimal valorPago,
        @Size(max = 30, message = "Meio de pagamento deve ter no máximo 30 caracteres") String meioDePagamento,
        @Size(max = 120, message = "Fornecedor deve ter no máximo 120 caracteres") String fornecedor,
        @Size(max = 1000, message = "Observações devem ter no máximo 1000 caracteres") String observacoes) {

    @AssertTrue(message = "Despesa paga exige data, valor e meio de pagamento; outros estados não aceitam pagamento")
    public boolean isPagamentoCoerente() {
        boolean temMeio = meioDePagamento != null && !meioDePagamento.isBlank();
        if (situacao == SituacaoDespesa.PAGA) {
            return dataPagamento != null && valorPago != null && temMeio;
        }
        return dataPagamento == null && valorPago == null && !temMeio;
    }

    @AssertTrue(message = "VENCIDA é uma situação calculada e não pode ser informada")
    public boolean isSituacaoPersistivel() {
        return situacao == null || situacao.persistivel();
    }
}
