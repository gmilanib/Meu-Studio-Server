package com.example.meustudio.agenda;

import com.example.meustudio.shared.BusinessException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.*;
import java.time.*;
import java.util.*;
import org.springframework.http.*;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/agenda")
public class AgendaController {
    private final GoogleAgenda google;

    AgendaController(GoogleAgenda google) {
        this.google = google;
    }

    record Evento(String id, String titulo, LocalDateTime inicio, LocalDateTime fim,
                  boolean diaInteiro, boolean recorrente, String versao) {}
    record Semana(boolean configurada, List<Evento> eventos) {}
    record Pedido(@NotBlank @Size(max=300) String titulo, @NotNull LocalDateTime inicio,
                  @NotNull LocalDateTime fim, String versao, UUID chave) {
        void validar() {
            if (!fim.isAfter(inicio)) throw new BusinessException("O término deve ser posterior ao início.");
        }
    }

    @GetMapping
    Semana listar(@RequestParam LocalDate inicio) {
        if (!google.configurada()) return new Semana(false, List.of());
        return new Semana(true, google.listar(inicio));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    Evento criar(@Valid @RequestBody Pedido pedido) {
        pedido.validar();
        if (pedido.chave() == null) throw new BusinessException("Informe a chave do agendamento.");
        return google.salvar(null, pedido);
    }

    @PutMapping("/{id}")
    Evento editar(@PathVariable String id, @Valid @RequestBody Pedido pedido) {
        pedido.validar();
        return google.salvar(id, pedido);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    void excluir(@PathVariable String id, @RequestParam String versao) {
        google.excluir(id, versao);
    }

    @ExceptionHandler(GoogleAgenda.Falha.class)
    ResponseEntity<Map<String,String>> falha(GoogleAgenda.Falha ex) {
        return ResponseEntity.status(ex.status).body(Map.of("mensagem",ex.getMessage()));
    }
}
