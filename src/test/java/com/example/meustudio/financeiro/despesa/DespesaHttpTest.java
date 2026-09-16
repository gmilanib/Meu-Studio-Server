package com.example.meustudio.financeiro.despesa;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

@WebMvcTest(DespesaController.class)
class DespesaHttpTest {
    @Autowired MockMvc mvc;
    @MockitoBean DespesaService service;

    @Test
    void cadastraDespesaPagaPeloContratoHttp() throws Exception {
        var id = UUID.randomUUID();
        when(service.criar(any())).thenReturn(new DespesaResponse(id, "Energia", "Utilidades",
                TipoDespesa.FIXA, SituacaoDespesa.PAGA, new BigDecimal("245.90"),
                LocalDate.of(2026, 9, 10), LocalDate.of(2026, 9, 11),
                new BigDecimal("250.00"), "PIX", "Concessionária", null));

        mvc.perform(post("/financeiro/despesas").with(user("teste").roles("USER")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"descricao":"Energia","categoria":"Utilidades","tipo":"FIXA",
                         "situacao":"PAGA","valorPrevisto":245.90,"vencimento":"2026-09-10",
                         "dataPagamento":"2026-09-11","valorPago":250.00,
                         "meioDePagamento":"PIX","fornecedor":"Concessionária"}
                        """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(id.toString()))
                .andExpect(jsonPath("$.situacao").value("PAGA"))
                .andExpect(jsonPath("$.valorPago").value(250.00));

        verify(service).criar(any());
    }

    @Test
    void rejeitaDespesaPagaSemDadosCompletos() throws Exception {
        mvc.perform(post("/financeiro/despesas").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"descricao":"Energia","categoria":"Utilidades","tipo":"FIXA",
                         "situacao":"PAGA","valorPrevisto":245.90,"vencimento":"2026-09-10"}
                        """))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.mensagem").value("Dados inválidos"));

        verifyNoInteractions(service);
    }
}
