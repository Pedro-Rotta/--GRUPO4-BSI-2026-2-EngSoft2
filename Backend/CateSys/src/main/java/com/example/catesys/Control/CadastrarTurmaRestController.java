package com.example.catesys.Control;

import com.example.catesys.Model.Enums.Etapa;
import com.example.catesys.Model.Enums.StatusTurma;
import com.example.catesys.Model.Turma;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Map;

/** Rota dedicada para compatibilizar o cadastro da F4 com a oferta do grupo. */
@RestController
@RequestMapping("/api/turmas")
public class CadastrarTurmaRestController {
    private final CadastrarTurmaControl control = new CadastrarTurmaControl();

    public record CadastroRequest(String etapa, String anoOferta, LocalDate dataInicio,
            LocalDate dataFim, Integer vagasTotais, Integer vagasDisponiveis,
            String status, Integer localId, Integer horarioId, Integer catequistaId) {}

    @PostMapping("/cadastro")
    public ResponseEntity<?> cadastrar(@RequestBody CadastroRequest dados) throws SQLException {
        if (dados == null || dados.etapa() == null || dados.anoOferta() == null
                || dados.dataInicio() == null || dados.dataFim() == null || dados.vagasTotais() == null
                || dados.status() == null || dados.localId() == null || dados.horarioId() == null
                || dados.catequistaId() == null)
            throw new IllegalArgumentException("Preencha todos os campos obrigatorios");
        Turma turma = new Turma(Etapa.valueOf(dados.etapa().trim().toUpperCase()),
                java.sql.Date.valueOf(dados.dataInicio()), java.sql.Date.valueOf(dados.dataFim()),
                dados.vagasTotais(), dados.catequistaId(), dados.localId(), dados.horarioId());
        turma.setAnoOferta(dados.anoOferta());
        turma.setStatus(StatusTurma.valueOf(dados.status().trim().toUpperCase()));
        turma.setVagasDisponiveis(dados.vagasDisponiveis() == null
                ? dados.vagasTotais() : dados.vagasDisponiveis());
        int id = control.cadastrar(turma);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("id", id));
    }

    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> invalido(IllegalArgumentException e) {
        return ResponseEntity.badRequest().body(Map.of("message", e.getMessage()));
    }

    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> erroBanco(SQLException e) {
        boolean conflito = "23505".equals(e.getSQLState()) || "23503".equals(e.getSQLState());
        return ResponseEntity.status(conflito ? HttpStatus.CONFLICT : HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("message", conflito ? "Conflito de registro no banco"
                        : "Erro ao cadastrar turma"));
    }
}
