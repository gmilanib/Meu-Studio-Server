package com.example.meustudio.agenda;

import com.example.meustudio.shared.BusinessException;
import jakarta.servlet.http.HttpSession;
import java.time.Instant;
import java.util.*;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.view.RedirectView;

@RestController
@RequestMapping("/agenda/google")
class GoogleLoginController {
    private static final String STATE="studio.google.state";
    private static final String PENDING="studio.google.pending";
    private final GoogleConnection connection;
    private final GoogleAgenda google;

    GoogleLoginController(GoogleConnection connection, GoogleAgenda google) {
        this.connection=connection;
        this.google=google;
    }

    record State(UUID owner,String value,Instant until) {}
    record Pending(UUID owner,GoogleConnection.Tokens tokens,Instant until) {}
    record Status(boolean pronto,String agenda,boolean escolhendo,List<GoogleAgenda.Choice> opcoes) {}
    record Selection(String id) {}

    private Pending pending(HttpSession session) {
        var p=(Pending)session.getAttribute(PENDING);
        if(p!=null && p.owner().equals(connection.owner()) && p.until().isAfter(Instant.now())) return p;
        session.removeAttribute(PENDING);
        return null;
    }

    @GetMapping
    Status status(HttpSession session) {
        var link=connection.link();
        var p=pending(session);
        return new Status(connection.ready(),link==null?null:link.name(),p!=null,
                p==null?List.of():google.choices(p.tokens().access_token()));
    }

    @PostMapping("/conectar")
    Map<String,String> connect(HttpSession session) {
        var state=new State(connection.owner(),UUID.randomUUID().toString(),Instant.now().plusSeconds(600));
        var url=connection.authorization(state.value());
        session.removeAttribute(PENDING);
        session.setAttribute(STATE,state);
        return Map.of("url",url);
    }

    @GetMapping("/callback")
    RedirectView callback(HttpSession session,@RequestParam(required=false) String code,
                          @RequestParam(required=false) String state) {
        var expected=(State)session.getAttribute(STATE);
        session.removeAttribute(STATE);
        if(expected!=null && expected.owner().equals(connection.owner()) && expected.value().equals(state) && expected.until().isAfter(Instant.now()) && code!=null) {
            try {
                var tokens=connection.exchange(code);
                session.setAttribute(PENDING,new Pending(connection.owner(),tokens,Instant.now().plusSeconds(600)));
                return new RedirectView("/app/agenda");
            } catch(RuntimeException ignored) {
                // OAuth errors may contain private tokens.
            }
        }
        return new RedirectView("/app/agenda?google=erro");
    }

    @PostMapping("/selecionar")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void select(HttpSession session,@RequestBody Selection choice) {
        var p=pending(session);
        if(p==null) throw new BusinessException("Autorização expirada. Conecte novamente.");
        var calendar=google.choices(p.tokens().access_token()).stream()
                .filter(c->c.id().equals(choice.id())).findFirst()
                .orElseThrow(()->new BusinessException("Selecione uma agenda secundária editável."));
        connection.save(new GoogleConnection.Link(calendar.id(),calendar.summary(),p.tokens().refresh_token()));
        session.removeAttribute(PENDING);
    }

    @DeleteMapping
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void disconnect(HttpSession session) {
        session.removeAttribute(PENDING);
        session.removeAttribute(STATE);
        connection.save(null);
    }

    @ExceptionHandler(GoogleAgenda.Falha.class)
    org.springframework.http.ResponseEntity<Map<String,String>> error(GoogleAgenda.Falha ex) {
        return org.springframework.http.ResponseEntity.status(ex.status).body(Map.of("mensagem",ex.getMessage()));
    }
}
