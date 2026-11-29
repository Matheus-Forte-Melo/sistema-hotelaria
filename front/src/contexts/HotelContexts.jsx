import { createContext, useContext } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import {
  consultaEstrutura, consultaReserva, consultaReservasNoPeriodo, mutacaoCancelarReserva, mutacaoSalvarReserva,
} from '../data/consultas'

const RepositoriosContext = createContext(null)

export function HotelProvider({ repositories, children }) {
  return <RepositoriosContext.Provider value={repositories}>{children}</RepositoriosContext.Provider>
}

/** Repositórios injetados no HotelProvider, para os hooks das features. */
export function useRepositorios() {
  return useContext(RepositoriosContext)
}

function useLista(opcoes) {
  const { data, isPending, isError } = useQuery(opcoes)
  return { dados: data, carregando: isPending, erro: isError }
}

// Para consultas que só rodam sob demanda: desativadas, não contam como carregando.
function useConsultaSobDemanda(opcoes) {
  const { data, isLoading, isError, error } = useQuery(opcoes)
  return { dados: data, carregando: isLoading, erro: isError, mensagemErro: error?.message }
}

export function useEstrutura() {
  const repositories = useContext(RepositoriosContext)
  return useLista(consultaEstrutura(repositories))
}

/** Reservas que ocupam alguma noite de [inicio, fim). Mantém a lista anterior enquanto a nova janela chega. */
export function useReservasNoPeriodo(periodo) {
  const repositories = useContext(RepositoriosContext)
  return useConsultaSobDemanda(consultaReservasNoPeriodo(repositories, periodo))
}

/**
 * Cria ou edita uma reserva: `salvar({ pedido })` cria e `salvar({ id, pedido })` edita.
 * `erro` traz a mensagem da recusa para a tela exibir como motivo.
 */
export function useSalvarReserva() {
  const repositories = useContext(RepositoriosContext)
  const queryClient = useQueryClient()
  const mutacao = useMutation(mutacaoSalvarReserva(repositories, queryClient))
  return {
    salvar: mutacao.mutate,
    salvando: mutacao.isPending,
    erro: mutacao.error?.message ?? null,
    reiniciar: mutacao.reset,
  }
}

export function useReserva(id) {
  const repositories = useContext(RepositoriosContext)
  return useConsultaSobDemanda(consultaReserva(repositories, id))
}

export function useCancelarReserva() {
  const repositories = useContext(RepositoriosContext)
  const queryClient = useQueryClient()
  return useMutation(mutacaoCancelarReserva(repositories, queryClient))
}
