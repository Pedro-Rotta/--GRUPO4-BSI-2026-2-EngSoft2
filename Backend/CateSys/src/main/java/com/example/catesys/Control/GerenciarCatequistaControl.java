
package com.example.catesys.Control;

import com.example.catesys.Model.Catequista;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.annotation.*;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;
import java.util.Map;

// RF_B3 - GERENCIAR CATEQUISTA
@RestController
@RequestMapping("/api/catequistas")
public class GerenciarCatequistaControl {

    // DADOS RECEBIDOS PELO FRONTEND
    public record CatequistaRequest(
            String nome,
            String cpf,
            String telefone,
            String email,
            Integer secretariaId,
            LocalDate dataInicio,
            LocalDate dataFim
    ) {}

    // DADOS DEVOLVIDOS AO FRONTEND
    public record CatequistaResponse(
            int id,
            String nome,
            String cpf,
            String telefone,
            String email,
            Integer secretariaId,
            LocalDate dataInicio,
            LocalDate dataFim
    ) {}

    // CADASTRAR CATEQUISTA
    @PostMapping
    public ResponseEntity<?> cadastrar(
            @RequestBody CatequistaRequest request
    ) throws SQLException {

        if (request == null) {
            throw new IllegalArgumentException(
                    "Dados obrigatorios"
            );
        }

        // CONTROL INSTANCIA A MODEL
        Catequista catequista = new Catequista(
                request.nome(),
                request.cpf(),
                request.telefone(),
                request.email(),
                request.secretariaId(),
                converter(request.dataInicio()),
                converter(request.dataFim())
        );

        List<String> erros = catequista.validar();

        if (!erros.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erros", erros));
        }

        // OBTER SINGLETON UMA VEZ
        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // VERIFICAR CPF DUPLICADO
                if (catequista.cpfDuplicado(conexao)) {
                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "Ja existe um catequista cadastrado com esse CPF"
                    );
                }

                // MODEL CHAMA SUA DAO
                boolean gravou = catequista.gravar(conexao);

                if (!gravou) {
                    throw new SQLException(
                            "Nao foi possivel cadastrar o catequista"
                    );
                }

                // CONTROL CONFIRMA A TRANSACAO
                conexao.commit();

                return ResponseEntity
                        .status(HttpStatus.CREATED)
                        .body(Map.of(
                                "mensagem",
                                "Catequista cadastrado com sucesso"
                        ));

            } catch (SQLException | RuntimeException e) {

                fazerRollback(conexao, e);
                throw e;
            }
        }
    }

    // ALTERAR CATEQUISTA
    @PutMapping("/{id}")
    public ResponseEntity<?> alterar(
            @PathVariable int id,
            @RequestBody CatequistaRequest request
    ) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID invalido"
            );
        }

        if (request == null) {
            throw new IllegalArgumentException(
                    "Dados obrigatorios"
            );
        }

        // CONTROL INSTANCIA A MODEL
        Catequista catequista = new Catequista(
                id,
                request.nome(),
                request.cpf(),
                request.telefone(),
                request.email(),
                request.secretariaId(),
                converter(request.dataInicio()),
                converter(request.dataFim())
        );

        List<String> erros = catequista.validar();

        if (!erros.isEmpty()) {
            return ResponseEntity.badRequest()
                    .body(Map.of("erros", erros));
        }

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // VERIFICAR CPF DUPLICADO
                if (catequista.cpfDuplicado(conexao)) {
                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "Ja existe um catequista cadastrado com esse CPF"
                    );
                }

                // ALTERAR NO BANCO
                boolean alterou = catequista.alterar(conexao);

                if (!alterou) {
                    return erro(
                            conexao,
                            HttpStatus.NOT_FOUND,
                            "Catequista nao encontrado"
                    );
                }

                conexao.commit();

                return ResponseEntity.ok(
                        Map.of(
                                "mensagem",
                                "Catequista alterado com sucesso"
                        )
                );

            } catch (SQLException | RuntimeException e) {

                fazerRollback(conexao, e);
                throw e;
            }
        }
    }

    // EXCLUIR CATEQUISTA
    @DeleteMapping("/{id}")
    public ResponseEntity<?> excluir(
            @PathVariable int id
    ) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID invalido"
            );
        }

        // CONTROL INSTANCIA A MODEL
        Catequista catequista = new Catequista(id);

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // IMPEDIR EXCLUSAO SE POSSUI TURMA
                if (catequista.possuiTurma(conexao)) {
                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "Catequista possui turma e nao pode ser excluido"
                    );
                }

                boolean excluiu = catequista.excluir(conexao);

                if (!excluiu) {
                    return erro(
                            conexao,
                            HttpStatus.NOT_FOUND,
                            "Catequista nao encontrado"
                    );
                }

                conexao.commit();

                return ResponseEntity.ok(
                        Map.of(
                                "mensagem",
                                "Catequista excluido com sucesso"
                        )
                );

            } catch (SQLException | RuntimeException e) {

                fazerRollback(conexao, e);
                throw e;
            }
        }
    }

    // CONSULTAR CATEQUISTA POR ID
    @GetMapping("/{id}")
    public ResponseEntity<?> buscarPorId(
            @PathVariable int id
    ) throws SQLException {

        if (id <= 0) {
            throw new IllegalArgumentException(
                    "ID invalido"
            );
        }

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // CONTROL INSTANCIA A MODEL COM CONEXAO
                Catequista model = new Catequista(conexao);

                Catequista encontrado = model.buscarPorId(
                        id,
                        conexao
                );

                if (encontrado == null) {
                    return ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(Map.of(
                                    "erros",
                                    List.of("Catequista nao encontrado")
                            ));
                }

                return ResponseEntity.ok(
                        converter(encontrado)
                );

            } finally {

                // ENCERRAR A TRANSACAO DE LEITURA
                conexao.rollback();
            }
        }
    }

    // CONSULTAR CATEQUISTAS POR NOME E CPF
    @GetMapping
    public List<CatequistaResponse> buscar(
            @RequestParam(required = false) String nome,
            @RequestParam(required = false) String cpf
    ) throws SQLException {

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // CONTROL INSTANCIA A MODEL COM CONEXAO
                Catequista model = new Catequista(conexao);

                List<Catequista> encontrados = model.buscar(
                        nome,
                        cpf,
                        conexao
                );

                return encontrados.stream()
                        .map(this::converter)
                        .toList();

            } finally {

                conexao.rollback();
            }
        }
    }

    // COMPATIBILIDADE COM A PESQUISA POR NOME
    @GetMapping("/nome")
    public List<CatequistaResponse> buscarPorNome(
            @RequestParam String nome
    ) throws SQLException {

        return buscar(nome, null);
    }

    // COMPATIBILIDADE COM A PESQUISA POR CPF
    @GetMapping("/cpf")
    public List<CatequistaResponse> buscarPorCpfParcial(
            @RequestParam String cpf
    ) throws SQLException {

        return buscar(null, cpf);
    }

    // TRATAR ERROS DO BANCO
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> erroBanco(
            SQLException e
    ) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "erros",
                        List.of("Erro ao acessar o banco de dados")
                ));
    }

    // TRATAR REQUISICOES INVALIDAS
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class
    })
    public ResponseEntity<?> requisicaoInvalida(
            Exception e
    ) {

        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "erros",
                        List.of(
                                "Requisicao invalida: verifique os campos enviados"
                        )
                ));
    }

    // RETORNAR ERRO E DESFAZER TRANSACAO
    private ResponseEntity<?> erro(
            Conexao conexao,
            HttpStatus status,
            String mensagem
    ) throws SQLException {

        conexao.rollback();

        return ResponseEntity
                .status(status)
                .body(Map.of(
                        "erros",
                        List.of(mensagem)
                ));
    }

    // PRESERVAR ERRO ORIGINAL CASO ROLLBACK FALHE
    private void fazerRollback(
            Conexao conexao,
            Exception erroOriginal
    ) {

        try {
            conexao.rollback();

        } catch (SQLException erroRollback) {
            erroOriginal.addSuppressed(erroRollback);
        }
    }

    // CONVERTER LOCALDATE PARA DATE
    private Date converter(LocalDate data) {

        return data == null
                ? null
                : java.sql.Date.valueOf(data);
    }

    // CONVERTER DATE PARA LOCALDATE
    private static LocalDate paraLocalDate(Date data) {

        return data == null
                ? null
                : new java.sql.Date(
                data.getTime()
        ).toLocalDate();
    }

    // CONVERTER MODEL PARA RESPONSE
    private CatequistaResponse converter(Catequista c) {

        return new CatequistaResponse(
                c.getId(),
                c.getNome(),
                c.getCpf(),
                c.getTelefone(),
                c.getEmail(),
                c.getSecretariaId(),
                paraLocalDate(c.getDataInicio()),
                paraLocalDate(c.getDataFim())
        );
    }
}