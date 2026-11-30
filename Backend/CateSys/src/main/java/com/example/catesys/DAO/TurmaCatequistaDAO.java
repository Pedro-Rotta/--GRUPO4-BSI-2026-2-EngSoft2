package com.example.catesys.DAO;

import com.example.catesys.Control.Conexao;
import com.example.catesys.Model.TurmaCatequista;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

// Não implementa IDAO: o vínculo não tem id próprio nem CRUD completo (SOLID-I).
// Na oferta (RF_F5) o primeiro vínculo é gravado pelo TurmaDAO, junto com a turma.
public class TurmaCatequistaDAO {
    private final Conexao conexao;

    public TurmaCatequistaDAO(Conexao conexao) {
        this.conexao = conexao;
    }

    public List<TurmaCatequista> buscarPorTurma(int turmaId) throws SQLException {
        String sql = """
                SELECT catequista_catequista_id, turma_turma_id
                FROM turma_catequista
                WHERE turma_turma_id = ?
                ORDER BY catequista_catequista_id
                """;
        List<TurmaCatequista> lista = new ArrayList<>();
        try (PreparedStatement ps = conexao.getConnection().prepareStatement(sql)) {
            ps.setInt(1, turmaId);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next())
                    lista.add(new TurmaCatequista(rs.getInt("catequista_catequista_id"), rs.getInt("turma_turma_id")));
            }
        }
        return lista;
    }

    public boolean existeVinculo(TurmaCatequista vinculo) throws SQLException {
        String sql = "SELECT 1 FROM turma_catequista WHERE turma_turma_id = ? AND catequista_catequista_id = ?";
        try (PreparedStatement ps = conexao.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vinculo.getTurmaId());
            ps.setInt(2, vinculo.getCatequistaId());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

    public boolean gravar(TurmaCatequista vinculo) throws SQLException {
        String sql = "INSERT INTO turma_catequista (catequista_catequista_id, turma_turma_id) VALUES (?, ?)";
        try (PreparedStatement ps = conexao.getConnection().prepareStatement(sql)) {
            ps.setInt(1, vinculo.getCatequistaId());
            ps.setInt(2, vinculo.getTurmaId());
            return ps.executeUpdate() == 1;
        }
    }

    // Substitui somente o vínculo informado.
    public boolean trocarCatequista(TurmaCatequista vinculo, int novoCatequistaId) throws SQLException {
        String sql = """
                UPDATE turma_catequista SET catequista_catequista_id = ?
                WHERE turma_turma_id = ? AND catequista_catequista_id = ?
                """;
        try (PreparedStatement ps = conexao.getConnection().prepareStatement(sql)) {
            ps.setInt(1, novoCatequistaId);
            ps.setInt(2, vinculo.getTurmaId());
            ps.setInt(3, vinculo.getCatequistaId());
            return ps.executeUpdate() == 1;
        }
    }
    // F4 - encontra outro vínculo do substituto no mesmo dia/horário e período.
    // OFERTADA também ocupa agenda no fluxo do grupo; só ignoramos turmas
    // ENCERRADAS e CANCELADAS. Usa SQL parametrizado (PreparedStatement).
    public boolean possuiConflitoHorario(int turmaId, int novoCatequistaId) throws SQLException {
        String sql = """
                SELECT 1
                FROM turma t_alvo
                JOIN horario h_alvo ON h_alvo.horario_id = t_alvo.horario_horario_id
                JOIN turma_catequista tc ON tc.catequista_catequista_id = ?
                JOIN turma t_outra ON t_outra.turma_id = tc.turma_turma_id
                JOIN horario h_outra ON h_outra.horario_id = t_outra.horario_horario_id
                WHERE t_alvo.turma_id = ?
                  AND t_outra.turma_id <> t_alvo.turma_id
                  AND UPPER(t_outra.status) NOT IN ('ENCERRADA', 'CANCELADA')
                  AND UPPER(TRIM(h_outra.dia_semana)) = UPPER(TRIM(h_alvo.dia_semana))
                  AND h_alvo.hora_inicio < h_outra.hora_fim
                  AND h_outra.hora_inicio < h_alvo.hora_fim
                  AND COALESCE(t_outra.data_inicio, '-infinity'::date)
                      <= COALESCE(t_alvo.data_fim, 'infinity'::date)
                  AND COALESCE(t_alvo.data_inicio, '-infinity'::date)
                      <= COALESCE(t_outra.data_fim, 'infinity'::date)
                LIMIT 1
                """;
        try (PreparedStatement ps = conexao.getConnection().prepareStatement(sql)) {
            ps.setInt(1, novoCatequistaId);
            ps.setInt(2, turmaId);
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next();
            }
        }
    }

}
