
package com.example.catesys.Model;

import com.example.catesys.Control.Conexao;
import com.example.catesys.DAO.TurmaCatequistaDAO;

import java.sql.SQLException;
import java.util.List;

public class TurmaCatequista {

    private int catequistaId;
    private int turmaId;

    private transient TurmaCatequistaDAO dao;

    // CONSTRUTOR PADRAO
    public TurmaCatequista() {
    }

    // CONSTRUTOR PARA REPRESENTAR O VINCULO
    public TurmaCatequista(
            int catequistaId,
            int turmaId
    ) {
        this.catequistaId = catequistaId;
        this.turmaId = turmaId;
    }

    // CONSTRUTOR COM CONEXAO
    // A MODEL INSTANCIA A DAO
    public TurmaCatequista(Conexao conexao) {

        this.dao = new TurmaCatequistaDAO(conexao);
    }

    // CONSTRUTOR COM DADOS E CONEXAO
    public TurmaCatequista(
            int catequistaId,
            int turmaId,
            Conexao conexao
    ) {
        this.catequistaId = catequistaId;
        this.turmaId = turmaId;

        this.dao = new TurmaCatequistaDAO(conexao);
    }

    // COMPATIBILIDADE COM METODOS ANTIGOS
    private TurmaCatequistaDAO obterDAO(
            Conexao conexao
    ) {

        if (dao == null) {
            dao = new TurmaCatequistaDAO(conexao);
        }

        return dao;
    }

    // VALIDAR VINCULO
    public List<String> validar() {

        if (turmaId <= 0 || catequistaId <= 0) {
            return List.of(
                    "Turma e catequista sao obrigatorios"
            );
        }

        return List.of();
    }

    // CADASTRAR VINCULO
    public boolean gravar(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).gravar(this);
    }

    // VERIFICAR VINCULO EXISTENTE
    public boolean existe(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).existeVinculo(this);
    }

    // TROCAR CATEQUISTA
    public boolean trocarPor(
            int novoCatequistaId,
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).trocarCatequista(
                this,
                novoCatequistaId
        );
    }

    // CONSULTAR CATEQUISTAS DA TURMA
    public List<TurmaCatequista> buscarPorTurma(
            int turmaId,
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).buscarPorTurma(
                turmaId
        );
    }

    // VERIFICAR CONFLITO DE HORARIO
    public boolean possuiConflitoHorario(
            int novoCatequistaId,
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).possuiConflitoHorario(
                turmaId,
                novoCatequistaId
        );
    }

    // GETTERS E SETTERS
    public int getCatequistaId() {
        return catequistaId;
    }

    public void setCatequistaId(int catequistaId) {
        this.catequistaId = catequistaId;
    }

    public int getTurmaId() {
        return turmaId;
    }

    public void setTurmaId(int turmaId) {
        this.turmaId = turmaId;
    }
}
