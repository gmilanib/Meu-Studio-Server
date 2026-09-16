package com.example.meustudio.financeiro;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
class ResultadoFinanceiroApiTest {
    @Autowired WebApplicationContext context;
    @Autowired ObjectMapper mapper;
    MockMvc mvc;

    @BeforeEach
    void setup() {
        mvc = MockMvcBuilders.webAppContextSetup(context).apply(springSecurity()).build();
    }

    @Test
    void calculaResultadoRealizadoPorDiaEMes() throws Exception {
        LocalDate data = LocalDate.now(ZoneId.of("America/Sao_Paulo")).minusDays(2);
        String procedimentoId = criarProcedimento();
        criarFaturamento(procedimentoId, data, 300);
        criarDespesa(data, "PAGA", 125);
        criarDespesa(data, "PENDENTE", 80);

        mvc.perform(get("/financeiro/relatorio/resultado").with(user("teste"))
                .param("dataInicio", data.toString()).param("dataFim", data.toString())
                .param("agrupamento", "DIARIO"))
                .andExpect(status().isOk()).andExpect(jsonPath("$.faturamentoTotal").value(300))
                .andExpect(jsonPath("$.despesaTotal").value(125))
                .andExpect(jsonPath("$.saldo").value(175))
                .andExpect(jsonPath("$.pontos[0].periodo").value(data.toString()))
                .andExpect(jsonPath("$.pontos[0].saldo").value(175));

        mvc.perform(get("/financeiro/relatorio/resultado").with(user("teste"))
                .param("data", data.toString()).param("agrupamento", "MENSAL"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.pontos[0].periodo").value(data.toString().substring(0, 7)));
    }

    @Test
    void rejeitaFiltrosDeDataConflitantes() throws Exception {
        String data = LocalDate.now().toString();
        mvc.perform(get("/financeiro/relatorio/resultado").with(user("teste"))
                .param("data", data).param("dataInicio", data).param("agrupamento", "DIARIO"))
                .andExpect(status().isBadRequest());
    }

    private String criarProcedimento() throws Exception {
        String nome = "Resultado " + UUID.randomUUID();
        String resposta = mvc.perform(post("/procedimentos").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"nome\":\"" + nome + "\",\"preco\":300,\"duracaoMinutos\":30}"))
                .andExpect(status().isCreated()).andReturn().getResponse().getContentAsString();
        return mapper.readTree(resposta).get("id").asString();
    }

    private void criarFaturamento(String procedimentoId, LocalDate data, int valor) throws Exception {
        mvc.perform(post("/financeiro/lancar").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"data":"%s","cliente":"Cliente resultado","procedimentoId":"%s",
                         "valor":%d,"meioDePagamento":"PIX"}
                        """.formatted(data, procedimentoId, valor)))
                .andExpect(status().isCreated());
    }

    private void criarDespesa(LocalDate data, String situacao, int valor) throws Exception {
        String pagamento = situacao.equals("PAGA")
                ? ",\"dataPagamento\":\"" + data + "\",\"valorPago\":" + valor + ",\"meioDePagamento\":\"PIX\""
                : "";
        mvc.perform(post("/financeiro/despesas").with(user("teste")).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"descricao":"Despesa %s","categoria":"Teste","tipo":"VARIAVEL",
                         "situacao":"%s","valorPrevisto":%d,"vencimento":"%s"%s}
                        """.formatted(UUID.randomUUID(), situacao, valor, data, pagamento)))
                .andExpect(status().isCreated());
    }
}
