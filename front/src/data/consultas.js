import { mutationOptions, queryOptions } from '@tanstack/react-query'

export function consultaEstrutura(repositories) {
  return queryOptions({
    queryKey: ['estrutura'],
    queryFn: () => repositories.estrutura.listar(),
  })
}

export function consultaReservas(repositories) {
  return queryOptions({
    queryKey: ['reservas'],
    queryFn: () => repositories.reservas.listar(),
  })
}

/** Consultas cujo resultado muda quando uma reserva é criada, editada ou cancelada. */
export const consultasAfetadasPorReserva = [['reservas'], ['disponibilidade'], ['mapa']]

/** Cria (sem `id`) ou edita (com `id`) uma reserva e atualiza as consultas afetadas. */
export function mutacaoSalvarReserva(repositories, queryClient) {
  return mutationOptions({
    mutationFn: ({ id, pedido }) => id == null
      ? repositories.reservas.criar(pedido)
      : repositories.reservas.editar(id, pedido),
    onSuccess: () => Promise.all(consultasAfetadasPorReserva
      .map(queryKey => queryClient.invalidateQueries({ queryKey }))),
  })
}

export function consultaBuscaReservas(repositories, nome) {
  const termo = nome.trim()
  return queryOptions({
    queryKey: ['reservas', 'busca', termo],
    queryFn: () => repositories.reservas.buscarPorNome(termo),
    enabled: termo.length > 0,
  })
}

export function consultaReserva(repositories, id) {
  return queryOptions({
    queryKey: ['reservas', 'detalhe', id],
    queryFn: () => repositories.reservas.detalhar(id),
    enabled: id != null,
  })
}

/** Após cancelar, a reserva sai da grade e libera o período: invalida reservas, disponibilidade e mapa. */
export function mutacaoCancelarReserva(repositories, queryClient) {
  return {
    mutationFn: ({ reservaId, motivo }) => repositories.reservas.cancelar(reservaId, motivo),
    onSuccess: reserva => {
      queryClient.setQueryData(['reservas', 'detalhe', reserva.id], reserva)
      return Promise.all(consultasAfetadasPorReserva
        .map(queryKey => queryClient.invalidateQueries({ queryKey })))
    },
  }
}
