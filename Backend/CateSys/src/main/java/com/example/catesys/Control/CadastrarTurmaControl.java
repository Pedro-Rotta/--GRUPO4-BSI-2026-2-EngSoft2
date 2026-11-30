package com.example.catesys.Control;

import com.example.catesys.Model.Catequista;
import com.example.catesys.Model.Horario;
import com.example.catesys.Model.Local;
import com.example.catesys.Model.Turma;
import java.sql.SQLException;
import java.util.List;

/** A Control coordena validações e transação; Model instancia o DAO. */
public class CadastrarTurmaControl {
    public int cadastrar(Turma turma) throws SQLException {
        if (turma == null)
            throw new IllegalArgumentException("Dados da turma obrigatorios");
        List<String> erros = turma.validar();
        if (!erros.isEmpty())
            throw new IllegalArgumentException(String.join("; ", erros));
        if (turma.getVagasTotais() != turma.getVagasDisponiveis())
            throw new IllegalArgumentException("Turma nova deve ter todas as vagas disponiveis");
        if (!turma.getAnoOferta().matches("\\d{4}"))
            throw new IllegalArgumentException("Ano de oferta invalido");
        if (turma.getDataInicio() != null &&
                !turma.getAnoOferta().equals(String.valueOf(Turma.paraLocalDate(turma.getDataInicio()).getYear())))
            throw new IllegalArgumentException("Ano de oferta deve corresponder a data de inicio");

        Conexao conexao = Conexao.getInstancia();
        synchronized (conexao) {
            try {
                Catequista catequista = new Catequista().buscarPorId(turma.getCatequistaId(), conexao);
                if (catequista == null)
                    throw new IllegalArgumentException("Catequista nao encontrado");
                if (!catequista.estaAtivo())
                    throw new IllegalArgumentException("Catequista nao esta ativo");
                Local sala = new Local().buscarPorId(turma.getLocalId(), conexao);
                if (sala == null)
                    throw new IllegalArgumentException("Sala nao encontrada");
                if (!sala.comporta(turma.getVagasTotais()))
                    throw new IllegalArgumentException("Vagas maiores que a capacidade da sala");
                Horario horario = new Horario().buscarPorId(turma.getHorarioId(), conexao);
                if (horario == null)
                    throw new IllegalArgumentException("Horario nao encontrado");
                if (turma.existeConflitoLocal(conexao))
                    throw new IllegalArgumentException("Sala ocupada nesse horario e periodo");
                if (turma.existeConflitoCatequista(conexao))
                    throw new IllegalArgumentException("Catequista com conflito de horario");
                if (!turma.gravar(conexao))
                    throw new SQLException("Nao foi possivel gravar a turma e o vinculo");
                conexao.commit();
                return turma.getId();
            } catch (SQLException | RuntimeException e) {
                try { conexao.rollback(); }
                catch (SQLException erroRollback) { e.addSuppressed(erroRollback); }
                throw e;
            }
        }
    }
}
