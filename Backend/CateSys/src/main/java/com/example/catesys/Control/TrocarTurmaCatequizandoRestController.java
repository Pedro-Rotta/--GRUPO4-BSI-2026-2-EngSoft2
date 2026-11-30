package com.example.catesys.Control;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/trocas-turma")
public class TrocarTurmaCatequizandoRestController {

    private final TrocarTurmaCatequizandoControl control =
            new TrocarTurmaCatequizandoControl();

    public record TrocaTurmaRequest(
            int turmaAtualId,
            int novaTurmaId
    ) {}

    // CONSULTAR MATRICULA E TURMAS DISPONIVEIS
    @GetMapping("/catequizandos/{id}")
    public ResponseEntity<?> consultar(@PathVariable int id)
            throws SQLException {

        return ResponseEntity.ok(control.consultar(id));
    }

    // TROCAR TURMA DO CATEQUIZANDO
    @PutMapping("/catequizandos/{id}")
    public ResponseEntity<?> trocarTurma(
            @PathVariable int id,
            @RequestBody TrocaTurmaRequest request)
            throws SQLException {

        if (request == null)
            throw new IllegalArgumentException(
                    "Dados da transferência obrigatórios");

        control.trocarTurma(
                id,
                request.turmaAtualId(),
                request.novaTurmaId()
        );

        return ResponseEntity.ok(Map.of(
                "mensagem",
                "Troca de turma realizada com sucesso"
        ));
    }

    // TRATAR ERROS DE VALIDACAO
    @ExceptionHandler(IllegalArgumentException.class)
    public ResponseEntity<?> erroValidacao(
            IllegalArgumentException e) {

        return ResponseEntity.badRequest().body(
                Map.of("erros", List.of(e.getMessage()))
        );
    }

    // TRATAR ERROS DO BANCO
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> erroBanco(SQLException e) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of("erros", List.of(
                        "Não foi possível concluir a operação no banco de dados"
                )));
    }
}