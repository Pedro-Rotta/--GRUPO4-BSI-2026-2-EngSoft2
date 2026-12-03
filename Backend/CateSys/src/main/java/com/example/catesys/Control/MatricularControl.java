package com.example.catesys.Control;

import com.example.catesys.Model.Matricula;
import com.example.catesys.Model.Secretaria;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.sql.SQLException;
import java.text.SimpleDateFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// Caso de uso: matricular catequizando.
// O Spring cria uma única instância desta classe, então ela já funciona como Singleton.
@RestController
@RequestMapping("/api/matriculas")
public class MatricularControl {

    // Catequizandos que ainda podem ser matriculados
    @GetMapping("/catequizandos-disponiveis")
    public synchronized ResponseEntity<?> catequizandosDisponiveis() throws SQLException {
        Conexao conexao = Conexao.getInstancia();                           // a Control abre a conexão
        Matricula model = new Matricula(conexao);           // a Control instancia a Model
        try {
            return ResponseEntity.ok(model.listarCatequizandosSemMatriculaAtiva());
        } finally {
            conexao.rollback();   // só leitura: encerra a transação
        }
    }

    // Turmas que ainda têm vaga
    @GetMapping("/turmas-com-vaga")
    public synchronized ResponseEntity<?> turmasComVaga() throws SQLException {
        Conexao conexao = Conexao.getInstancia();
        Matricula model = new Matricula(conexao);
        try {
            return ResponseEntity.ok(model.listarTurmasComVaga());
        } finally {
            conexao.rollback();
        }
    }

    // Recebe {"catequizandoId": 29, "turmaId": 17}. Devolve 201 se matriculou ou 400 com os erros por campo.
    @PostMapping
    // O login vem do token JWT (e-mail da secretária logada), lido pelo SecurityFilter.
    public synchronized ResponseEntity<?> matricular(@RequestBody Map<String, Object> dados,
                                                     @AuthenticationPrincipal String login) throws SQLException {
        Conexao conexao = Conexao.getInstancia();
        Matricula model = new Matricula(conexao);
        try {
            // A matrícula fica registrada em nome da secretária logada
            Secretaria secretaria = new Secretaria().buscarPorLogin(login, conexao);
            if (secretaria == null) {
                conexao.rollback();
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                        .body(Map.of("erros", List.of("Secretária logada não encontrada. Entre novamente.")));
            }

            Map<String, String> erros = model.matricular(
                    inteiro(dados.get("catequizandoId")), inteiro(dados.get("turmaId")), secretaria.getId());
            if (!erros.isEmpty()) {
                conexao.rollback();
                return ResponseEntity.badRequest().body(Map.of("erros", erros));
            }
            conexao.commit();
        } catch (SQLException | RuntimeException e) {
            conexao.rollback();
            throw e;
        }

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("mensagem", "Matrícula realizada com sucesso");
        resposta.put("matriculaId", model.getId());
        resposta.put("catequizandoId", model.getCatequizandoId());
        resposta.put("turmaId", model.getTurmaId());
        resposta.put("dataMatricula", new SimpleDateFormat("yyyy-MM-dd").format(model.getDataMatricula()));
        return ResponseEntity.status(HttpStatus.CREATED).body(resposta);
    }

    // O JSON pode mandar o id como número (29) ou como texto ("29"). Se não der para ler, vira 0.
    private int inteiro(Object valor) {
        if (valor instanceof Number n) {
            return n.intValue();
        }
        try {
            return Integer.parseInt(String.valueOf(valor).trim());
        } catch (NumberFormatException e) {
            return 0;
        }
    }
}