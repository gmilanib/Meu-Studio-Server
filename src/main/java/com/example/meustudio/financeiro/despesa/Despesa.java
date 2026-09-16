package com.example.meustudio.financeiro.despesa;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "despesas")
public class Despesa {
    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(nullable = false, length = 160)
    private String descricao;

    @Column(nullable = false, length = 80)
    private String categoria;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private TipoDespesa tipo;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 12)
    private SituacaoDespesa situacao;

    @Column(name = "valor_previsto", nullable = false, precision = 12, scale = 2)
    private BigDecimal valorPrevisto;

    @Column(nullable = false)
    private LocalDate vencimento;

    @Column(name = "data_pagamento")
    private LocalDate dataPagamento;

    @Column(name = "valor_pago", precision = 12, scale = 2)
    private BigDecimal valorPago;

    @Column(name = "meio_pagamento", length = 30)
    private String meioDePagamento;

    @Column(length = 120)
    private String fornecedor;

    @Column(length = 1000)
    private String observacoes;

    public void atualizar(DespesaRequest request) {
        descricao = request.descricao().trim();
        categoria = request.categoria().trim();
        tipo = request.tipo();
        valorPrevisto = request.valorPrevisto();
        vencimento = request.vencimento();
        fornecedor = textoOpcional(request.fornecedor());
        observacoes = textoOpcional(request.observacoes());
        situacao = request.situacao();
        if (situacao == SituacaoDespesa.PAGA) {
            pagar(new PagamentoDespesaRequest(request.dataPagamento(), request.valorPago(),
                    request.meioDePagamento()));
        } else {
            limparPagamento();
        }
    }

    public void pagar(PagamentoDespesaRequest pagamento) {
        situacao = SituacaoDespesa.PAGA;
        dataPagamento = pagamento.dataPagamento();
        valorPago = pagamento.valorPago();
        meioDePagamento = pagamento.meioDePagamento().trim();
    }

    public void desfazerPagamento() {
        situacao = SituacaoDespesa.PENDENTE;
        limparPagamento();
    }

    public void cancelar() {
        situacao = SituacaoDespesa.CANCELADA;
        limparPagamento();
    }

    public void restaurar() {
        situacao = SituacaoDespesa.PENDENTE;
        limparPagamento();
    }

    public SituacaoDespesa situacaoEfetiva(LocalDate hoje) {
        return situacao == SituacaoDespesa.PENDENTE && vencimento.isBefore(hoje)
                ? SituacaoDespesa.VENCIDA : situacao;
    }

    public LocalDate dataEfetiva() {
        return situacao == SituacaoDespesa.PAGA ? dataPagamento : vencimento;
    }

    private void limparPagamento() {
        dataPagamento = null;
        valorPago = null;
        meioDePagamento = null;
    }

    private String textoOpcional(String valor) {
        return valor == null || valor.isBlank() ? null : valor.trim();
    }

    public UUID getId() { return id; }
    public String getDescricao() { return descricao; }
    public String getCategoria() { return categoria; }
    public TipoDespesa getTipo() { return tipo; }
    public SituacaoDespesa getSituacao() { return situacao; }
    public BigDecimal getValorPrevisto() { return valorPrevisto; }
    public LocalDate getVencimento() { return vencimento; }
    public LocalDate getDataPagamento() { return dataPagamento; }
    public BigDecimal getValorPago() { return valorPago; }
    public String getMeioDePagamento() { return meioDePagamento; }
    public String getFornecedor() { return fornecedor; }
    public String getObservacoes() { return observacoes; }
}
