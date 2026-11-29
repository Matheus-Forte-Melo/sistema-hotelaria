// CRUD e disponibilidade de quartos pela API do backend (issue #2 e entrega final).
// Mantém os campos do repositório de demonstração: `numero` é a identificação e `diaria` a diária padrão.
function daApi(quarto) {
  return {
    id: quarto.id, andarId: quarto.andarId, andar: quarto.andarNumero, numero: quarto.identificacao,
    capacidade: quarto.capacidade, diaria: Number(quarto.valorDiariaPadrao),
  }
}

function corpoJson({ andarId, numero, capacidade, diaria }) {
  return {
    headers: { 'Content-Type': 'application/json' },
    body: JSON.stringify({
      andarId: Number(andarId), identificacao: String(numero).trim(),
      capacidade: Number(capacidade), valorDiariaPadrao: Number(diaria),
    }),
  }
}

/** Recebe o fetch para permitir testes sem rede. As recusas viram erros com a mensagem devolvida pela API. */
export function criarQuartosHttp(fetchApi = (...args) => globalThis.fetch(...args)) {
  async function pedir(url, opcoes) {
    const resposta = await fetchApi(url, opcoes)
    const corpo = resposta.status === 204 ? null : await resposta.json().catch(() => null)
    if (!resposta.ok) throw new Error(corpo?.mensagem ?? `Falha na API (${resposta.status})`)
    return corpo
  }
  return {
    async listar(andarId) {
      const filtro = andarId == null ? '' : `?andarId=${encodeURIComponent(andarId)}`
      return (await pedir(`/api/quartos${filtro}`)).map(daApi)
    },
    async cadastrar(quarto) {
      return daApi(await pedir('/api/quartos', { method: 'POST', ...corpoJson(quarto) }))
    },
    async editar(id, quarto) {
      return daApi(await pedir(`/api/quartos/${encodeURIComponent(id)}`, { method: 'PUT', ...corpoJson(quarto) }))
    },
    /** Quarto com reservas, mesmo canceladas, é recusado pela API com o motivo. */
    async excluir(id) {
      await pedir(`/api/quartos/${encodeURIComponent(id)}`, { method: 'DELETE' })
    },
    /** `ignorarReserva` desconsidera a reserva em edição, para o quarto dela continuar na lista. */
    async buscarDisponiveis({ entrada, saida, pessoas, ignorarReserva }) {
      const filtro = new URLSearchParams({ entrada, saida, pessoas: String(pessoas) })
      if (ignorarReserva != null) filtro.set('ignorarReserva', String(ignorarReserva))
      return (await pedir(`/api/quartos/disponiveis?${filtro}`)).map(daApi)
    },
  }
}
