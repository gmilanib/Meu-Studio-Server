package com.example.meustudio.agenda;

import com.google.auth.oauth2.UserCredentials;
import java.io.IOException;
import java.nio.file.*;
import java.nio.file.attribute.PosixFilePermissions;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.RestClient;
import org.springframework.web.util.UriComponentsBuilder;
import tools.jackson.databind.ObjectMapper;

@Component
class GoogleConnection {
    private final ObjectMapper json;
    private final Path directory;
    private final String redirect;
    private final RestClient http = GoogleAgenda.http();
    private final StudioIdentity identity;
    private final Map<UUID,UserCredentials> credentialsByUser = new HashMap<>();

    UUID owner() { return identity.id(); }

    record Client(String client_id, String client_secret) {}
    record Link(String calendar, String name, String refresh) {}
    record Access(String calendar, String token) {}
    record Tokens(String access_token, String refresh_token) {}

    GoogleConnection(ObjectMapper json, StudioIdentity identity,
            @Value("${studio.google.directory:${user.home}/.config/meu-studio}") String directory,
            @Value("${studio.google.redirect:https://localhost:8082/agenda/google/callback}") String redirect) {
        this.identity = identity;
        this.json = json;
        this.directory = Path.of(directory);
        this.redirect = redirect;
    }

    boolean ready() { return Files.isReadable(directory.resolve("google-client.json")); }

    private Client client() {
        try {
            var web = json.readTree(Files.readString(directory.resolve("google-client.json"))).path("web");
            var id = web.path("client_id").asString("");
            var secret = web.path("client_secret").asString("");
            if (!id.isBlank() && !secret.isBlank()) return new Client(id,secret);
        } catch (IOException | RuntimeException ignored) {
            // Never include credential file content in HTTP errors.
        }
        throw new GoogleAgenda.Falha(503,"Configure o cliente OAuth Web no servidor.");
    }

    String authorization(String state) {
        return UriComponentsBuilder.fromUriString("https://accounts.google.com/o/oauth2/v2/auth")
                .queryParam("client_id",client().client_id()).queryParam("redirect_uri",redirect)
                .queryParam("response_type","code").queryParam("access_type","offline")
                .queryParam("prompt","consent select_account").queryParam("state",state)
                .queryParam("scope","https://www.googleapis.com/auth/calendar.calendarlist.readonly https://www.googleapis.com/auth/calendar.events")
                .build().encode().toUriString();
    }

    Tokens exchange(String code) {
        var c = client();
        var form = new LinkedMultiValueMap<String,String>();
        form.add("client_id",c.client_id());
        form.add("client_secret",c.client_secret());
        form.add("code",code);
        form.add("redirect_uri",redirect);
        form.add("grant_type","authorization_code");
        var tokens = http.post().uri("https://oauth2.googleapis.com/token")
                .body(form).retrieve().body(Tokens.class);
        if (tokens == null || tokens.refresh_token()==null || tokens.access_token()==null)
            throw new GoogleAgenda.Falha(502,"Autorize o acesso continuado à agenda.");
        return tokens;
    }

    private Path file() { return directory.resolve("google-link-" + owner() + ".json"); }

    synchronized Link link() {
        if (Files.exists(file())) {
            try {
                return json.readValue(Files.readString(file()),Link.class);
            } catch (IOException | RuntimeException e) {
                throw new GoogleAgenda.Falha(503,"Falha ao ler a conexão salva.");
            }
        }
        return null;
    }

    synchronized void save(Link next) {
        try {
            if(next==null) Files.deleteIfExists(file());
            else {
                var tmp = Files.createTempFile(directory,"link-",".tmp",
                        PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")));
                try {
                    Files.writeString(tmp,json.writeValueAsString(next));
                    Files.move(tmp,file(),StandardCopyOption.ATOMIC_MOVE,StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(tmp);
                }
            }
            credentialsByUser.remove(owner());
        } catch(IOException e) {
            throw new GoogleAgenda.Falha(503,"Verifique as permissões do diretório OAuth.");
        }
    }

    synchronized Access access() {
        var link = link();
        if(link==null) throw new GoogleAgenda.Falha(409,"Conecte uma agenda antes de continuar.");
        var credentials=credentialsByUser.get(owner());
        if(credentials==null) {
            var c=client();
            credentials=UserCredentials.newBuilder().setClientId(c.client_id())
                    .setClientSecret(c.client_secret()).setRefreshToken(link.refresh()).build();
            credentialsByUser.put(owner(),credentials);
        }
        try {
            credentials.refreshIfExpired();
            return new Access(link.calendar(), credentials.getAccessToken().getTokenValue());
        } catch(IOException e) {
            throw new GoogleAgenda.Falha(503,"Não foi possível renovar o acesso. Reconecte o Google Agenda.");
        }
    }
}
