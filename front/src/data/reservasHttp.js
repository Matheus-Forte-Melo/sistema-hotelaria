// Reservas pela API do backend: criação e edição (#3), busca, detalhes e cancelamento (#4) e período do mapa (#5). Mantém os campos dos repositórios de demonstração.
const SITUACOES = { CONFIRMADA: 'Vigente', CANCELADA: 'Cancelada', EM_ANDAMENTO: 'Em andamento', FINALIZADA: 'Finalizada' }

function daApi(reserva) {
  return {
    id: reserva.id, hospede: reserva.nomeHospede, quartoId: reserva.quartoId, quarto: reserva.quartoIdentificacao,
    andar: reserva.andarNumero, entrada: reserva.dataEntrada, saida: reserva.dataSaida, pessoas: reserva.quantidadePessoas,
    diaria: Number(reserva.valorDiaria), diarias: reserva.quantidadeDiarias, total: Number(reserva.valorTotal),
    situacao: SITUACOES[reserva.situacao] ?? reserva.situacao,
  }
}

/** Pedido do formulário (#8) no formato do ReservaRequest da API (#3). */
function paraApi(pedido) {
  return {
    nomeHospede: pedido.hospede?.trim(), quartoId: pedido.quartoId, dataEntrada: pedido.entrada, dataSaida: pedido.saida,
    quantidadePessoas: pedido.pessoas, valorDiaria: pedido.diaria,
  }
}

const json = (method, corpo) => ({ method, headers: { 'Content-Type': 'application/json' }, body: JSON.stringify(corpo) })

/** Recebe o fetch para permitir testes sem rede. As recusas viram erros com a mensagem devolvida pela API. */
export function criarReservasHttp(fetchApi = (...args) => globalThis.fetch(...args)) {
  async function pedir(url, opcoes) {
    const resposta = await fetchApi(url, opcoes)
    const corpo = await resposta.json().catch(() => null)
    if (!resposta.ok) throw new Error(corpo?.mensagem ?? `Falha na API (${resposta.status})`)
    return corpo
  }
  return {
    async criar(pedido) {
      return daApi(await pedir('/api/reservas', json('POST', paraApi(pedido))))
    },
    async editar(id, pedido) {
      return daApi(await pedir(`/api/reservas/${id}`, json('PUT', paraApi(pedido))))
    },
    /** Reservas que ocupam alguma noite de [inicio, fim), de um andar ou de todos (mapa temporal, #5). */
    async listarPeriodo({ inicio, fim, andarId }, { signal } = {}) {
      const filtro = new URLSearchParams({ inicio, fim })
      if (andarId != null) filtro.set('andarId', String(andarId))
      return (await pedir(`/api/mapa/reservas?${filtro}`, signal ? { signal } : undefined)).map(daApi)
    },
    /** Reservas cujo nome começa com `nome`. O `signal` deixa o TanStack Query cancelar buscas obsoletas. */
    async buscarPorNome(nome, { signal } = {}) {
      return (await pedir(`/api/reservas?nome=${encodeURIComponent(nome.trim())}`, signal ? { signal } : undefined)).map(daApi)
    },
    async detalhar(id) {
      return daApi(await pedir(`/api/reservas/${id}`))
    },
    async cancelar(id, motivo) {
      return daApi(await pedir(`/api/reservas/${id}/cancelamento`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ motivo }),
      }))
    },
  }
}
