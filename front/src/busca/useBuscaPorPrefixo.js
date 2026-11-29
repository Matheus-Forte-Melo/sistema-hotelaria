import { useEffect, useState } from 'react'
import { useQuery, useQueryClient } from '@tanstack/react-query'
import { consultaPorPrefixo, normalizarTermo } from './buscaPorPrefixo'

/** Devolve `valor` só depois de `atraso` ms sem mudanças. Apagar o campo vale na hora. */
export function useValorAtrasado(valor, atraso) {
  const [atrasado, setAtrasado] = useState(valor)
  useEffect(() => {
    if (!normalizarTermo(valor)) { setAtrasado(valor); return undefined }
    const espera = setTimeout(() => setAtrasado(valor), atraso)
    return () => clearTimeout(espera)
  }, [valor, atraso])
  return atrasado
}

/**
 * Busca por prefixo enquanto se digita, para qualquer lista: veja `consultaPorPrefixo`.
 * Recebe `texto` (o que está no campo) e espera `atraso` ms antes de consultar.
 */
export function useBuscaPorPrefixo({ chave, buscar, textoDe, texto, atraso = 250, minimo = 1, staleTime }) {
  const queryClient = useQueryClient()
  const atrasado = useValorAtrasado(texto, atraso)
  const opcoes = consultaPorPrefixo({ chave, buscar, textoDe, termo: atrasado, queryClient, minimo, staleTime })
  const consulta = useQuery(opcoes)
  const termo = normalizarTermo(atrasado)
  const ativa = opcoes.enabled
  return {
    termo,
    ativa,
    itens: ativa ? consulta.data ?? [] : [],
    digitando: normalizarTermo(texto) !== termo,
    buscando: ativa && consulta.isFetching,
    carregando: ativa && consulta.isLoading,
    desatualizada: consulta.isPlaceholderData,
    erro: consulta.isError,
    mensagemErro: consulta.error?.message,
  }
}
