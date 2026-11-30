package com.example.catesys.Control;

import com.example.catesys.Model.Catequista;
import com.example.catesys.Model.Enums.Etapa;
import com.example.catesys.Model.Enums.StatusTurma;
import com.example.catesys.Model.Horario;
import com.example.catesys.Model.Local;
import com.example.catesys.Model.Turma;
import com.example.catesys.Model.TurmaCatequista;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Objects;

// RF_B5 - GERENCIAR TURMA
@RestController
@RequestMapping("/api/turmas")
public class GerenciarTurmaControl {

    public record AlterarTurmaRequest(
            String etapa,
            LocalDate dataInicio,
            LocalDate dataFim,
            Integer vagas,
            String status,
            Integer catequistaId,
            Integer localId,
            Integer horarioId
    ) {}

    public record TurmaResumoResponse(
            int id,
            String etapa,
            String anoOferta,
            String status,
            String catequistas
    ) {}

    public record HorarioResponse(
            int id,
            String diaSemana,
            String horaInicio,
            String horaFim
    ) {}

    public record TurmaDetalheResponse(
            int id,
            String etapa,
            String anoOferta,
            LocalDate dataInicio,
            LocalDate dataFim,
            int vagasTotais,
            int vagasDisponiveis,
            int vagasOcupadas,
            String status,
            List<String> statusPossiveis,
            Integer catequistaId,
            String catequista,
            Integer localId,
            String local,
            Integer horarioId,
            HorarioResponse horario,
            List<Integer> catequistasIds
    ) {}

    // LISTAR TURMAS
    @GetMapping
    public synchronized List<TurmaResumoResponse> listar()
            throws SQLException {

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                List<TurmaResumoResponse> resposta =
                        new ArrayList<>();

                Turma modelTurma = new Turma();

                TurmaCatequista modelVinculo =
                        new TurmaCatequista();

                Catequista modelCatequista =
                        new Catequista();

                for (Turma turma : modelTurma.buscarTodas(conexao)) {

                    List<String> nomes = new ArrayList<>();

                    for (TurmaCatequista vinculo :
                            modelVinculo.buscarPorTurma(
                                    turma.getId(),
                                    conexao
                            )) {

                        Catequista catequista =
                                modelCatequista.buscarPorId(
                                        vinculo.getCatequistaId(),
                                        conexao
                                );

                        nomes.add(
                                catequista == null
                                        ? "ID " + vinculo.getCatequistaId()
                                        : catequista.getNome()
                        );
                    }

                    resposta.add(
                            new TurmaResumoResponse(
                                    turma.getId(),
                                    nome(turma.getEtapa()),
                                    turma.getAnoOferta(),
                                    nome(turma.getStatus()),
                                    nomes.isEmpty()
                                            ? "Sem catequista"
                                            : String.join(", ", nomes)
                            )
                    );
                }

                return resposta;

            } finally {

                conexao.rollback();
            }
        }
    }

    // BUSCAR TURMA POR ID
    @GetMapping("/{id}")
    public synchronized ResponseEntity<?> buscar(
            @PathVariable int id
    ) throws SQLException {

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                Turma turma = new Turma().buscarPorId(
                        id,
                        conexao
                );

                if (turma == null) {
                    return naoEncontrada();
                }

                Catequista catequista =
                        turma.getCatequistaId() > 0
                                ? new Catequista().buscarPorId(
                                turma.getCatequistaId(),
                                conexao
                        )
                                : null;

                Local local = new Local().buscarPorId(
                        turma.getLocalId(),
                        conexao
                );

                Horario horario = new Horario().buscarPorId(
                        turma.getHorarioId(),
                        conexao
                );

                List<Integer> catequistasIds =
                        new TurmaCatequista()
                                .buscarPorTurma(id, conexao)
                                .stream()
                                .map(TurmaCatequista::getCatequistaId)
                                .toList();

                return ResponseEntity.ok(
                        detalhe(
                                turma,
                                catequista,
                                local,
                                horario,
                                catequistasIds
                        )
                );

            } finally {

                conexao.rollback();
            }
        }
    }

    // CONSULTAR HORARIOS DISPONIVEIS
    @GetMapping("/{id}/horarios-disponiveis")
    public synchronized ResponseEntity<?> horariosDisponiveis(
            @PathVariable int id,
            @RequestParam int localId,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataInicio,
            @RequestParam
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE)
            LocalDate dataFim,
            @RequestParam(required = false)
            Integer catequistaId
    ) throws SQLException {

        if (!dataFim.isAfter(dataInicio)) {

            return ResponseEntity.badRequest()
                    .body(Map.of(
                            "erros",
                            List.of(
                                    "Data de término deve ser posterior à data de início"
                            )
                    ));
        }

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                Turma turma = new Turma().buscarPorId(
                        id,
                        conexao
                );

                if (turma == null) {
                    return naoEncontrada();
                }

                if (new Local().buscarPorId(
                        localId,
                        conexao
                ) == null) {

                    return ResponseEntity
                            .status(HttpStatus.NOT_FOUND)
                            .body(Map.of(
                                    "erros",
                                    List.of("Local não encontrado")
                            ));
                }

                turma.setDataInicio(converter(dataInicio));
                turma.setDataFim(converter(dataFim));

                turma.setCatequistaId(
                        catequistaId == null
                                ? 0
                                : catequistaId
                );

                List<HorarioResponse> horarios =
                        new Horario()
                                .buscarDisponiveis(
                                        localId,
                                        turma,
                                        conexao
                                )
                                .stream()
                                .map(GerenciarTurmaControl::converter)
                                .toList();

                return ResponseEntity.ok(horarios);

            } finally {

                conexao.rollback();
            }
        }
    }

    // ALTERAR TURMA
    @PutMapping("/{id}")
    public synchronized ResponseEntity<?> alterar(
            @PathVariable int id,
            @RequestBody AlterarTurmaRequest request
    ) throws SQLException {

        Etapa etapa = vazio(request.etapa())
                ? null
                : Etapa.valueOf(
                request.etapa()
                        .trim()
                        .toUpperCase()
        );

        StatusTurma status = vazio(request.status())
                ? null
                : StatusTurma.valueOf(
                request.status()
                        .trim()
                        .toUpperCase()
        );

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                Turma turma = new Turma().buscarPorId(
                        id,
                        conexao
                );

                if (turma == null) {

                    return erro(
                            conexao,
                            HttpStatus.NOT_FOUND,
                            "Turma não encontrada"
                    );
                }

                Date inicioAnterior = turma.getDataInicio();

                int catequistaAnterior =
                        turma.getCatequistaId();

                turma.alterarDados(
                        etapa,
                        converter(request.dataInicio()),
                        converter(request.dataFim()),
                        valor(request.vagas()),
                        status,
                        valor(request.catequistaId()),
                        valor(request.localId()),
                        valor(request.horarioId())
                );

                List<String> erros = turma.validar();

                if (!Objects.equals(
                        Turma.paraLocalDate(inicioAnterior),
                        Turma.paraLocalDate(turma.getDataInicio())
                ) && turma.comecaAntesDeHoje()) {

                    erros.add(
                            "A data de início não pode ser anterior à data atual"
                    );
                }

                if (!erros.isEmpty()) {

                    conexao.rollback();

                    return ResponseEntity
                            .badRequest()
                            .body(Map.of("erros", erros));
                }

                Catequista catequista =
                        new Catequista().buscarPorId(
                                turma.getCatequistaId(),
                                conexao
                        );

                Local local = new Local().buscarPorId(
                        turma.getLocalId(),
                        conexao
                );

                Horario horario = new Horario().buscarPorId(
                        turma.getHorarioId(),
                        conexao
                );

                if (catequista == null) {

                    return erro(
                            conexao,
                            HttpStatus.BAD_REQUEST,
                            "Catequista não encontrado"
                    );
                }

                if (local == null) {

                    return erro(
                            conexao,
                            HttpStatus.BAD_REQUEST,
                            "Local não encontrado"
                    );
                }

                if (horario == null) {

                    return erro(
                            conexao,
                            HttpStatus.BAD_REQUEST,
                            "Horário não encontrado"
                    );
                }

                boolean trocouCatequista =
                        catequista.getId() != catequistaAnterior;

                if (trocouCatequista && !catequista.estaAtivo()) {

                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "O catequista " +
                                    catequista.getNome() +
                                    " não está ativo"
                    );
                }

                // VALIDAR CAPACIDADE DO LOCAL
                if (!local.comporta(turma.getVagasTotais())) {

                    return erro(
                            conexao,
                            HttpStatus.BAD_REQUEST,
                            "Limite de vagas (" +
                                    turma.getVagasTotais() +
                                    ") maior que a capacidade do local \"" +
                                    local.getNome() +
                                    "\" (" +
                                    local.getCapacidade() +
                                    ")."
                    );
                }

                // VERIFICAR CONFLITOS
                if (turma.estaAtiva()) {

                    if (turma.existeConflitoLocal(conexao)) {

                        return erro(
                                conexao,
                                HttpStatus.CONFLICT,
                                "Local indisponível: \"" +
                                        local.getNome() +
                                        "\" já tem turma neste dia e horário no período informado."
                        );
                    }

                    if (turma.existeConflitoCatequista(conexao)) {

                        return erro(
                                conexao,
                                HttpStatus.CONFLICT,
                                "Conflito de horário: o catequista " +
                                        catequista.getNome() +
                                        " já tem turma neste dia e horário no período informado."
                        );
                    }
                }

                // SALVAR ALTERACOES
                turma.alterar(conexao);

                if (trocouCatequista) {

                    TurmaCatequista vinculo =
                            new TurmaCatequista(
                                    catequistaAnterior,
                                    id
                            );

                    boolean gravou =
                            catequistaAnterior > 0 &&
                                    vinculo.existe(conexao)
                                    ? vinculo.trocarPor(
                                    catequista.getId(),
                                    conexao
                            )
                                    : new TurmaCatequista(
                                    catequista.getId(),
                                    id
                            ).gravar(conexao);

                    if (!gravou) {

                        return erro(
                                conexao,
                                HttpStatus.CONFLICT,
                                "Não foi possível trocar o catequista da turma"
                        );
                    }
                }

                conexao.commit();

                return ResponseEntity.ok(
                        Map.of(
                                "mensagem",
                                "Turma alterada com sucesso",
                                "turma",
                                detalhe(
                                        turma,
                                        catequista,
                                        local,
                                        horario,
                                        new TurmaCatequista()
                                                .buscarPorTurma(id, conexao)
                                                .stream()
                                                .map(
                                                        TurmaCatequista::getCatequistaId
                                                )
                                                .toList()
                                )
                        )
                );

            } catch (SQLException | RuntimeException e) {

                conexao.rollback();
                throw e;
            }
        }
    }

    // EXCLUIR TURMA
    @DeleteMapping("/{id}")
    public ResponseEntity<?> excluir(
            @PathVariable int id
    ) throws SQLException {

        if (id <= 0) {

            return ResponseEntity
                    .badRequest()
                    .body(Map.of(
                            "erros",
                            List.of("ID da turma inválido")
                    ));
        }

        // SINGLETON OBTIDO UMA VEZ
        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // CONTROL INSTANCIA A MODEL
                Turma turma = new Turma().buscarPorId(
                        id,
                        conexao
                );

                if (turma == null) {

                    return erro(
                            conexao,
                            HttpStatus.NOT_FOUND,
                            "Turma não encontrada"
                    );
                }

                // NAO EXCLUIR TURMAS COM HISTORICO
                if (turma.possuiHistorico(conexao)) {

                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "Esta turma possui matrículas ou frequências e não pode ser excluída. " +
                                    "Considere alterar seu status para CANCELADA."
                    );
                }

                // MODEL CHAMA A DAO
                if (!turma.excluir(conexao)) {

                    return erro(
                            conexao,
                            HttpStatus.CONFLICT,
                            "Não foi possível excluir a turma; verifique os vínculos existentes."
                    );
                }

                // CONFIRMAR TRANSACAO
                conexao.commit();

                return ResponseEntity.ok(
                        Map.of(
                                "mensagem",
                                "Turma excluída com sucesso"
                        )
                );

            } catch (SQLException e) {

                try {
                    conexao.rollback();

                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }

                // VIOLACAO DE CHAVE ESTRANGEIRA
                if ("23503".equals(e.getSQLState())) {

                    return ResponseEntity
                            .status(HttpStatus.CONFLICT)
                            .body(Map.of(
                                    "erros",
                                    List.of(
                                            "Esta turma está vinculada a outros registros e não pode ser excluída."
                                    )
                            ));
                }

                throw e;

            } catch (RuntimeException e) {

                try {
                    conexao.rollback();

                } catch (SQLException rollback) {
                    e.addSuppressed(rollback);
                }

                throw e;
            }
        }
    }

    // TRATAR ERRO DO BANCO
    @ExceptionHandler(SQLException.class)
    public ResponseEntity<?> erroBanco(
            SQLException e
    ) {

        return ResponseEntity
                .status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(Map.of(
                        "erros",
                        List.of(
                                "Erro ao acessar o banco de dados"
                        )
                ));
    }

    // TRATAR REQUISICOES INVALIDAS
    @ExceptionHandler({
            HttpMessageNotReadableException.class,
            IllegalArgumentException.class,
            MissingServletRequestParameterException.class,
            MethodArgumentTypeMismatchException.class
    })
    public ResponseEntity<?> requisicaoInvalida(
            Exception e
    ) {

        return ResponseEntity
                .badRequest()
                .body(Map.of(
                        "erros",
                        List.of(
                                "Requisição inválida: verifique os campos enviados"
                        )
                ));
    }

    // CONVERTER TURMA PARA RESPOSTA DETALHADA
    private static TurmaDetalheResponse detalhe(
            Turma t,
            Catequista c,
            Local l,
            Horario h,
            List<Integer> catequistasIds
    ) {

        return new TurmaDetalheResponse(
                t.getId(),
                nome(t.getEtapa()),
                t.getAnoOferta(),
                Turma.paraLocalDate(t.getDataInicio()),
                Turma.paraLocalDate(t.getDataFim()),
                t.getVagasTotais(),
                t.getVagasDisponiveis(),
                t.vagasOcupadas(),
                nome(t.getStatus()),
                Arrays.stream(StatusTurma.values())
                        .map(Enum::name)
                        .toList(),
                c == null ? null : c.getId(),
                c == null ? null : c.getNome(),
                l == null ? null : l.getId(),
                l == null ? null : l.getNome(),
                h == null ? null : h.getId(),
                h == null ? null : converter(h),
                catequistasIds
        );
    }

    // CONVERTER HORARIO
    private static HorarioResponse converter(
            Horario h
    ) {

        return new HorarioResponse(
                h.getId(),
                nome(h.getDiaSemana()),
                h.getHoraInicio() == null
                        ? null
                        : h.getHoraInicio()
                        .toLocalTime()
                        .toString(),
                h.getHoraFim() == null
                        ? null
                        : h.getHoraFim()
                        .toLocalTime()
                        .toString()
        );
    }

    // TURMA NAO ENCONTRADA
    private ResponseEntity<?> naoEncontrada() {

        return ResponseEntity
                .status(HttpStatus.NOT_FOUND)
                .body(Map.of(
                        "erros",
                        List.of("Turma não encontrada")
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

    // OBTER NOME DE ENUM
    private static String nome(Enum<?> valor) {

        return valor == null
                ? null
                : valor.name();
    }

    // VERIFICAR STRING VAZIA
    private static boolean vazio(String valor) {

        return valor == null || valor.isBlank();
    }

    // CONVERTER INTEGER
    private static int valor(Integer numero) {

        return numero == null
                ? 0
                : numero;
    }

    // CONVERTER LOCALDATE PARA DATE
    private static Date converter(LocalDate data) {

        return data == null
                ? null
                : java.sql.Date.valueOf(data);
    }
}