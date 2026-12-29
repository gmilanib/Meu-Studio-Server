package com.example.meustudio.agenda;

import com.example.meustudio.auth.UserRepository;
import java.security.Principal;
import java.util.UUID;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.context.annotation.RequestScope;

@Component
@RequestScope
class StudioIdentity {
    private final UUID id;

    StudioIdentity(UserRepository users, HttpServletRequest request) {
        Principal principal = request.getUserPrincipal();
        this.id = users.findByUsername(principal.getName()).orElseThrow().getId();
    }

    UUID id() { return id; }
}
