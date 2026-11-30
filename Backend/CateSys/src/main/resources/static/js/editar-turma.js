// RF_B5 - EDITAR TURMA
// Lista as turmas e permite editar ou excluir.

const API = "/api/turmas";

const $ = (id) => document.getElementById(id);

const form = $("formEdicao");

let turmaAtual = null;
let opcoes = null;

// NOMES DAS ETAPAS
const ETAPAS = {
    EUCARISTIA_1: "1ª Eucaristia — 1ª etapa",
    EUCARISTIA_2: "1ª Eucaristia — 2ª etapa",
    CRISMA_1: "Crisma — 1ª etapa",
    CRISMA_2: "Crisma — 2ª etapa"
};

// NOMES DOS STATUS
const STATUS = {
    OFERTADA: "Ofertada",
    ABERTA: "Aberta",
    EM_ANDAMENTO: "Em andamento",
    ENCERRADA: "Encerrada",
    CANCELADA: "Cancelada"
};

// NOMES DOS DIAS
const DIAS = {
    DOMINGO: "Domingo",
    SEGUNDA: "Segunda",
    TERCA: "Terça",
    QUARTA: "Quarta",
    QUINTA: "Quinta",
    SEXTA: "Sexta",
    SABADO: "Sábado"
};

// FORMATAR HORARIO
const textoHorario = (h) => h
    ? `${DIAS[h.diaSemana] ?? h.diaSemana ?? "?"} ${h.horaInicio}–${h.horaFim}`
    : "";

// NOTIFICACOES
function notificar(tipo, mensagem, erros) {

    const area = $("notificacao");

    area.className = "notificacao " + tipo;
    area.innerHTML = "";

    const forte = document.createElement("strong");
    forte.textContent = mensagem;

    area.appendChild(forte);

    if (erros && erros.length) {

        const ul = document.createElement("ul");

        erros.forEach((e) => {

            const li = document.createElement("li");
            li.textContent = e;

            ul.appendChild(li);
        });

        area.appendChild(ul);
    }

    area.scrollIntoView({
        behavior: "smooth",
        block: "nearest"
    });
}

// LIMPAR NOTIFICACAO
const limparNotificacao = () => {

    $("notificacao").className =
        "notificacao oculto";
};

// CHAMADAS API
async function chamarApi(url, opcoesFetch = {}) {

    let resposta;

    try {

        resposta = await fetch(
            url,
            {
                headers: {
                    "Content-Type": "application/json"
                },
                ...opcoesFetch
            }
        );

    } catch (e) {

        $("modalErro").classList.remove("oculto");

        throw e;
    }

    const corpo = await resposta.json()
        .catch(() => null);

    return {
        ok: resposta.ok,
        status: resposta.status,
        corpo
    };
}

// FECHAR MODAL DE ERRO
$("btnFecharModal").addEventListener(
    "click",
    () => $("modalErro").classList.add("oculto")
);

// DATA ATUAL
function hoje() {

    const d = new Date();

    return (
        `${d.getFullYear()}-` +
        `${String(d.getMonth() + 1).padStart(2, "0")}-` +
        `${String(d.getDate()).padStart(2, "0")}`
    );
}

// CRIAR CELULA
function celula(texto) {

    const td = document.createElement("td");

    td.textContent = texto ?? "-";

    return td;
}

// LISTAR TURMAS
async function listarTurmas() {

    const corpo = $("tabelaTurmas");

    const r = await chamarApi(API);

    corpo.innerHTML = "";

    if (!r.ok || !Array.isArray(r.corpo)) {

        corpo.innerHTML = `
            <tr>
                <td colspan="6" class="vazio">
                    Não foi possível carregar as turmas.
                </td>
            </tr>
        `;

        notificar(
            "erro",
            `Erro ao listar turmas (HTTP ${r.status})`,
            r.corpo?.erros
        );

        return;
    }

    if (r.corpo.length === 0) {

        corpo.innerHTML = `
            <tr>
                <td colspan="6" class="vazio">
                    Nenhuma turma cadastrada.
                </td>
            </tr>
        `;

        return;
    }

    r.corpo.forEach((t) => {

        const tr = document.createElement("tr");

        tr.append(
            celula(t.id),
            celula(ETAPAS[t.etapa] ?? t.etapa),
            celula(t.anoOferta),
            celula(t.catequistas),
            celula(STATUS[t.status] ?? t.status)
        );

        const acoes = document.createElement("td");

        acoes.className = "col-acoes";

        // BOTAO EDITAR
        const botao = document.createElement("button");

        botao.type = "button";
        botao.className =
            "btn btn-sm btn-outline-primary";

        botao.innerHTML =
            '<i class="bi bi-pencil"></i> ';

        botao.append("Editar");

        botao.title = `Editar a turma ${t.id}`;

        botao.addEventListener(
            "click",
            () => editarTurma(t.id)
        );

        acoes.appendChild(botao);

        // BOTAO EXCLUIR
        const excluir = document.createElement("button");

        excluir.type = "button";
        excluir.className =
            "btn btn-sm btn-outline-danger";

        excluir.style.marginLeft = "8px";

        excluir.innerHTML =
            '<i class="bi bi-trash"></i> Excluir';

        excluir.title = `Excluir a turma ${t.id}`;

        excluir.addEventListener(
            "click",
            () => excluirTurma(t.id)
        );

        acoes.appendChild(excluir);

        tr.appendChild(acoes);

        corpo.appendChild(tr);
    });
}

// EXCLUIR TURMA
async function excluirTurma(id) {

    const confirmou = confirm(
        `Deseja realmente excluir a turma ${id}?\n\n` +
        "A exclusão não poderá ser desfeita."
    );

    if (!confirmou) {
        return;
    }

    limparNotificacao();

    const resposta = await chamarApi(
        `${API}/${id}`,
        {
            method: "DELETE"
        }
    );

    if (!resposta.ok) {

        notificar(
            "erro",
            "Não foi possível excluir a turma",
            resposta.corpo?.erros
        );

        return;
    }

    // FECHAR EDICAO CASO A TURMA EXCLUIDA
    // ESTEJA ABERTA NO FORMULARIO
    if (turmaAtual && turmaAtual.id === id) {

        $("painelEdicao").classList.add("oculto");

        turmaAtual = null;

        form.classList.remove("validado");
    }

    notificar(
        "sucesso",
        resposta.corpo?.mensagem ??
        "Turma excluída com sucesso"
    );

    // ATUALIZAR TABELA
    await listarTurmas();
}

// PREENCHER SELECT
function preencherSelect(
    select,
    itens,
    valorDe,
    textoDe,
    selecionado,
    vazio
) {

    select.innerHTML = "";

    if (vazio) {

        const primeira = document.createElement("option");

        primeira.value = "";
        primeira.textContent = vazio;

        select.appendChild(primeira);
    }

    itens.forEach((item) => {

        const opcao = document.createElement("option");

        opcao.value = valorDe(item);
        opcao.textContent = textoDe(item);

        select.appendChild(opcao);
    });

    select.value = selecionado ?? "";
}

// CARREGAR OPCOES
async function carregarOpcoes() {

    if (opcoes) {
        return true;
    }

    const r = await chamarApi(`${API}/opcoes`);

    if (!r.ok) {

        notificar(
            "erro",
            `Erro ao carregar as opções (HTTP ${r.status})`,
            r.corpo?.erros
        );

        return false;
    }

    opcoes = r.corpo;

    return true;
}

// EDITAR TURMA
async function editarTurma(id) {

    limparNotificacao();

    const [r] = await Promise.all([
        chamarApi(`${API}/${id}`),
        carregarOpcoes()
    ]);

    if (!r.ok) {

        notificar(
            "erro",
            r.status === 404
                ? "Turma não encontrada"
                : `Erro ao buscar a turma (HTTP ${r.status})`,
            r.corpo?.erros
        );

        return;
    }

    if (!opcoes) {
        return;
    }

    turmaAtual = r.corpo;

    preencherFormulario(turmaAtual);

    $("painelEdicao").classList.remove("oculto");

    $("painelEdicao").scrollIntoView({
        behavior: "smooth",
        block: "start"
    });
}

// PREENCHER FORMULARIO
function preencherFormulario(t) {

    form.classList.remove("validado");

    $("tituloEdicao").textContent =
        `Editar turma ${t.id} — ${ETAPAS[t.etapa] ?? t.etapa}`;

    $("resumoTurma").textContent =
        `Ano de oferta ${t.anoOferta ?? "-"} · ` +
        `Catequista: ${t.catequista ?? "-"} · ` +
        `Local: ${t.local ?? "-"} · ` +
        `Horário: ${textoHorario(t.horario) || "-"} · ` +
        `Vagas: ${t.vagasTotais} ` +
        `(${t.vagasOcupadas} ocupadas, ` +
        `${t.vagasDisponiveis} livres)`;

    preencherSelect(
        $("etapa"),
        opcoes.etapas,
        (e) => e,
        (e) => ETAPAS[e] ?? e,
        t.etapa
    );

    preencherSelect(
        $("status"),
        t.statusPossiveis,
        (s) => s,
        (s) => STATUS[s] ?? s,
        t.status
    );

    // MANTER CATEQUISTA ATUAL NA LISTA
    // MESMO SE ESTIVER INATIVO
    const catequistas = [...opcoes.catequistas];

    if (
        t.catequistaId &&
        !catequistas.some(
            (c) => c.id === t.catequistaId
        )
    ) {

        catequistas.unshift({
            id: t.catequistaId,
            descricao: `${t.catequista} (inativo)`
        });
    }

    preencherSelect(
        $("catequista"),
        catequistas,
        (c) => c.id,
        (c) => c.descricao,
        t.catequistaId,
        "Selecione..."
    );

    preencherSelect(
        $("local"),
        opcoes.locais,
        (l) => l.id,
        (l) =>
            `${l.nome} (capacidade ${l.capacidade})`,
        t.localId,
        "Selecione..."
    );

    $("dataInicio").value = t.dataInicio ?? "";
    $("dataFim").value = t.dataFim ?? "";
    $("vagas").value = t.vagasTotais;

    $("vagas").min = Math.max(
        1,
        t.vagasOcupadas
    );

    conferirDatas();
    conferirVagas();

    atualizarHorarios(t.horarioId);
}

// VALIDAR DATAS
function conferirDatas() {

    const inicio = $("dataInicio").value;
    const fim = $("dataFim");

    const mudouInicio =
        turmaAtual &&
        inicio !== turmaAtual.dataInicio;

    $("dataInicio").setCustomValidity(
        mudouInicio && inicio && inicio < hoje()
            ? "Início antes de hoje"
            : ""
    );

    fim.setCustomValidity(
        inicio &&
        fim.value &&
        fim.value <= inicio
            ? "Término antes do início"
            : ""
    );
}

// VALIDAR VAGAS
function conferirVagas() {

    const vagas = $("vagas");

    const local = (
        opcoes?.locais || []
    ).find(
        (l) =>
            String(l.id) === $("local").value
    );

    const total = Number(vagas.value);

    const ocupadas = turmaAtual
        ? turmaAtual.vagasOcupadas
        : 0;

    let mensagem = "";

    if (total && total < ocupadas) {

        mensagem =
            `A turma já tem ${ocupadas} ` +
            "matrícula(s): o limite não pode ser menor.";

    } else if (local && total > local.capacidade) {

        mensagem =
            `O local comporta ${local.capacidade} pessoas.`;
    }

    vagas.setCustomValidity(mensagem);

    $("erroVagas").textContent =
        mensagem || "Informe um número de vagas válido.";

    $("avisoVagas").textContent = turmaAtual
        ? `Matrículas na turma: ${ocupadas}.` +
        (local
            ? ` Capacidade do local: ${local.capacidade}.`
            : "")
        : "";
}

// ATUALIZAR HORARIOS
async function atualizarHorarios(manter) {

    const select = $("horario");
    const aviso = $("avisoHorario");

    const valorAnterior =
        manter ?? select.value;

    const localId = $("local").value;
    const inicio = $("dataInicio").value;
    const fim = $("dataFim").value;

    aviso.classList.add("oculto");

    if (
        !turmaAtual ||
        !localId ||
        !inicio ||
        !fim ||
        fim <= inicio
    ) {

        preencherSelect(
            select,
            [],
            null,
            null,
            "",
            "Escolha o local e o período primeiro"
        );

        select.disabled = true;

        return;
    }

    const params = new URLSearchParams({
        localId,
        dataInicio: inicio,
        dataFim: fim
    });

    if ($("catequista").value) {

        params.set(
            "catequistaId",
            $("catequista").value
        );
    }

    const r = await chamarApi(
        `${API}/${turmaAtual.id}/horarios-disponiveis?${params}`
    );

    if (!r.ok) {

        preencherSelect(
            select,
            [],
            null,
            null,
            "",
            "Não foi possível consultar os horários"
        );

        select.disabled = true;

        notificar(
            "erro",
            "Erro ao consultar horários",
            r.corpo?.erros
        );

        return;
    }

    const horarios = r.corpo;

    preencherSelect(
        select,
        horarios,
        (h) => h.id,
        textoHorario,
        "",
        horarios.length
            ? "Selecione..."
            : "Nenhum horário livre"
    );

    select.disabled = horarios.length === 0;

    if (
        horarios.some(
            (h) =>
                String(h.id) === String(valorAnterior)
        )
    ) {

        select.value = String(valorAnterior);

    } else if (
        valorAnterior &&
        String(valorAnterior) ===
        String(turmaAtual.horarioId)
    ) {

        aviso.textContent =
            "O horário atual da turma não está livre " +
            "com o local, o período ou o catequista escolhidos. " +
            "Escolha outro.";

        aviso.classList.remove("oculto");
    }

    if (!horarios.length) {

        aviso.textContent =
            "O local está ocupado (ou o catequista " +
            "tem outra turma) em todos os horários desse período.";

        aviso.classList.remove("oculto");
    }
}

// AGENDAR CONSULTA DE HORARIOS
let esperaHorarios;

function agendarHorarios() {

    clearTimeout(esperaHorarios);

    esperaHorarios = setTimeout(
        () => atualizarHorarios(),
        400
    );
}

// EVENTOS DOS CAMPOS
$("local").addEventListener(
    "change",
    () => {
        conferirVagas();
        atualizarHorarios();
    }
);

$("catequista").addEventListener(
    "change",
    () => atualizarHorarios()
);

$("dataInicio").addEventListener(
    "change",
    () => {
        conferirDatas();
        agendarHorarios();
    }
);

$("dataFim").addEventListener(
    "change",
    () => {
        conferirDatas();
        agendarHorarios();
    }
);

$("vagas").addEventListener(
    "input",
    conferirVagas
);

// SALVAR EDICAO
form.addEventListener(
    "submit",
    async (evento) => {

        evento.preventDefault();

        limparNotificacao();

        conferirDatas();
        conferirVagas();

        form.classList.add("validado");

        if (!form.checkValidity()) {

            notificar(
                "erro",
                "Corrija os campos destacados."
            );

            return;
        }

        const dados = {
            etapa: $("etapa").value,
            status: $("status").value,
            catequistaId: Number(
                $("catequista").value
            ),
            dataInicio: $("dataInicio").value,
            dataFim: $("dataFim").value,
            localId: Number(
                $("local").value
            ),
            horarioId: Number(
                $("horario").value
            ),
            vagas: Number(
                $("vagas").value
            )
        };

        const botao = $("btnSalvar");

        botao.disabled = true;

        try {

            const r = await chamarApi(
                `${API}/${turmaAtual.id}`,
                {
                    method: "PUT",
                    body: JSON.stringify(dados)
                }
            );

            if (r.ok) {

                notificar(
                    "sucesso",
                    r.corpo?.mensagem ??
                    "Turma alterada com sucesso"
                );

                turmaAtual = r.corpo.turma;

                preencherFormulario(turmaAtual);

                listarTurmas();

            } else {

                notificar(
                    "erro",
                    `Não foi possível alterar a turma (HTTP ${r.status})`,
                    r.corpo?.erros
                );
            }

        } finally {

            botao.disabled = false;
        }
    }
);

// CANCELAR EDICAO
$("btnCancelar").addEventListener(
    "click",
    () => {

        $("painelEdicao").classList.add("oculto");

        form.classList.remove("validado");

        turmaAtual = null;

        limparNotificacao();
    }
);

// CARREGAR LISTA INICIAL
listarTurmas();