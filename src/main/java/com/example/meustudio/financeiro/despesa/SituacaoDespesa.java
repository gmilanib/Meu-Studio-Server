package com.example.meustudio.financeiro.despesa;

public enum SituacaoDespesa {
    PENDENTE,
    VENCIDA,
    PAGA,
    CANCELADA;

    public boolean persistivel() {
        return this != VENCIDA;
    }
}
