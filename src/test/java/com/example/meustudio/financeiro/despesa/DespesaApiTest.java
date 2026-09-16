package com.example.meustudio.financeiro.despesa;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.UUID;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.context.WebApplicationContext;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class DespesaApiTest {
    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper mapper;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void percorreCicloCompletoECalculaVencimento() throws Exception {
        LocalDate ontem = hoje().minusDays(1);
        String descricao = "Energia " + UUID.randomUUID();
        String id = criar(pendente(descricao, ontem), "VENCIDA");

        mvc.perform(put("/financeiro/despesas/{id}/pagamento", id).with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataPagamento\":\"" + hoje() + "\",\"valorPago\":250,\"meioDePagamento\":\"PIX\"}"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("PAGA"))
                .andExpect(jsonPath("$.valorPago").value(250));

        mvc.perform(put("/financeiro/despesas/{id}/cancelamento", id).with(user("teste")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("CANCELADA"))
                .andExpect(jsonPath("$.valorPago").doesNotExist());
        mvc.perform(delete("/financeiro/despesas/{id}/cancelamento", id).with(user("teste")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("VENCIDA"));

        mvc.perform(put("/financeiro/despesas/{id}/pagamento", id).with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"dataPagamento\":\"" + hoje() + "\",\"valorPago\":249.50,\"meioDePagamento\":\"Cartão\"}"))
                .andExpect(status().isOk());
        mvc.perform(delete("/financeiro/despesas/{id}/pagamento", id).with(user("teste")).with(csrf()))
                .andExpect(status().isOk()).andExpect(jsonPath("$.situacao").value("VENCIDA"))
                .andExpect(jsonPath("$.meioDePagamento").doesNotExist());

        mvc.perform(delete("/financeiro/despesas/{id}", id).with(user("teste")).with(csrf()))
                .andExpect(status().isNoContent());
        mvc.perform(delete("/financeiro/despesas/{id}", id).with(user("teste")).with(csrf()))
                .andExpect(status().isNotFound());
    }

    @Test
    void cadastraEditaEFiltraPelaDataEfetiva() throws Exception {
        String prefixo = UUID.randomUUID().toString();
        LocalDate pagamento = hoje().minusDays(2);
        String paga = """
                {"descricao":"%s paga","categoria":"Utilidades","tipo":"FIXA","situacao":"PAGA",
                 "valorPrevisto":100,"vencimento":"%s","dataPagamento":"%s","valorPago":120,
                 "meioDePagamento":"PIX","fornecedor":"Empresa","observacoes":"Pago com ajuste"}
                """.formatted(prefixo, hoje().minusDays(5), pagamento);
        String id = criar(paga, "PAGA");
        criar(pendente(prefixo + " futura", hoje().plusDays(2)), "PENDENTE");

        mvc.perform(get("/financeiro/despesas").with(user("teste"))
                .param("data", pagamento.toString()).param("descricao", prefixo)
                .param("categoria", "util").param("tipo", "FIXA").param("situacao", "PAGA")
                .param("fornecedor", "Emp").param("meioDePagamento", "PIX"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.content[0].id").value(id));

        String editada = pendente(prefixo + " editada", hoje().plusDays(4))
                .replace("\"categoria\":\"Limpeza\"", "\"categoria\":\"Estrutura\"");
        mvc.perform(put("/financeiro/despesas/{id}", id).with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(editada))
                .andExpect(status().isOk()).andExpect(jsonPath("$.descricao").value(prefixo + " editada"))
                .andExpect(jsonPath("$.situacao").value("PENDENTE"))
                .andExpect(jsonPath("$.valorPago").doesNotExist());
    }

    @Test
    void protegeContratoAutenticacaoCsrfETransicoesInvalidas() throws Exception {
        mvc.perform(get("/financeiro/despesas")).andExpect(status().isForbidden());
        mvc.perform(get("/financeiro/despesas").with(user("auditor").roles("AUDITOR")))
                .andExpect(status().isOk());
        mvc.perform(post("/financeiro/despesas").with(user("teste"))
                .contentType(MediaType.APPLICATION_JSON).content(pendente("Sem CSRF", hoje())))
                .andExpect(status().isForbidden());
        mvc.perform(post("/financeiro/despesas").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(pendente("X", hoje()).replace("PENDENTE", "VENCIDA")))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/financeiro/despesas").with(user("teste"))
                .param("data", hoje().toString()).param("dataInicio", hoje().toString()))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/financeiro/despesas").with(user("teste")).param("size", "51"))
                .andExpect(status().isBadRequest());
    }

    private String criar(String corpo, String situacao) throws Exception {
        String resposta = mvc.perform(post("/financeiro/despesas").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(corpo))
                .andExpect(status().isCreated()).andExpect(jsonPath("$.situacao").value(situacao))
                .andReturn().getResponse().getContentAsString();
        return mapper.readTree(resposta).get("id").asString();
    }

    private String pendente(String descricao, LocalDate vencimento) {
        return """
                {"descricao":"%s","categoria":"Limpeza","tipo":"VARIAVEL","situacao":"PENDENTE",
                 "valorPrevisto":50.00,"vencimento":"%s","fornecedor":"Mercado"}
                """.formatted(descricao, vencimento);
    }

    private LocalDate hoje() {
        return LocalDate.now(ZoneId.of("America/Sao_Paulo"));
    }
}
