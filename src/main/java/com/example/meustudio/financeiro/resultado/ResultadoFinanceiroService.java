package com.example.meustudio.financeiro.resultado;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.TreeMap;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import com.example.meustudio.financeiro.FinanceiroRepository;
import com.example.meustudio.financeiro.despesa.Despesa;
import com.example.meustudio.financeiro.despesa.DespesaRepository;
import com.example.meustudio.financeiro.despesa.SituacaoDespesa;
import com.example.meustudio.financeiro.faturamento.Faturamento;

@Service
public class ResultadoFinanceiroService {
    private final FinanceiroRepository faturamentos;
    private final DespesaRepository despesas;

    public ResultadoFinanceiroService(FinanceiroRepository faturamentos, DespesaRepository despesas) {
        this.faturamentos = faturamentos;
        this.despesas = despesas;
    }

    public ResultadoFinanceiroResponse consultar(ResultadoFinanceiroFiltro filtro) {
        filtro.validar();
        var grupos = new TreeMap<String, Valores>();

        faturamentos.findAll(faturamentosNoPeriodo(filtro)).forEach(item -> {
            String periodo = periodo(item.getDataFaturamento(), filtro.agrupamento());
            grupos.computeIfAbsent(periodo, chave -> new Valores()).faturamento =
                    grupos.get(periodo).faturamento.add(item.getValorBrutoFaturamento());
        });
        despesas.findAll(despesasNoPeriodo(filtro)).forEach(item -> {
            String periodo = periodo(item.getDataPagamento(), filtro.agrupamento());
            grupos.computeIfAbsent(periodo, chave -> new Valores()).despesa =
                    grupos.get(periodo).despesa.add(item.getValorPago());
        });

        BigDecimal faturamentoTotal = grupos.values().stream()
                .map(valor -> valor.faturamento).reduce(BigDecimal.ZERO, BigDecimal::add);
        BigDecimal despesaTotal = grupos.values().stream()
                .map(valor -> valor.despesa).reduce(BigDecimal.ZERO, BigDecimal::add);
        var pontos = new ArrayList<ResultadoFinanceiroResponse.Ponto>();
        grupos.forEach((periodo, valor) -> pontos.add(new ResultadoFinanceiroResponse.Ponto(periodo,
                valor.faturamento, valor.despesa, valor.faturamento.subtract(valor.despesa))));
        return new ResultadoFinanceiroResponse(faturamentoTotal, despesaTotal,
                faturamentoTotal.subtract(despesaTotal), pontos);
    }

    private Specification<Faturamento> faturamentosNoPeriodo(ResultadoFinanceiroFiltro filtro) {
        return (root, query, cb) -> intervalo(root.get("dataFaturamento"), filtro, cb);
    }

    private Specification<Despesa> despesasNoPeriodo(ResultadoFinanceiroFiltro filtro) {
        return (root, query, cb) -> cb.and(
                cb.equal(root.get("situacao"), SituacaoDespesa.PAGA),
                intervalo(root.get("dataPagamento"), filtro, cb));
    }

    private jakarta.persistence.criteria.Predicate intervalo(
            jakarta.persistence.criteria.Path<LocalDate> campo,
            ResultadoFinanceiroFiltro filtro,
            jakarta.persistence.criteria.CriteriaBuilder cb) {
        if (filtro.inicio() != null && filtro.fim() != null)
            return cb.between(campo, filtro.inicio(), filtro.fim());
        if (filtro.inicio() != null) return cb.greaterThanOrEqualTo(campo, filtro.inicio());
        if (filtro.fim() != null) return cb.lessThanOrEqualTo(campo, filtro.fim());
        return cb.conjunction();
    }

    private String periodo(LocalDate data, AgrupamentoFinanceiro agrupamento) {
        return agrupamento == AgrupamentoFinanceiro.MENSAL ? YearMonth.from(data).toString() : data.toString();
    }

    private static class Valores {
        private BigDecimal faturamento = BigDecimal.ZERO;
        private BigDecimal despesa = BigDecimal.ZERO;
    }
}
