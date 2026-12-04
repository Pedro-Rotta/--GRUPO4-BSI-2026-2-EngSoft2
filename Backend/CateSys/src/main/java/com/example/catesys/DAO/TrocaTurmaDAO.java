package com.example.catesys.DAO;

import com.example.catesys.Control.Conexao;
import com.example.catesys.Model.TrocaTurma.DadosTurma;
import com.example.catesys.Model.TrocaTurma.MatriculaAtiva;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

// Não guarda a Conexao: cada método recebe a conexão que a Control abriu (via Model).
public class TrocaTurmaDAO {

    public MatriculaAtiva buscarMatriculaAtiva(
            int catequizandoId, boolean bloquear, Conexao conexao) throws SQLException {

        String sql = """
                SELECT matricula_id, catequizando_id, turma_id
                FROM matricula
                WHERE catequizando_id = ?
                  AND UPPER(status) = 'ATIVA'
                """;

        if (bloquear)
            sql += " FOR UPDATE";

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, catequizandoId);

            try (ResultSet rs = ps.executeQuery()) {

                if (!rs.next())
                    return null;

                MatriculaAtiva matricula = new MatriculaAtiva(
                        rs.getInt("matricula_id"),
                        rs.getInt("catequizando_id"),
                        rs.getInt("turma_id")
                );

                if (rs.next())
                    throw new SQLException(
                            "Catequizando possui mais de uma matrícula ativa");

                return matricula;
            }
        }
    }

    public Map<Integer, DadosTurma> bloquearTurmas(
            int turmaAtualId, int novaTurmaId, Conexao conexao) throws SQLException {

        String sql = """
                SELECT turma_id, etapa, status,
                       vagas_disponiveis, vagas_totais
                FROM turma
                WHERE turma_id IN (?, ?)
                ORDER BY turma_id
                FOR UPDATE
                """;

        Map<Integer, DadosTurma> turmas = new HashMap<>();

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, turmaAtualId);
            ps.setInt(2, novaTurmaId);

            try (ResultSet rs = ps.executeQuery()) {

                while (rs.next()) {

                    DadosTurma turma = new DadosTurma(
                            rs.getInt("turma_id"),
                            rs.getString("etapa"),
                            rs.getString("status"),
                            rs.getInt("vagas_disponiveis"),
                            rs.getInt("vagas_totais")
                    );

                    turmas.put(turma.id(), turma);
                }
            }
        }

        return turmas;
    }

    public boolean alterarMatricula(MatriculaAtiva matricula,
                                    int novaTurmaId, Conexao conexao) throws SQLException {

        String sql = """
                UPDATE matricula
                SET turma_id = ?
                WHERE matricula_id = ?
                  AND catequizando_id = ?
                  AND turma_id = ?
                  AND UPPER(status) = 'ATIVA'
                """;

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, novaTurmaId);
            ps.setInt(2, matricula.id());
            ps.setInt(3, matricula.catequizandoId());
            ps.setInt(4, matricula.turmaId());

            return ps.executeUpdate() == 1;
        }
    }

    public boolean liberarVaga(int turmaId, Conexao conexao) throws SQLException {

        String sql = """
                UPDATE turma
                SET vagas_disponiveis = vagas_disponiveis + 1
                WHERE turma_id = ?
                  AND vagas_disponiveis >= 0
                  AND vagas_disponiveis < vagas_totais
                """;

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, turmaId);

            return ps.executeUpdate() == 1;
        }
    }

    public boolean ocuparVaga(int turmaId, Conexao conexao) throws SQLException {

        String sql = """
                UPDATE turma
                SET vagas_disponiveis = vagas_disponiveis - 1
                WHERE turma_id = ?
                  AND vagas_disponiveis > 0
                  AND vagas_disponiveis <= vagas_totais
                """;

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, turmaId);

            return ps.executeUpdate() == 1;
        }
    }

    public boolean registrarHistorico(MatriculaAtiva matricula,
                                      int novaTurmaId, Conexao conexao) throws SQLException {

        String sql = """
                INSERT INTO historico_troca_turma (
                    matricula_id,
                    turma_origem_id,
                    turma_destino_id,
                    data_troca
                )
                VALUES (?, ?, ?, CURRENT_TIMESTAMP)
                """;

        try (PreparedStatement ps =
                     conexao.getConnection().prepareStatement(sql)) {

            ps.setInt(1, matricula.id());
            ps.setInt(2, matricula.turmaId());
            ps.setInt(3, novaTurmaId);

            return ps.executeUpdate() == 1;
        }
    }
}