package com.example.catesys.Model;

import com.example.catesys.Control.Conexao;
import com.example.catesys.DAO.TrocaTurmaDAO;

import java.sql.SQLException;
import java.util.Map;

public class TrocaTurma {

    public record MatriculaAtiva(
            int id,
            int catequizandoId,
            int turmaId
    ) {}

    public record DadosTurma(
            int id,
            String etapa,
            String status,
            int vagasDisponiveis,
            int vagasTotais
    ) {}

    // A Model instancia o DAO; a Conexao vem da Control.
    public MatriculaAtiva buscarMatriculaAtiva(int catequizandoId, Conexao conexao)
            throws SQLException {

        TrocaTurmaDAO dao = new TrocaTurmaDAO();
        return dao.buscarMatriculaAtiva(catequizandoId, false, conexao);
    }

    public void transferir(int catequizandoId, int turmaAtualId,
                           int novaTurmaId, Conexao conexao) throws SQLException {

        if (catequizandoId <= 0 || turmaAtualId <= 0 || novaTurmaId <= 0)
            throw new IllegalArgumentException("Dados inválidos");

        if (turmaAtualId == novaTurmaId)
            throw new IllegalArgumentException(
                    "A nova turma deve ser diferente da atual");

        TrocaTurmaDAO dao = new TrocaTurmaDAO();

        MatriculaAtiva matricula =
                dao.buscarMatriculaAtiva(catequizandoId, true, conexao);

        if (matricula == null)
            throw new IllegalArgumentException(
                    "Catequizando sem matrícula ativa");

        if (matricula.turmaId() != turmaAtualId)
            throw new IllegalArgumentException(
                    "A turma atual do catequizando foi alterada");

        Map<Integer, DadosTurma> turmas =
                dao.bloquearTurmas(turmaAtualId, novaTurmaId, conexao);

        DadosTurma origem = turmas.get(turmaAtualId);
        DadosTurma destino = turmas.get(novaTurmaId);

        if (origem == null)
            throw new IllegalArgumentException("Turma atual não encontrada");

        if (destino == null)
            throw new IllegalArgumentException("Nova turma não encontrada");

        if (!turmaAtiva(destino.status()))
            throw new IllegalArgumentException("A nova turma não está ativa");

        if (origem.etapa() == null ||
                !origem.etapa().equalsIgnoreCase(destino.etapa()))
            throw new IllegalArgumentException(
                    "A nova turma deve pertencer à mesma etapa");

        if (destino.vagasDisponiveis() <= 0)
            throw new IllegalArgumentException(
                    "A nova turma não possui vagas disponíveis");

        if (origem.vagasDisponiveis() >= origem.vagasTotais())
            throw new IllegalArgumentException(
                    "Quantidade de vagas da turma atual inconsistente");

        if (!dao.ocuparVaga(novaTurmaId, conexao))
            throw new SQLException("Não foi possível ocupar a nova vaga");

        if (!dao.alterarMatricula(matricula, novaTurmaId, conexao))
            throw new SQLException("Não foi possível transferir a matrícula");

        if (!dao.liberarVaga(turmaAtualId, conexao))
            throw new SQLException("Não foi possível liberar a vaga anterior");

        if (!dao.registrarHistorico(matricula, novaTurmaId, conexao))
            throw new SQLException("Não foi possível registrar a transferência");
    }

    private boolean turmaAtiva(String status) {

        if (status == null)
            return false;

        return status.equalsIgnoreCase("OFERTADA")
                || status.equalsIgnoreCase("ABERTA")
                || status.equalsIgnoreCase("EM_ANDAMENTO");
    }
}