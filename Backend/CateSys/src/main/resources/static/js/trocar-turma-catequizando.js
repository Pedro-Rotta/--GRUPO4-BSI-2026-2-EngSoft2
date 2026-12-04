const API_CATEQUIZANDOS = "/api/catequizandos";
const API_TURMAS = "/api/turmas";
const API_TROCA = "/api/trocas-turma/catequizandos";

const $ = id => document.getElementById(id);

let catequizandoSelecionado = null;
let situacaoAtual = null;
let novaTurmaSelecionada = null;

// DESCRICOES

const ETAPAS = {
    EUCARISTIA_1: "1ª Eucaristia — 1ª etapa",
    EUCARISTIA_2: "1ª Eucaristia — 2ª etapa",
    CRISMA_1: "Crisma — 1ª etapa",
    CRISMA_2: "Crisma — 2ª etapa"
};

const DIAS = {
    DOMINGO: "Domingo",
    SEGUNDA: "Segunda-feira",
    TERCA: "Terça-feira",
    QUARTA: "Quarta-feira",
    QUINTA: "Quinta-feira",
    SEXTA: "Sexta-feira",
    SABADO: "Sábado",
    SEGUNDA_FEIRA: "Segunda-feira",
    TERCA_FEIRA: "Terça-feira",
    QUARTA_FEIRA: "Quarta-feira",
    QUINTA_FEIRA: "Quinta-feira",
    SEXTA_FEIRA: "Sexta-feira"
};

// FUNCOES AUXILIARES

function formatarData(data) {
    if (!data) return "-";

    const partes = data.substring(0, 10).split("-");

    return partes.length === 3
        ? `${partes[2]}/${partes[1]}/${partes[0]}`
        : data;
}

function descricaoTurma(turma) {
    const etapa = ETAPAS[turma.etapa] ?? turma.etapa ?? "-";

    return `${etapa} (${turma.anoOferta ?? "-"})`;
}

function formatarHorario(horario) {
    if (!horario) return "-";

    const dia = DIAS[horario.diaSemana]
        ?? horario.diaSemana ?? "";

    const inicio = horario.horaInicio?.substring(0, 5);
    const fim = horario.horaFim?.substring(0, 5);

    if (!inicio || !fim) return dia || "-";

    return `${dia}, ${inicio} às ${fim}`;
}

function mostrarMensagem(texto, tipo = "danger") {
    const area = $("mensagem");

    area.className = `alert alert-${tipo} mt-3`;
    area.textContent = texto;

    area.scrollIntoView({
        behavior: "smooth",
        block: "nearest"
    });
}

function limparMensagem() {
    $("mensagem").className = "";
    $("mensagem").textContent = "";
}

// REQUISICOES

async function requisicao(url, opcoes = {}) {
    let resposta;

    try {
        resposta = await fetch(url, opcoes);
    } catch (erro) {
        throw new Error("Não foi possível conectar ao servidor.");
    }

    const corpo = await resposta.json().catch(() => null);

    if (!resposta.ok) {
        const mensagem =
            corpo?.erros?.join(" ") ||
            corpo?.mensagem ||
            corpo?.message ||
            `Erro HTTP ${resposta.status}`;

        throw new Error(mensagem);
    }

    return corpo;
}

// LIMPAR SELECAO ATUAL

function limparSelecao() {
    catequizandoSelecionado = null;
    situacaoAtual = null;
    novaTurmaSelecionada = null;

    $("secaoCatequizando").hidden = true;
    $("secaoTroca").hidden = true;
    $("dadosNovaTurma").hidden = true;

    $("novaTurma").innerHTML =
        '<option value="">Selecione uma turma</option>';

    $("novaTurma").classList.remove("is-invalid");
    $("btnConfirmar").disabled = true;

    esconderConfirmacao();
}

// LISTAR CATEQUIZANDOS (o nome é só filtro; vazio lista todos)

async function listarCatequizandos() {
    const nome = $("nomeBusca").value.trim();
    const url = nome
        ? `${API_CATEQUIZANDOS}?nome=${encodeURIComponent(nome)}`
        : API_CATEQUIZANDOS;

    $("btnBuscar").disabled = true;

    try {
        const lista = await requisicao(url);

        if (!Array.isArray(lista)) {
            throw new Error("Resposta inválida ao consultar catequizandos.");
        }

        await renderizarCatequizandos(lista);

    } catch (erro) {
        mostrarMensagem(erro.message);

    } finally {
        $("btnBuscar").disabled = false;
    }
}

// CRIAR CELULA DA TABELA

function criarCelula(texto) {
    const td = document.createElement("td");
    td.textContent = texto ?? "-";
    return td;
}

// EXIBIR RESULTADO DA PESQUISA

async function renderizarCatequizandos(lista) {
    const tabela = $("tabelaCatequizandos");
    tabela.replaceChildren();

    if (!lista.length) {
        const linha = document.createElement("tr");
        const celula = criarCelula("Nenhum catequizando encontrado.");

        celula.colSpan = 3;
        linha.appendChild(celula);
        tabela.appendChild(linha);

        return;
    }

    // Consulta a turma atual de todos em paralelo; cada turma é buscada uma vez só.
    const turmasConsultadas = new Map();

    function buscarTurma(turmaId) {
        if (!turmasConsultadas.has(turmaId)) {
            turmasConsultadas.set(turmaId, requisicao(`${API_TURMAS}/${turmaId}`));
        }
        return turmasConsultadas.get(turmaId);
    }

    async function nomeTurmaAtual(c) {
        try {
            const situacao = await requisicao(`${API_TROCA}/${c.id}`);
            const turma = await buscarTurma(situacao.turmaAtualId);
            return descricaoTurma(turma) + ` — Turma ${situacao.turmaAtualId}`;
        } catch (erro) {
            return erro.message.includes("sem matrícula ativa")
                ? "Sem matrícula ativa"
                : "Erro ao consultar turma";
        }
    }

    const nomesTurmas = await Promise.all(lista.map(nomeTurmaAtual));

    lista.forEach((c, i) => {
        const nomeTurma = nomesTurmas[i];

        const linha = document.createElement("tr");

        linha.append(
            criarCelula(c.nome),
            criarCelula(nomeTurma)
        );

        const acao = document.createElement("td");
        const botao = document.createElement("button");

        botao.type = "button";
        botao.className = "btn btn-sm btn-outline-primary";
        botao.textContent = "Selecionar";

        botao.addEventListener("click", () => {
            selecionarCatequizando(c, botao);
        });

        acao.appendChild(botao);
        linha.appendChild(acao);
        tabela.appendChild(linha);
    });
}

// SELECIONAR CATEQUIZANDO

async function selecionarCatequizando(c, botao) {
    limparMensagem();
    limparSelecao();

    botao.disabled = true;

    try {
        const situacao = await requisicao(
            `${API_TROCA}/${c.id}`
        );

        const turma = await requisicao(
            `${API_TURMAS}/${situacao.turmaAtualId}`
        );

        catequizandoSelecionado = c;
        situacaoAtual = situacao;

        $("nomeCatequizando").textContent = c.nome;
        $("nascimentoCatequizando").textContent =
            formatarData(c.dataNascimento);

        $("turmaAtual").textContent = descricaoTurma(turma);
        $("catequistaAtual").textContent = turma.catequista ?? "-";
        $("horarioAtual").textContent = formatarHorario(turma.horario);
        $("localAtual").textContent = turma.local ?? "-";

        $("secaoCatequizando").hidden = false;
        $("secaoTroca").hidden = false;

        preencherTurmas(situacao.turmasDisponiveis);

        $("secaoCatequizando").scrollIntoView({
            behavior: "smooth",
            block: "start"
        });

    } catch (erro) {
        mostrarMensagem(erro.message);

    } finally {
        botao.disabled = false;
    }
}

// PREENCHER TURMAS DISPONIVEIS

function preencherTurmas(turmas) {
    const select = $("novaTurma");

    select.innerHTML =
        '<option value="">Selecione uma turma</option>';

    select.disabled = !turmas.length;

    turmas.forEach(turma => {
        const opcao = document.createElement("option");

        opcao.value = turma.id;

        opcao.textContent =
            `${descricaoTurma(turma)} — Turma ${turma.id}` +
            ` — ${turma.vagasDisponiveis} vaga(s)`;

        select.appendChild(opcao);
    });

    if (!turmas.length) {
        mostrarMensagem(
            "Não existem outras turmas compatíveis com vagas disponíveis.",
            "warning"
        );
    }
}

// CONSULTAR NOVA TURMA

async function selecionarNovaTurma() {
    limparMensagem();

    const select = $("novaTurma");
    const id = Number(select.value);

    select.classList.remove("is-invalid");

    novaTurmaSelecionada = null;

    $("dadosNovaTurma").hidden = true;
    $("btnConfirmar").disabled = true;

    if (!id || !situacaoAtual) return;

    const situacaoConsultada = situacaoAtual;

    try {
        const turma = await requisicao(`${API_TURMAS}/${id}`);

        // Evitar exibir resposta de uma selecao anterior.
        if (Number(select.value) !== id ||
            situacaoAtual !== situacaoConsultada) {
            return;
        }

        if (turma.id === situacaoAtual.turmaAtualId) {
            throw new Error("Selecione uma turma diferente da atual.");
        }

        if (turma.vagasDisponiveis <= 0) {
            throw new Error("A turma não possui vagas disponíveis.");
        }

        novaTurmaSelecionada = turma;

        $("novoCatequista").textContent = turma.catequista ?? "-";
        $("novoLocal").textContent = turma.local ?? "-";
        $("novoHorario").textContent = formatarHorario(turma.horario);
        $("novasVagas").textContent =
            `${turma.vagasDisponiveis} vaga(s)`;

        $("dadosNovaTurma").hidden = false;
        $("btnConfirmar").disabled = false;

    } catch (erro) {
        if (Number(select.value) === id &&
            situacaoAtual === situacaoConsultada) {

            select.classList.add("is-invalid");
            mostrarMensagem(erro.message);
        }
    }
}

// CONFIRMAR TRANSFERENCIA

async function confirmarTroca(evento) {
    evento.preventDefault();

    limparMensagem();

    if (!catequizandoSelecionado || !situacaoAtual) {
        mostrarMensagem("Selecione um catequizando.");
        return;
    }

    if (!novaTurmaSelecionada) {
        $("novaTurma").classList.add("is-invalid");

        mostrarMensagem("Selecione a nova turma.");
        return;
    }

    // Pede a confirmação na própria tela, sem confirm().
    $("textoConfirmacao").textContent =
        `Deseja transferir ${catequizandoSelecionado.nome} ` +
        `para ${descricaoTurma(novaTurmaSelecionada)} ` +
        `(Turma ${novaTurmaSelecionada.id})?`;

    $("confirmacaoTroca").hidden = false;
    $("acoesTroca").hidden = true;
    $("btnSimConfirmar").focus();
}

function esconderConfirmacao() {
    $("confirmacaoTroca").hidden = true;
    $("acoesTroca").hidden = false;
}

// EFETIVAR TRANSFERENCIA (depois do "Sim, trocar")

async function efetivarTroca() {
    if (!catequizandoSelecionado || !situacaoAtual || !novaTurmaSelecionada) {
        esconderConfirmacao();
        return;
    }

    $("btnSimConfirmar").disabled = true;
    $("btnNaoConfirmar").disabled = true;

    const id = catequizandoSelecionado.id;

    const dados = {
        turmaAtualId: situacaoAtual.turmaAtualId,
        novaTurmaId: novaTurmaSelecionada.id
    };

    $("btnConfirmar").disabled = true;
    $("btnCancelar").disabled = true;
    $("novaTurma").disabled = true;
    $("btnBuscar").disabled = true;

    $("tabelaCatequizandos")
        .querySelectorAll("button")
        .forEach(b => b.disabled = true);

    try {
        const resposta = await requisicao(
            `${API_TROCA}/${id}`,
            {
                method: "PUT",
                headers: {
                    "Content-Type": "application/json"
                },
                body: JSON.stringify(dados)
            }
        );

        limparSelecao();
        await listarCatequizandos(); // atualiza a turma atual na lista

        mostrarMensagem(
            resposta?.mensagem ??
            "Troca de turma realizada com sucesso.",
            "success"
        );

    } catch (erro) {
        mostrarMensagem(erro.message);

    } finally {
        esconderConfirmacao();
        $("btnSimConfirmar").disabled = false;
        $("btnNaoConfirmar").disabled = false;

        $("btnConfirmar").disabled = !novaTurmaSelecionada;
        $("btnCancelar").disabled = false;
        $("novaTurma").disabled = false;
        $("btnBuscar").disabled = false;

        $("tabelaCatequizandos")
            .querySelectorAll("button")
            .forEach(b => b.disabled = false);
    }
}

// EVENTOS

$("formBusca").addEventListener("submit", (evento) => {
    evento.preventDefault();
    limparMensagem();
    limparSelecao();
    listarCatequizandos();
});

$("novaTurma").addEventListener("change", () => {
    esconderConfirmacao(); // mudou a turma: a confirmação anterior não vale mais
    selecionarNovaTurma();
});

$("btnSimConfirmar").addEventListener("click", efetivarTroca);

$("btnNaoConfirmar").addEventListener("click", esconderConfirmacao);

$("formTroca").addEventListener("submit", confirmarTroca);

$("btnCancelar").addEventListener("click", () => {
    limparSelecao();
    limparMensagem();
});

listarCatequizandos(); // ao abrir a tela, lista todos