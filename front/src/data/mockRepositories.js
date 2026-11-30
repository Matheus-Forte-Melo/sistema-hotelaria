import { haConflito, periodoValido } from './regrasReserva.js'

// Os identificadores ligam cada reserva ao quarto e cada quarto ao andar.
const andares = [{ id: 1, numero: 1 }, { id: 2, numero: 2 }]
const quartos = [
  { id: 1, andarId: 1, numero: '101', capacidade: 2, diaria: 180 },
  { id: 2, andarId: 1, numero: '102', capacidade: 3, diaria: 220 },
  { id: 3, andarId: 2, numero: '201', capacidade: 2, diaria: 190 },
  { id: 4, andarId: 2, numero: '202', capacidade: 4, diaria: 260 },
]
const reservasIniciais = [
  { id: 1, quartoId: 1, hospede: 'Marina Costa', entrada: '2026-11-24', saida: '2026-11-26', pessoas: 2, diaria: 180, situacao: 'Vigente' },
  { id: 2, quartoId: 4, hospede: 'Rafael Lima', entrada: '2026-11-25', saida: '2026-11-28', pessoas: 3, diaria: 260, situacao: 'Vigente' },
  { id: 3, quartoId: 2, hospede: 'Clara Alves', entrada: '2026-11-26', saida: '2026-11-27', pessoas: 1, diaria: 220, situacao: 'Cancelada' },
  { id: 4, quartoId: 3, hospede: 'Marina Costa', entrada: '2026-11-28', saida: '2026-11-30', pessoas: 2, diaria: 190, situacao: 'Vigente' },
]

const latencia = () => new Promise(resolve => setTimeout(resolve, 150))
const DIA_MS = 24 * 60 * 60 * 1000

// Reproduz as recusas da API (issue #3) para que a tela trate os mesmos motivos antes da integração.
function validarPedido(dados, pedido, ignorarReservaId) {
  const quarto = dados.quartos.find(q => q.id === pedido.quartoId)
  if (!quarto) throw new Error(`Quarto ${pedido.quartoId} não encontrado`)
  if (!pedido.hospede?.trim()) throw new Error('Nome do hóspede é obrigatório')
  if (!periodoValido(pedido)) throw new Error('Data de saída deve ser posterior à data de entrada')
  if (!(pedido.pessoas >= 1 && pedido.pessoas <= quarto.capacidade)) {
    throw new Error(`Quantidade de pessoas deve ser de 1 a ${quarto.capacidade}, a capacidade do quarto ${quarto.numero}`)
  }
  if (haConflito(dados.reservas, pedido, ignorarReservaId)) {
    throw new Error(`O quarto ${quarto.numero} já está reservado em alguma noite de ${pedido.entrada} a ${pedido.saida}`)
  }
  return quarto
}

function campos(pedido, quarto) {
  return {
    quartoId: quarto.id, hospede: pedido.hospede.trim(), entrada: pedido.entrada, saida: pedido.saida,
    pessoas: pedido.pessoas, diaria: pedido.diaria ?? quarto.diaria,
  }
}

// Mesmos campos que o repositório HTTP devolve na busca, nos detalhes e no cancelamento (issue #4).
function detalhar(dados, reserva) {
  const quarto = dados.quartos.find(q => q.id === reserva.quartoId)
  const diarias = (Date.parse(reserva.saida) - Date.parse(reserva.entrada)) / DIA_MS
  return {
    id: reserva.id, hospede: reserva.hospede, quartoId: reserva.quartoId, quarto: quarto?.numero ?? '—',
    andar: dados.andares.find(a => a.id === quarto?.andarId)?.numero ?? null, entrada: reserva.entrada, saida: reserva.saida,
    pessoas: reserva.pessoas, diaria: reserva.diaria, diarias, total: diarias * reserva.diaria, situacao: reserva.situacao,
  }
}

/** Cada chamada cria uma cópia própria dos dados, para que testes e telas não interfiram entre si. */
export function criarRepositoriosMock() {
  const dados = structuredClone({ andares, quartos, reservas: reservasIniciais })
  let proximoId = Math.max(...dados.reservas.map(r => r.id)) + 1
  const encontrar = id => {
    const reserva = dados.reservas.find(r => r.id === Number(id))
    if (!reserva) throw new Error(`Reserva ${id} não encontrada`)
    return reserva
  }

  return {
    estrutura: {
      async listar() {
        const copia = structuredClone({ andares: dados.andares, quartos: dados.quartos })
        copia.andares.sort((a, b) => Number(a.numero) - Number(b.numero))
        return copia
      },
      async cadastrarAndar(numero) {
        await latencia()
        const numeroAndar = Number(numero)
        if (!Number.isInteger(numeroAndar)) {
          throw new Error('Informe um número de andar válido')
        }
        if (dados.andares.some(a => Number(a.numero) === numeroAndar)) {
          throw new Error(`Já existe um andar com o número ${numeroAndar}`)
        }
        const proximoAndarId = dados.andares.reduce((maior, a) => Math.max(maior, Number(a.id) || 0), 0) + 1
        const novo = { id: proximoAndarId, numero: numeroAndar }
        dados.andares.push(novo)
        dados.andares.sort((a, b) => Number(a.numero) - Number(b.numero))
        return structuredClone(novo)
      },
    },
    reservas: {
      async listar() { return structuredClone(dados.reservas) },
      async criar(pedido) {
        await latencia()
        const quarto = validarPedido(dados, pedido, null)
        const reserva = { id: proximoId++, ...campos(pedido, quarto), situacao: 'Vigente' }
        dados.reservas.push(reserva)
        return structuredClone(reserva)
      },
      async editar(id, pedido) {
        await latencia()
        const atual = encontrar(id)
        if (atual.situacao === 'Cancelada') throw new Error('Reservas canceladas não podem ser editadas')
        const quarto = validarPedido(dados, pedido, atual.id)
        Object.assign(atual, campos(pedido, quarto))
        return structuredClone(atual)
      },
      /** Como GET /api/mapa/reservas: confirmadas ou em andamento que ocupam alguma noite de [inicio, fim). */
      async listarPeriodo({ inicio, fim, andarId }) {
        const doAndar = id => andarId == null || dados.quartos.find(q => q.id === id)?.andarId === Number(andarId)
        return structuredClone(dados.reservas.filter(r => ['Vigente', 'Em andamento'].includes(r.situacao)
          && r.entrada < fim && r.saida > inicio && doAndar(r.quartoId))
          .sort((a, b) => a.entrada.localeCompare(b.entrada) || a.id - b.id))
      },
      /** Como a API: reservas cujo nome de referência começa com o termo (LIKE 'termo%'). */
      async buscarPorNome(nome) {
        const termo = nome.trim().toLocaleLowerCase('pt-BR')
        return dados.reservas.filter(r => r.hospede.toLocaleLowerCase('pt-BR').startsWith(termo))
          .sort((a, b) => a.entrada.localeCompare(b.entrada) || a.id - b.id)
          .map(r => detalhar(dados, r))
      },
      async detalhar(id) { return detalhar(dados, encontrar(id)) },
      async cancelar(id) {
        const reserva = encontrar(id)
        if (reserva.situacao === 'Cancelada') throw new Error(`A reserva ${id} já está cancelada`)
        reserva.situacao = 'Cancelada'
        return detalhar(dados, reserva)
      },
    },
  }
}

export const mockRepositories = criarRepositoriosMock()
