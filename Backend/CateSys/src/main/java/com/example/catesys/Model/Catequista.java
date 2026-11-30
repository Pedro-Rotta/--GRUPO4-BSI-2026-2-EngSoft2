
package com.example.catesys.Model;

import com.example.catesys.Control.Conexao;
import com.example.catesys.DAO.CatequistaDAO;

import java.sql.SQLException;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;

public class Catequista {

    private static final String REGEX_EMAIL =
            "^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$";

    private int id;
    private String nome;
    private String cpf;
    private String telefone;
    private String email;
    private Integer secretariaId;
    private Date dataInicio;
    private Date dataFim;
    private String senha;

    // A MODEL INSTANCIA E REUTILIZA SUA DAO
    private transient CatequistaDAO dao;
    private transient Conexao conexaoDaDAO;

    // CONSTRUTOR VAZIO
    public Catequista() {
    }

    // CONSTRUTOR COM CONEXAO
    public Catequista(Conexao conexao) {
        obterDAO(conexao);
    }

    // CONSTRUTOR PARA CADASTRO
    public Catequista(
            String nome,
            String cpf,
            String telefone,
            String email,
            Integer secretariaId,
            Date dataInicio,
            Date dataFim
    ) {
        setNome(nome);
        setCpf(cpf);
        setTelefone(telefone);
        setEmail(email);

        this.secretariaId = secretariaId;
        this.dataInicio = dataInicio;
        this.dataFim = dataFim;
    }

    // CONSTRUTOR PARA ALTERACAO E CONSULTA
    public Catequista(
            int id,
            String nome,
            String cpf,
            String telefone,
            String email,
            Integer secretariaId,
            Date dataInicio,
            Date dataFim
    ) {
        this(
                nome,
                cpf,
                telefone,
                email,
                secretariaId,
                dataInicio,
                dataFim
        );

        this.id = id;
    }

    // CONSTRUTOR PARA EXCLUSAO
    public Catequista(int id) {
        this.id = id;
    }

    // OBTER A DAO DA MODEL
    private CatequistaDAO obterDAO(Conexao conexao) {

        if (conexao == null) {
            throw new IllegalArgumentException(
                    "Conexao obrigatoria"
            );
        }

        if (dao == null || conexaoDaDAO != conexao) {

            dao = new CatequistaDAO(conexao);
            conexaoDaDAO = conexao;
        }

        return dao;
    }

    // VALIDAR DADOS
    public List<String> validar() {
        List<String> erros = new ArrayList<>();

        if (vazio(nome)) {
            erros.add("Nome é obrigatório");
        } else if (nome.length() > 100) {
            erros.add("Nome deve ter no máximo 100 caracteres");
        }

        if (vazio(cpf)) {
            erros.add("CPF é obrigatório");
        } else if (!cpfValido(cpf)) {
            erros.add("CPF inválido");
        }

        if (vazio(telefone)) {
            erros.add("Telefone é obrigatório");
        } else if (!telefone.matches("\\d{10,11}")) {
            erros.add("Telefone inválido");
        }

        if (vazio(email)) {
            erros.add("E-mail é obrigatório");
        } else if (!email.matches(REGEX_EMAIL)) {
            erros.add("E-mail inválido");
        }

        if (dataInicio == null) {
            erros.add("Data de início é obrigatória");
        }

        if (dataInicio != null && dataFim != null
                && dataFim.before(dataInicio)) {
            erros.add("Data de término não pode ser anterior à data de início");
        }

        if (secretariaId != null && secretariaId <= 0) {
            erros.add("Secretaria inválida");
        }

        return erros;
    }

    // VERIFICAR SE O CATEQUISTA ESTA ATIVO
    public boolean estaAtivo() {

        return dataFim == null ||
                !new java.sql.Date(dataFim.getTime())
                        .toLocalDate()
                        .isBefore(java.time.LocalDate.now());
    }

    // CADASTRAR
    public boolean gravar(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).gravar(this);
    }

    // ALTERAR
    public boolean alterar(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).alterar(this);
    }

    // EXCLUIR
    public boolean excluir(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).excluir(id);
    }

    // BUSCAR POR ID
    public Catequista buscarPorId(
            int id,
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).buscarPorId(id);
    }

    // BUSCAR TODOS
    public List<Catequista> buscarTodos(
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).buscarTodos();
    }

    // BUSCAR POR NOME E CPF
    public List<Catequista> buscar(
            String filtroNome,
            String filtroCpf,
            Conexao conexao
    ) throws SQLException {

        return obterDAO(conexao).buscar(
                filtroNome,
                filtroCpf
        );
    }

    // VERIFICAR CPF DUPLICADO
    public boolean cpfDuplicado(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).existeCpf(
                cpf,
                id
        );
    }

    // VERIFICAR SE POSSUI TURMA
    public boolean possuiTurma(Conexao conexao)
            throws SQLException {

        return obterDAO(conexao).possuiTurma(id);
    }

    // VERIFICAR CAMPO VAZIO
    private static boolean vazio(String valor) {

        return valor == null || valor.isBlank();
    }

    // VALIDAR CPF
    private static boolean cpfValido(String cpf) {

        if (!cpf.matches("\\d{11}") ||
                cpf.matches("(\\d)\\1{10}")) {

            return false;
        }

        for (int tamanho = 9; tamanho <= 10; tamanho++) {

            int soma = 0;

            for (int i = 0; i < tamanho; i++) {

                soma += (cpf.charAt(i) - '0') *
                        (tamanho + 1 - i);
            }

            int resto = (soma * 10) % 11;

            if (resto == 10) {
                resto = 0;
            }

            if (resto != cpf.charAt(tamanho) - '0') {
                return false;
            }
        }

        return true;
    }

    // NORMALIZAR TEXTO
    private static String normalizar(String valor) {

        return valor == null || valor.isBlank()
                ? null
                : valor.trim();
    }

    // GETTERS E SETTERS

    public int getId() {
        return id;
    }

    public String getNome() {
        return nome;
    }

    public void setNome(String nome) {
        this.nome = normalizar(nome);
    }

    public String getCpf() {
        return cpf;
    }

    public void setCpf(String cpf) {
        this.cpf = normalizar(cpf);
    }

    public String getTelefone() {
        return telefone;
    }

    public void setTelefone(String telefone) {
        this.telefone = normalizar(telefone);
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = normalizar(email);
    }

    public Integer getSecretariaId() {
        return secretariaId;
    }

    public void setSecretariaId(Integer secretariaId) {
        this.secretariaId = secretariaId;
    }

    public Date getDataInicio() {
        return dataInicio;
    }

    public void setDataInicio(Date dataInicio) {
        this.dataInicio = dataInicio;
    }

    public Date getDataFim() {
        return dataFim;
    }

    public void setDataFim(Date dataFim) {
        this.dataFim = dataFim;
    }

    public String getSenha() {
        return senha;
    }

    public void setSenha(String senha) {
        this.senha = senha;
    }
}
