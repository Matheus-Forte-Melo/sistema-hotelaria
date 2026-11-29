import { hojeISO } from '../mapa/mapa.js'
import { validarBusca } from './quartos.js'

/**
 * Repositório de demonstração dos quartos (issue #7 e CRUD da entrega final). Parte dos quartos de `estrutura.listar()` e
 * consulta `reservas.listar()` a cada busca, então reservas criadas ou canceladas nos outros mocks
 * também mudam a disponibilidade. Mesmos campos e mensagens do repositório HTTP.
 */
export function criarQuartosMock({ estrutura, reservas }) {
  let dados = null

  async function carregar() {
    if (!dados) {
      const { andares, quartos } = await estrutura.listar()
      dados = { andares, quartos: quartos.map(q => ({ ...q })) }
    }
    return dados
  }

  const comAndar = (quarto, andares) => ({
    id: quarto.id, andarId: quarto.andarId, andar: andares.find(a => a.id === quarto.andarId)?.numero ?? null,
    numero: quarto.numero, capacidade: quarto.capacidade, diaria: quarto.diaria,
  })

  function buscarAndar(andares, andarId) {
    const andar = andares.find(a => a.id === Number(andarId))
    if (!andar) throw new Error(`Andar ${andarId} não encontrado`)
    return andar
  }

  function buscarQuarto(quartos, id) {
    const quarto = quartos.find(q => q.id === Number(id))
    if (!quarto) throw new Error(`Quarto ${id} não encontrado`)
    return quarto
  }

  /** Identificação única no hotel, sem diferenciar maiúsculas e sem contar o quarto em edição. */
  function exigirIdentificacaoLivre(quartos, numero, ignorarId) {
    const identificacao = String(numero).trim()
    if (quartos.some(q => q.id !== ignorarId && q.numero.toLowerCase() === identificacao.toLowerCase())) {
      throw new Error(`Já existe um quarto com a identificação ${identificacao}`)
    }
    return identificacao
  }

  const ordenar = (a, b) => (a.andar ?? 0) - (b.andar ?? 0) || a.numero.localeCompare(b.numero, 'pt-BR', { numeric: true })

  return {
    async listar(andarId) {
      const { andares, quartos } = await carregar()
      return quartos.filter(q => andarId == null || q.andarId === Number(andarId))
        .map(q => comAndar(q, andares)).sort(ordenar)
    },

    async cadastrar({ andarId, numero, capacidade, diaria }) {
      const { andares, quartos } = await carregar()
      const andar = buscarAndar(andares, andarId)
      const identificacao = exigirIdentificacaoLivre(quartos, numero)
      const quarto = {
        id: Math.max(0, ...quartos.map(q => q.id)) + 1, andarId: andar.id, numero: identificacao,
        capacidade: Number(capacidade), diaria: Number(diaria),
      }
      quartos.push(quarto)
      return comAndar(quarto, andares)
    },

    /** A capacidade não pode ficar abaixo do grupo de uma reserva ativa que ainda não terminou. */
    async editar(id, { andarId, numero, capacidade, diaria }) {
      const { andares, quartos } = await carregar()
      const quarto = buscarQuarto(quartos, id)
      const andar = buscarAndar(andares, andarId)
      const identificacao = exigirIdentificacaoLivre(quartos, numero, quarto.id)
      const hoje = hojeISO()
      const grupos = (await reservas.listar())
        .filter(r => r.quartoId === quarto.id && r.situacao !== 'Cancelada' && r.saida > hoje).map(r => r.pessoas)
      const maiorGrupo = Math.max(0, ...grupos)
      if (Number(capacidade) < maiorGrupo) {
        throw new Error(`O quarto tem reserva ativa para ${maiorGrupo} pessoas. A capacidade deve ser pelo menos ${maiorGrupo}`)
      }
      Object.assign(quarto, { andarId: andar.id, numero: identificacao, capacidade: Number(capacidade), diaria: Number(diaria) })
      return comAndar(quarto, andares)
    },

    /** Reservas, mesmo canceladas, continuam consultáveis e impedem a exclusão. */
    async excluir(id) {
      const { quartos } = await carregar()
      const quarto = buscarQuarto(quartos, id)
      if ((await reservas.listar()).some(r => r.quartoId === quarto.id)) {
        throw new Error(`O quarto ${quarto.numero} tem reservas registradas e não pode ser excluído`)
      }
      quartos.splice(quartos.indexOf(quarto), 1)
    },

    /** Quartos que comportam o grupo e não têm reserva vigente em nenhuma noite de [entrada, saída). */
    async buscarDisponiveis({ entrada, saida, pessoas, ignorarReserva }) {
      const erro = validarBusca({ entrada, saida, pessoas })
      if (erro) throw new Error(erro)
      const { andares, quartos } = await carregar()
      const ocupadas = (await reservas.listar())
        .filter(r => r.situacao !== 'Cancelada' && r.id !== Number(ignorarReserva) && r.entrada < saida && r.saida > entrada)
        .map(r => r.quartoId)
      return quartos.filter(q => q.capacidade >= Number(pessoas) && !ocupadas.includes(q.id))
        .map(q => comAndar(q, andares)).sort(ordenar)
    },
  }
}
