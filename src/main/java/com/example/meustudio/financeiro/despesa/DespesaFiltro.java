package com.example.meustudio.financeiro.despesa;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Locale;

import org.springframework.data.jpa.domain.Specification;
import org.springframework.format.annotation.DateTimeFormat;

import com.example.meustudio.shared.BusinessException;

import jakarta.persistence.criteria.Predicate;

public record DespesaFiltro(
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataInicio,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate dataFim,
        String descricao,
        String categoria,
        TipoDespesa tipo,
        SituacaoDespesa situacao,
        String fornecedor,
        String meioDePagamento) {

    public Specification<Despesa> toSpecification(LocalDate hoje) {
        validarDatas();
        return (root, query, cb) -> {
            var filtros = new ArrayList<Predicate>();
            if (data != null) filtros.add(dataEfetiva(root, cb, data, data));
            if (dataInicio != null || dataFim != null) filtros.add(dataEfetiva(root, cb, dataInicio, dataFim));
            if (descricao != null && !descricao.isBlank())
                filtros.add(cb.like(cb.lower(root.get("descricao")), trecho(descricao), '\\'));
            if (categoria != null && !categoria.isBlank())
                filtros.add(cb.like(cb.lower(root.get("categoria")), trecho(categoria), '\\'));
            if (tipo != null) filtros.add(cb.equal(root.get("tipo"), tipo));
            if (fornecedor != null && !fornecedor.isBlank())
                filtros.add(cb.like(cb.lower(root.get("fornecedor")), trecho(fornecedor), '\\'));
            if (meioDePagamento != null && !meioDePagamento.isBlank())
                filtros.add(cb.equal(root.get("meioDePagamento"), meioDePagamento.trim()));
            if (situacao != null) filtros.add(situacao(root, cb, hoje));
            return cb.and(filtros.toArray(Predicate[]::new));
        };
    }

    private Predicate dataEfetiva(jakarta.persistence.criteria.Root<Despesa> root,
            jakarta.persistence.criteria.CriteriaBuilder cb, LocalDate inicio, LocalDate fim) {
        Predicate pagamento = intervalo(cb, root.get("dataPagamento"), inicio, fim);
        Predicate vencimento = intervalo(cb, root.get("vencimento"), inicio, fim);
        return cb.or(
                cb.and(cb.equal(root.get("situacao"), SituacaoDespesa.PAGA), pagamento),
                cb.and(cb.notEqual(root.get("situacao"), SituacaoDespesa.PAGA), vencimento));
    }

    private Predicate intervalo(jakarta.persistence.criteria.CriteriaBuilder cb,
            jakarta.persistence.criteria.Path<LocalDate> campo, LocalDate inicio, LocalDate fim) {
        if (inicio != null && fim != null) return cb.between(campo, inicio, fim);
        if (inicio != null) return cb.greaterThanOrEqualTo(campo, inicio);
        return cb.lessThanOrEqualTo(campo, fim);
    }

    private Predicate situacao(jakarta.persistence.criteria.Root<Despesa> root,
            jakarta.persistence.criteria.CriteriaBuilder cb, LocalDate hoje) {
        if (situacao == SituacaoDespesa.VENCIDA)
            return cb.and(cb.equal(root.get("situacao"), SituacaoDespesa.PENDENTE),
                    cb.lessThan(root.get("vencimento"), hoje));
        if (situacao == SituacaoDespesa.PENDENTE)
            return cb.and(cb.equal(root.get("situacao"), SituacaoDespesa.PENDENTE),
                    cb.greaterThanOrEqualTo(root.get("vencimento"), hoje));
        return cb.equal(root.get("situacao"), situacao);
    }

    private void validarDatas() {
        if (data != null && (dataInicio != null || dataFim != null))
            throw new BusinessException("Informe data ou intervalo de datas, nunca ambos");
        if (dataInicio != null && dataFim != null && dataInicio.isAfter(dataFim))
            throw new BusinessException("dataInicio deve ser anterior ou igual a dataFim");
    }

    private String trecho(String texto) {
        return "%" + texto.trim().toLowerCase(Locale.ROOT)
                .replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
    }
}
