// Estrutura do hotel (andares e quartos) pela API (issues #1 e #6).
import { criarQuartosHttp } from '../features/quartos/quartosHttp.js'

const json = (method, corpo) => ({
  method,
  headers: { 'Content-Type': 'application/json' },
  body: JSON.stringify(corpo),
})

function ordenarAndares(lista) {
  return [...lista].sort((a, b) => Number(a.numero) - Number(b.numero))
}

export function criarEstruturaHttp(fetchApi = (...args) => globalThis.fetch(...args)) {
  const quartos = criarQuartosHttp(fetchApi)

  async function pedir(url, opcoes) {
    const resposta = await fetchApi(url, opcoes)
    const corpo = await resposta.json().catch(() => null)
    if (!resposta.ok) throw new Error(corpo?.mensagem ?? `Falha na API (${resposta.status})`)
    return corpo
  }

  return {
    async listar() {
      const [andaresApi, listaQuartos] = await Promise.all([
        pedir('/api/andares'),
        quartos.listar(),
      ])
      return {
        andares: ordenarAndares(andaresApi.map(andar => ({ id: andar.id, numero: andar.numero }))),
        quartos: listaQuartos,
      }
    },
    async cadastrarAndar(numero) {
      const criado = await pedir('/api/andares', json('POST', { numero: Number(numero) }))
      return { id: criado.id, numero: criado.numero }
    },
  }
}