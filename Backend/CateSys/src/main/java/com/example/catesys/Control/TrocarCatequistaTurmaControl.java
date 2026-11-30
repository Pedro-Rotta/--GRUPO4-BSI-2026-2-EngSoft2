
package com.example.catesys.Control;

import com.example.catesys.Model.Catequista;
import com.example.catesys.Model.Turma;
import com.example.catesys.Model.TurmaCatequista;

import java.sql.SQLException;

public class TrocarCatequistaTurmaControl {

    public boolean trocarCatequista(
            int turmaId,
            int catequistaAtualId,
            int novoCatequistaId
    ) throws SQLException {

        // VALIDAR IDS
        if (turmaId <= 0 ||
                catequistaAtualId <= 0 ||
                novoCatequistaId <= 0) {

            throw new IllegalArgumentException(
                    "IDs de turma e catequistas devem ser positivos"
            );
        }

        if (catequistaAtualId == novoCatequistaId) {
            throw new IllegalArgumentException(
                    "O novo catequista deve ser diferente do atual"
            );
        }

        // OBTER O SINGLETON UMA VEZ
        Conexao conexao = Conexao.getInstancia();

        synchronized (conexao) {

            try {

                // CONTROL INSTANCIA AS MODELS
                Turma modelTurma = new Turma();

                Catequista modelCatequista =
                        new Catequista();

                TurmaCatequista vinculoAtual =
                        new TurmaCatequista(
                                catequistaAtualId,
                                turmaId,
                                conexao
                        );

                // VERIFICAR TURMA
                Turma turma = modelTurma.buscarPorId(
                        turmaId,
                        conexao
                );

                if (turma == null) {
                    throw new IllegalArgumentException(
                            "Turma nao encontrada"
                    );
                }

                if (!turma.estaAtiva()) {
                    throw new IllegalArgumentException(
                            "Turma encerrada ou cancelada nao permite troca"
                    );
                }

                // VERIFICAR VINCULO ATUAL
                if (!vinculoAtual.existe(conexao)) {
                    throw new IllegalArgumentException(
                            "O catequista atual nao pertence a esta turma"
                    );
                }

                // VERIFICAR NOVO CATEQUISTA
                Catequista substituto =
                        modelCatequista.buscarPorId(
                                novoCatequistaId,
                                conexao
                        );

                if (substituto == null) {
                    throw new IllegalArgumentException(
                            "Novo catequista nao encontrado"
                    );
                }

                if (!substituto.estaAtivo()) {
                    throw new IllegalArgumentException(
                            "Novo catequista nao esta ativo"
                    );
                }

                // MODEL PARA CONSULTAR O NOVO VINCULO
                TurmaCatequista novoVinculo =
                        new TurmaCatequista(
                                novoCatequistaId,
                                turmaId,
                                conexao
                        );

                // IMPEDIR VINCULO DUPLICADO
                if (novoVinculo.existe(conexao)) {
                    throw new IllegalArgumentException(
                            "O novo catequista ja pertence a esta turma"
                    );
                }

                // VERIFICAR CONFLITO DE HORARIO
                if (vinculoAtual.possuiConflitoHorario(
                        novoCatequistaId,
                        conexao
                )) {

                    throw new IllegalArgumentException(
                            "O catequista possui conflito de horario com outra turma"
                    );
                }

                // EXECUTAR TROCA
                boolean alterou = vinculoAtual.trocarPor(
                        novoCatequistaId,
                        conexao
                );

                if (!alterou) {
                    throw new IllegalArgumentException(
                            "Vinculo do catequista atual nao encontrado"
                    );
                }

                // CONFIRMAR TRANSACAO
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
