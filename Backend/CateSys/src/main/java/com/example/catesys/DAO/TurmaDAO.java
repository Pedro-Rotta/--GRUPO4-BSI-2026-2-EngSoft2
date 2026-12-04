package com.example.catesys.DAO;

import com.example.catesys.Control.Conexao;
import com.example.catesys.Model.Enums.Etapa;
import com.example.catesys.Model.Enums.StatusTurma;
import com.example.catesys.Model.Turma;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

// Não guarda a Conexao: cada método recebe a conexão que a Control abriu (via Model).
public class TurmaDAO {

    // CADASTRAR TURMA E VINCULAR CATEQUISTA
    public boolean gravar(Turma turma, Conexao conexao)
            throws SQLException {

        // EVITAR IDS DUPLICADOS
        try (var lock =
                     conexao.getConnection().createStatement()) {

            lock.execute(
                    "LOCK TABLE turma IN EXCLUSIVE MODE"
            );
        }

        String sql = """
                INSERT INTO turma (
                    turma_id,
                    etapa,
                    ano_oferta,
                    data_inicio,
                    data_fim,
                    vagas_totais,
                    vagas_disponiveis,
                    status,
                    sala_local_id,
                    horario_horario_id
                )
                SELECT
                    COALESCE(MAX(turma_id), 0) + 1,
                    ?, ?, ?, ?, ?, ?, ?, ?, ?
                FROM turma
                RETURNING turma_id
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            ps.setString(1, turma.getEtapa().name());
            ps.setString(2, turma.getAnoOferta());

            definirData(
                    ps,
                    3,
                    turma.getDataInicio()
            );

            definirData(
                    ps,
                    4,
                    turma.getDataFim()
            );

            ps.setInt(
                    5,
                    turma.getVagasTotais()
            );

            ps.setInt(
                    6,
                    turma.getVagasDisponiveis()
            );

            ps.setString(
                    7,
                    turma.getStatus().name()
            );

            ps.setInt(
                    8,
                    turma.getLocalId()
            );

            ps.setInt(
                    9,
                    turma.getHorarioId()
            );

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return false;
                }

                turma.setId(
                        rs.getInt("turma_id")
                );
            }
        }

        // VINCULAR CATEQUISTA
        String sqlVinculo = """
                INSERT INTO turma_catequista (
                    catequista_catequista_id,
                    turma_turma_id
                )
                VALUES (?, ?)
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sqlVinculo)) {

            ps.setInt(
                    1,
                    turma.getCatequistaId()
            );

            ps.setInt(
                    2,
                    turma.getId()
            );

            return ps.executeUpdate() == 1;
        }
    }

    // ALTERAR TURMA
    public boolean alterar(Turma turma, Conexao conexao)
            throws SQLException {

        String sql = """
                UPDATE turma
                SET etapa = ?,
                    ano_oferta = ?,
                    data_inicio = ?,
                    data_fim = ?,
                    vagas_totais = ?,
                    vagas_disponiveis = ?,
                    status = ?,
                    sala_local_id = ?,
                    horario_horario_id = ?
                WHERE turma_id = ?
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            ps.setString(
                    1,
                    turma.getEtapa().name()
            );

            ps.setString(
                    2,
                    turma.getAnoOferta()
            );

            definirData(
                    ps,
                    3,
                    turma.getDataInicio()
            );

            definirData(
                    ps,
                    4,
                    turma.getDataFim()
            );

            ps.setInt(
                    5,
                    turma.getVagasTotais()
            );

            ps.setInt(
                    6,
                    turma.getVagasDisponiveis()
            );

            ps.setString(
                    7,
                    turma.getStatus().name()
            );

            ps.setInt(
                    8,
                    turma.getLocalId()
            );

            ps.setInt(
                    9,
                    turma.getHorarioId()
            );

            ps.setInt(
                    10,
                    turma.getId()
            );

            return ps.executeUpdate() > 0;
        }
    }

    // VERIFICAR SE A TURMA POSSUI MATRICULA OU FREQUENCIA
    public boolean possuiHistorico(int turmaId, Conexao conexao)
            throws SQLException {

        String sql = """
                SELECT
                    EXISTS(
                        SELECT 1
                        FROM matricula
                        WHERE turma_id = ?
                    )
                    OR EXISTS(
                        SELECT 1
                        FROM frequencia
                        WHERE turma_turma_id = ?
                    )
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            ps.setInt(1, turmaId);
            ps.setInt(2, turmaId);

            try (ResultSet rs = ps.executeQuery()) {

                return rs.next() &&
                        rs.getBoolean(1);
            }
        }
    }

    // EXCLUIR TURMA
    public boolean excluir(int turmaId, Conexao conexao)
            throws SQLException {

        // BLOQUEAR A TURMA DURANTE A TRANSACAO
        String sqlBloqueio = """
                SELECT turma_id
                FROM turma
                WHERE turma_id = ?
                FOR UPDATE
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sqlBloqueio)) {

            ps.setInt(1, turmaId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next()) {
                    return false;
                }
            }
        }

        // NAO EXCLUIR TURMAS COM HISTORICO
        if (possuiHistorico(turmaId, conexao)) {
            return false;
        }

        // EXCLUIR VINCULOS COM CATEQUISTAS
        String sqlVinculos = """
                DELETE FROM turma_catequista
                WHERE turma_turma_id = ?
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sqlVinculos)) {

            ps.setInt(1, turmaId);
            ps.executeUpdate();
        }

        // EXCLUIR A TURMA
        String sqlExcluir = """
                DELETE FROM turma
                WHERE turma_id = ?
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sqlExcluir)) {

            ps.setInt(1, turmaId);

            return ps.executeUpdate() == 1;
        }
    }

    // BUSCAR TURMA POR ID
    public Turma buscarPorId(int id, Conexao conexao)
            throws SQLException {

        String sql = SELECT_TURMA +
                " WHERE t.turma_id = ?";

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            ps.setInt(1, id);

            try (ResultSet rs = ps.executeQuery()) {

                if (rs.next()) {
                    return lerTurma(rs);
                }
            }
        }

        return null;
    }

    // LISTAR TODAS AS TURMAS
    public List<Turma> buscarTodas(Conexao conexao)
            throws SQLException {

        String sql = SELECT_TURMA +
                " ORDER BY t.ano_oferta DESC, " +
                "t.etapa, t.turma_id";

        List<Turma> lista = new ArrayList<>();

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql);

             ResultSet rs = ps.executeQuery()) {

            while (rs.next()) {
                lista.add(lerTurma(rs));
            }
        }

        return lista;
    }

    // VERIFICAR CONFLITO DE LOCAL
    public boolean existeConflitoLocal(Turma turma, Conexao conexao)
            throws SQLException {

        String sql = "SELECT 1 " + SOBREPOSICAO +
                " AND t.sala_local_id = ? LIMIT 1";

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            preencherSobreposicao(ps, turma);

            ps.setInt(
                    5,
                    turma.getLocalId()
            );

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // VERIFICAR CONFLITO DE CATEQUISTA
    public boolean existeConflitoCatequista(
            Turma turma,
            Conexao conexao
    ) throws SQLException {

        String sql = "SELECT 1 " + SOBREPOSICAO + """
                 AND EXISTS (
                     SELECT 1
                     FROM turma_catequista tc
                     WHERE tc.turma_turma_id = t.turma_id
                       AND tc.catequista_catequista_id = ?
                 )
                 LIMIT 1
                """;

        try (PreparedStatement ps =
                     conexao.getConnection()
                             .prepareStatement(sql)) {

            preencherSobreposicao(ps, turma);

            ps.setInt(
                    5,
                    turma.getCatequistaId()
            );

            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    // CONSULTA BASE DAS TURMAS
    private static final String SELECT_TURMA = """
            SELECT
                t.*,
                (
                    SELECT MIN(
                        tc.catequista_catequista_id
                    )
                    FROM turma_catequista tc
                    WHERE tc.turma_turma_id = t.turma_id
                ) AS catequista_id
            FROM turma t
            """;

    // CONSULTA PARA VERIFICAR CONFLITOS
    private static final String SOBREPOSICAO = """
            FROM turma t

            JOIN horario th
              ON th.horario_id = t.horario_horario_id

            JOIN horario hn
              ON hn.horario_id = ?

            WHERE t.turma_id <> ?

              AND UPPER(t.status)
                  NOT IN ('ENCERRADA', 'CANCELADA')

              AND th.dia_semana = hn.dia_semana

              AND th.hora_inicio < hn.hora_fim
              AND hn.hora_inicio < th.hora_fim

              AND COALESCE(
                  t.data_inicio,
                  '-infinity'::date
              ) <= COALESCE(
                  CAST(? AS date),
                  'infinity'::date
              )

              AND COALESCE(
                  CAST(? AS date),
                  '-infinity'::date
              ) <= COALESCE(
                  t.data_fim,
                  'infinity'::date
              )
            """;

    // PREENCHER DADOS DE SOBREPOSICAO
    private void preencherSobreposicao(
            PreparedStatement ps,
            Turma turma
    ) throws SQLException {

        ps.setInt(
                1,
                turma.getHorarioId()
        );

        ps.setInt(
                2,
                turma.getId()
        );

        definirData(
                ps,
                3,
                turma.getDataFim()
        );

        definirData(
                ps,
                4,
                turma.getDataInicio()
        );
    }

    // MONTAR OBJETO TURMA A PARTIR DO BANCO
    private Turma lerTurma(ResultSet rs)
            throws SQLException {

        return new Turma(
                rs.getInt("turma_id"),

                lerEnum(
                        Etapa.class,
                        rs.getString("etapa")
                ),

                rs.getString("ano_oferta"),
                rs.getDate("data_inicio"),
                rs.getDate("data_fim"),
                rs.getInt("vagas_totais"),
                rs.getInt("vagas_disponiveis"),

                lerEnum(
                        StatusTurma.class,
                        rs.getString("status")
                ),

                rs.getInt("catequista_id"),
                rs.getInt("sala_local_id"),
                rs.getInt("horario_horario_id")
        );
    }

    // CONVERTER STRING PARA ENUM
    private <E extends Enum<E>> E lerEnum(
            Class<E> tipo,
            String valor
    ) {

        if (valor == null || valor.isBlank()) {
            return null;
        }

        try {

            return Enum.valueOf(
                    tipo,
                    valor.trim().toUpperCase()
            );

        } catch (IllegalArgumentException e) {

            return null;
        }
    }

    // DEFINIR DATA NO PREPAREDSTATEMENT
    private void definirData(
            PreparedStatement ps,
            int posicao,
            Date data
    ) throws SQLException {

        if (data != null) {

            ps.setDate(
                    posicao,
                    new java.sql.Date(
                            data.getTime()
                    )
            );

        } else {

            ps.setNull(
                    posicao,
                    Types.DATE
            );
        }
    }
}