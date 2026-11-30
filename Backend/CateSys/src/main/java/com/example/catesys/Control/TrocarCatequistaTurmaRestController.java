package com.example.catesys.Control;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.sql.SQLException;
import java.util.Map;

@RestController
@RequestMapping("/api/turmas")
public class TrocarCatequistaTurmaRestController {
    private final TrocarCatequistaTurmaControl control = new TrocarCatequistaTurmaControl();

    public record TrocaCatequistaRequest(Integer catequistaAtualId, Integer novoCatequistaId) {}

    @PutMapping("/{id}/catequista")
    public ResponseEntity<?> trocar(@PathVariable int id, @RequestBody TrocaCatequistaRequest dados)
            throws SQLException {
        if (dados == null || dados.catequistaAtualId() == null || dados.novoCatequistaId() == null)
            throw new IllegalArgumentException("Informe os catequistas atual e novo");
        control.trocarCatequista(id, dados.catequistaAtualId(), dados.novoCatequistaId());
        return ResponseEntity.ok(Map.of("message", "Catequista substituido com sucesso"));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> erroValidacao(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> erroSql(SQLException e) {
        HttpStatus status = "23505".equals(e.getSQLState()) || "23503".equals(e.getSQLState())
                ? HttpStatus.CONFLICT : HttpStatus.INTERNAL_SERVER_ERROR;
        return ResponseEntity.status(status).body(Map.of(
                "message", status == HttpStatus.CONFLICT
                        ? "Conflito de vinculo ou referencia no banco"
                        : "Erro ao acessar o banco de dados"));
    }
}
