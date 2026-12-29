package com.example.meustudio.agenda;

import static com.example.meustudio.agenda.AgendaController.*;
import com.example.meustudio.shared.BusinessException;
import java.net.URI;
import java.net.http.HttpClient;
import java.time.*;
import java.util.*;
import org.springframework.http.HttpMethod;
import org.springframework.http.client.JdkClientHttpRequestFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.client.*;
import org.springframework.web.util.UriComponentsBuilder;

@Service
class GoogleAgenda {
    static final ZoneId ZONE = ZoneId.of("America/Sao_Paulo");
    private final GoogleConnection connection;
    private final RestClient rest;
    private static final String BASE = "https://www.googleapis.com/calendar/v3";

    @org.springframework.beans.factory.annotation.Autowired
    GoogleAgenda(GoogleConnection connection) {
        this(connection,http());
    }

    GoogleAgenda(GoogleConnection connection, RestClient rest) {
        this.connection = connection;
        this.rest = rest;
    }

    static RestClient http() {
        var factory = new JdkClientHttpRequestFactory(HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(8)).build());
        factory.setReadTimeout(Duration.ofSeconds(20));
        return RestClient.builder().requestFactory(factory).build();
    }

    static class Falha extends RuntimeException {
        final int status;
        Falha(int status, String message) { super(message); this.status=status; }
    }

    record Choice(String id, String summary, String accessRole, Boolean primary) {}
    record Calendars(List<Choice> items, String nextPageToken) {}
    record When(LocalDate date, OffsetDateTime dateTime) {
        LocalDateTime local() {
            return date != null ? date.atStartOfDay() : dateTime.atZoneSameInstant(ZONE).toLocalDateTime();
        }
    }
    record Item(String id,String summary,When start,When end,String etag,String recurringEventId) {
        Evento evento() {
            return new Evento(id,summary==null?"Sem título":summary,start.local(),end.local(),
                    start.date()!=null,recurringEventId!=null,etag);
        }
    }
    record Events(List<Item> items,String nextPageToken) {}

    boolean configurada() { return connection.link()!=null; }

    private <T> T request(HttpMethod method, URI uri, String token, String version, Object body, Class<T> type) {
        try {
            var req=rest.method(method).uri(uri).headers(h->h.setBearerAuth(token));
            if(version!=null) req.header("If-Match",version);
            if(body!=null) req.body(body);
            return req.retrieve().body(type);
        } catch(RestClientResponseException e) {
            throw switch(e.getStatusCode().value()) {
                case 409,410,412 -> new Falha(409,"O evento já existe ou mudou no Google. Atualize a agenda.");
                case 404 -> new Falha(404,"Agenda ou evento indisponível. Atualize a agenda.");
                case 401,403 -> new Falha(502,"Verifique as permissões do Google Agenda e reconecte.");
                default -> new Falha(502,"O Google não concluiu a solicitação. Confira a agenda antes de tentar novamente.");
            };
        } catch(RestClientException e) {
            throw new Falha(503,"Falha ao acessar o Google. Atualize a agenda antes de repetir a operação.");
        }
    }

    List<Choice> choices(String token) {
        var result=new ArrayList<Choice>();
        String page=null;
        do {
            var uri=UriComponentsBuilder.fromUriString(BASE+"/users/me/calendarList")
                    .queryParam("minAccessRole","writer").queryParam("fields","nextPageToken,items(id,summary,primary,accessRole)");
            if(page!=null) uri.queryParam("pageToken","{page}");
            var list=request(HttpMethod.GET,uri.encode().buildAndExpand(Map.of("page",Objects.toString(page,""))).toUri(),
                    token,null,null,Calendars.class);
            if(list.items()!=null) for(var c:list.items())
                if(!Boolean.TRUE.equals(c.primary()) && ("writer".equals(c.accessRole())||"owner".equals(c.accessRole()))) result.add(c);
            page=list.nextPageToken();
        } while(page!=null);
        return result;
    }

    private UriComponentsBuilder events() {
        return UriComponentsBuilder.fromUriString(BASE+"/calendars/{calendar}/events");
    }

    List<Evento> listar(LocalDate inicio) {
        var access=connection.access();
        var result=new ArrayList<Evento>();
        String page=null;
        do {
            var uri=events().queryParam("timeMin","{from}").queryParam("timeMax","{to}")
                    .queryParam("singleEvents","true").queryParam("orderBy","startTime")
                    .queryParam("timeZone",ZONE.getId()).queryParam("eventTypes","default")
                    .queryParam("fields","nextPageToken,items(id,summary,start,end,etag,recurringEventId)");
            if(page!=null) uri.queryParam("pageToken","{page}");
            var url=uri.encode().buildAndExpand(Map.of("calendar",access.calendar(),
                    "from",inicio.atStartOfDay(ZONE).toInstant().toString(),
                    "to",inicio.plusDays(7).atStartOfDay(ZONE).toInstant().toString(),
                    "page",Objects.toString(page,""))).toUri();
            var list=request(HttpMethod.GET,url,access.token(),null,null,Events.class);
            if(list.items()!=null) for(var item:list.items()) result.add(item.evento());
            page=list.nextPageToken();
        } while(page!=null);
        return result;
    }

    private Map<String,String> time(LocalDateTime value) {
        return Map.of("dateTime", value.atZone(ZONE).toInstant().toString(),"timeZone",ZONE.getId());
    }

    private URI target(String calendar,String id,String version) {
        if(!id.matches("[a-zA-Z0-9_-]{1,1024}") || version==null || !version.matches("\"[a-zA-Z0-9_-]{1,200}\""))
            throw new BusinessException("Evento ou versão inválida.");
        return events().pathSegment("{id}").encode().buildAndExpand(calendar,id).toUri();
    }

    Evento salvar(String id,Pedido p) {
        var access=connection.access();
        var body=new HashMap<String,Object>();
        body.put("summary",p.titulo().strip());
        body.put("start",time(p.inicio()));
        body.put("end",time(p.fim()));
        if(id==null) {
            body.put("id",p.chave().toString().replace("-",""));
            return request(HttpMethod.POST,events().encode().buildAndExpand(access.calendar()).toUri(),
                    access.token(),null,body,Item.class).evento();
        }
        return request(HttpMethod.PATCH,target(access.calendar(),id,p.versao()),
                access.token(),p.versao(),body,Item.class).evento();
    }

    void excluir(String id,String versao) {
        var access=connection.access();
        request(HttpMethod.DELETE,target(access.calendar(),id,versao),access.token(),versao,null,Void.class);
    }
}
