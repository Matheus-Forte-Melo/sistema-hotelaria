import { queryOptions } from '@tanstack/react-query'

export function consultaQuartos(repositories, andarId) {
  return queryOptions({
    queryKey: ['quartos', andarId ?? null],
    queryFn: () => repositories.quartos.listar(andarId),
  })
}

/** Só consulta depois que a recepção pede uma busca válida (`filtro` diferente de null). */
export function consultaDisponibilidade(repositories, filtro) {
  return queryOptions({
    queryKey: ['disponibilidade', filtro?.entrada, filtro?.saida, filtro?.pessoas, filtro?.ignorarReserva ?? null],
    queryFn: () => repositories.quartos.buscarDisponiveis(filtro),
    enabled: filtro != null,
  })
}

const invalidar = (queryClient, chaves) => () =>
  Promise.all(chaves.map(chave => queryClient.invalidateQueries({ queryKey: [chave] })))

/** Um quarto novo muda a lista do andar, a busca, os totais da estrutura e a grade do mapa. */
export function mutacaoCadastrarQuarto(repositories, queryClient) {
  return {
    mutationFn: quarto => repositories.quartos.cadastrar(quarto),
    onSuccess: invalidar(queryClient, ['quartos', 'disponibilidade', 'estrutura', 'mapa']),
  }
}

/** Editar ou excluir também muda as reservas, que mostram o número e o andar do quarto. */
const AFETADAS_POR_QUARTO = ['quartos', 'disponibilidade', 'estrutura', 'mapa', 'reservas']

/** Recebe `{ id, andarId, numero, capacidade, diaria }`. */
export function mutacaoEditarQuarto(repositories, queryClient) {
  return {
    mutationFn: ({ id, ...quarto }) => repositories.quartos.editar(id, quarto),
    onSuccess: invalidar(queryClient, AFETADAS_POR_QUARTO),
  }
}

export function mutacaoExcluirQuarto(repositories, queryClient) {
  return {
    mutationFn: id => repositories.quartos.excluir(id),
    onSuccess: invalidar(queryClient, AFETADAS_POR_QUARTO),
  }
}
