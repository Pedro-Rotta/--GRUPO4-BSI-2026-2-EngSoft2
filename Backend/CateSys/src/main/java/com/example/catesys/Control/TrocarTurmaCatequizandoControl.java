package com.example.catesys.Control;

import com.example.catesys.Model.TrocaTurma;
import com.example.catesys.Model.Turma;

import java.sql.SQLException;
import java.util.List;
import java.util.Set;

public class TrocarTurmaCatequizandoControl {

    public record TurmaDisponivel(
            int id,
            String etapa,
            String anoOferta,
            int vagasDisponiveis
    ) {}

    public record SituacaoCatequizando(
            int matriculaId,
            int catequizandoId,
            int turmaAtualId,
            List<TurmaDisponivel> turmasDisponiveis
    ) {}

    // CONSULTAR MATRICULA E TURMAS DISPONIVEIS
    public SituacaoCatequizando consultar(int catequizandoId)
            throws SQLException {

        if (catequizandoId <= 0)
            throw new IllegalArgumentException(
                    "Catequizando inválido");

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {
            try {
                TrocaTurma model = new TrocaTurma();

                TrocaTurma.MatriculaAtiva matricula =
                        model.buscarMatriculaAtiva(catequizandoId, conexao);

                if (matricula == null)
                    throw new IllegalArgumentException(
                            "Catequizando sem matrícula ativa");

                Turma modelTurma = new Turma();

                Turma turmaAtual = modelTurma.buscarPorId(
                        matricula.turmaId(), conexao);

                if (turmaAtual == null)
                    throw new IllegalArgumentException(
                            "Turma atual não encontrada");

                Set<String> statusAtivos = Set.of(
                        "OFERTADA", "ABERTA", "EM_ANDAMENTO");

                List<TurmaDisponivel> turmas =
                        modelTurma.buscarTodas(conexao)
                                .stream()
                                .filter(t -> t.getId() != turmaAtual.getId())
                                .filter(t -> t.getEtapa() != null)
                                .filter(t -> t.getEtapa() == turmaAtual.getEtapa())
                                .filter(t -> t.getStatus() != null)
                                .filter(t -> statusAtivos.contains(t.getStatus().name()))
                                .filter(t -> t.getVagasDisponiveis() > 0)
                                .map(t -> new TurmaDisponivel(
                                        t.getId(),
                                        t.getEtapa().name(),
                                        t.getAnoOferta(),
                                        t.getVagasDisponiveis()
                                ))
                                .toList();

                return new SituacaoCatequizando(
                        matricula.id(),
                        catequizandoId,
                        turmaAtual.getId(),
                        turmas
                );

            } finally {
                conexao.rollback();
            }
        }
    }

    // REALIZAR TRANSFERENCIA
    public boolean trocarTurma(int catequizandoId,
                               int turmaAtualId,
                               int novaTurmaId)
            throws SQLException {

        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {
            try {
                TrocaTurma model = new TrocaTurma();

                model.transferir(
                        catequizandoId,
                        turmaAtualId,
                        novaTurmaId,
                        conexao
                );

                conexao.commit();

                return true;

            } catch (SQLException | RuntimeException e) {
                try {
                    conexao.rollback();
                } catch (SQLException erroRollback) {
                    e.addSuppressed(erroRollback);
                }

                throw e;
            }
        }
    }
}