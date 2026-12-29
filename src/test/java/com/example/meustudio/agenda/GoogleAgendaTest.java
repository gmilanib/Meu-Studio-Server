package com.example.meustudio.agenda;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

import java.nio.file.*;
import java.time.LocalDate;
import java.util.*;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.http.*;
import org.springframework.mock.web.MockHttpSession;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;
import tools.jackson.databind.json.JsonMapper;

class GoogleAgendaTest {
    @TempDir Path directory;
    GoogleConnection connection;
    StudioIdentity user;
    UUID ana = UUID.randomUUID(), bia = UUID.randomUUID();

    @BeforeEach void setup() {
        user=mock(StudioIdentity.class);
        when(user.id()).thenReturn(ana);
        connection=new GoogleConnection(new JsonMapper(),user,directory.toString(),"https://localhost:8082/agenda/google/callback");
    }

    @Test void conexoesSeparadasPorUsuario() {
        var a=new GoogleConnection.Link("a","Agenda A","token-a");
        var b=new GoogleConnection.Link("b","Agenda B","token-b");
        connection.save(a);
        when(user.id()).thenReturn(bia);
        assertNull(connection.link());
        assertThrows(GoogleAgenda.Falha.class,connection::access);
        connection.save(b);
        assertEquals(b,connection.link());
        connection.save(null);
        when(user.id()).thenReturn(ana);
        assertEquals(a,connection.link());
    }

    @Test void retornoVinculadoAoUsuarioEEstadoDeUsoUnico() throws Exception {
        Files.writeString(directory.resolve("google-client.json"),
            "{\"web\":{\"client_id\":\"client\",\"client_secret\":\"private-test\"}}");
        var auth=spy(connection);
        var google=mock(GoogleAgenda.class);
        var controller=new GoogleLoginController(auth,google);
        var session=new MockHttpSession();
        var url=controller.connect(session).get("url");
        assertTrue(url.startsWith("https://accounts.google.com/"));
        assertFalse(url.contains("private-test"));
        var state=url.split("state=")[1].split("&")[0];
        when(user.id()).thenReturn(bia);
        assertTrue(controller.callback(session,"code",state).getUrl().contains("erro"));
        when(user.id()).thenReturn(ana);
        assertTrue(controller.callback(session,"code",state).getUrl().contains("erro"));
        verify(auth,never()).exchange(anyString());
        doReturn(new GoogleConnection.Tokens("access","refresh")).when(auth).exchange("ok");
        when(google.choices("access")).thenReturn(List.of(new GoogleAgenda.Choice("test","Teste","owner",false)));
        state=controller.connect(session).get("url").split("state=")[1].split("&")[0];
        assertEquals("/app/agenda",controller.callback(session,"ok",state).getUrl());
        assertThrows(com.example.meustudio.shared.BusinessException.class,
            ()->controller.select(session,new GoogleLoginController.Selection("outra")));
        controller.select(session,new GoogleLoginController.Selection("test"));
        assertEquals("test",auth.link().calendar());
        assertFalse(controller.status(session).escolhendo());
    }

    @Test void calendarioGooglePaginadoEConflitoDeVersao() {
        var auth=mock(GoogleConnection.class);
        when(auth.access()).thenReturn(new GoogleConnection.Access("teste@group.calendar.google.com","token"));
        var builder=RestClient.builder();
        var server=MockRestServiceServer.bindTo(builder).build();
        var google=new GoogleAgenda(auth,builder.build());
        server.expect(method(HttpMethod.GET)).andExpect(header("Authorization","Bearer token"))
            .andRespond(withSuccess("""
                {"items":[{"id":"a","summary":"Pessoal","primary":true,"accessRole":"owner"},
                 {"id":"b","summary":"Teste","accessRole":"writer"}]}
                """,MediaType.APPLICATION_JSON));
        server.expect(method(HttpMethod.GET)).andRespond(withSuccess("""
            {"items":[{"id":"123","summary":"Visita","etag":"\\"1\\"","start":{"dateTime":"2026-12-28T13:00:00Z"},
            "end":{"dateTime":"2026-12-28T14:00:00Z"}}],"nextPageToken":"page2"}
            """,MediaType.APPLICATION_JSON));
        server.expect(queryParam("pageToken","page2")).andRespond(withSuccess("""
            {"items":[{"id":"456","start":{"date":"2026-12-29"},"end":{"date":"2026-12-30"}}]}
            """,MediaType.APPLICATION_JSON));
        server.expect(method(HttpMethod.DELETE)).andExpect(header("If-Match","\"1\""))
            .andRespond(withStatus(HttpStatus.PRECONDITION_FAILED));
        assertEquals(List.of("b"),google.choices("token").stream().map(GoogleAgenda.Choice::id).toList());
        var events=google.listar(LocalDate.of(2026,12,28));
        assertEquals(2,events.size());
        assertEquals(10,events.getFirst().inicio().getHour());
        assertTrue(events.getLast().diaInteiro());
        assertEquals(409,assertThrows(GoogleAgenda.Falha.class,()->google.excluir("123","\"1\"")).status);
        server.verify();
    }
}
