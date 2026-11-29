import { keepPreviousData, queryOptions } from '@tanstack/react-query'

// Busca por prefixo genérica, para qualquer lista cujo servidor responda a `LIKE 'termo%'`
// (reservas por hóspede, hóspedes, quartos...). Tudo que começa com "mari" também começa com "mar",
// então o resultado de um prefixo em cache já contém a resposta de qualquer termo mais longo:
// basta filtrá-lo no navegador, sem nova chamada, enquanto ele estiver fresco.

export const normalizarTermo = texto => (texto ?? '').trim().toLocaleLowerCase('pt-BR')

export function filtrarPorPrefixo(itens, termo, textoDe) {
  return itens.filter(item => normalizarTermo(textoDe(item)).startsWith(termo))
}

/**
 * Maior prefixo de `termo` já buscado com sucesso sob `chave` e não invalidado.
 * Devolve `{ termo, dados, atualizadoEm }` ou undefined.
 */
export function prefixoEmCache(queryClient, chave, termo) {
  let melhor
  for (const consulta of queryClient.getQueryCache().findAll({ queryKey: chave })) {
    const anterior = consulta.queryKey[chave.length]
    const { data, status, isInvalidated, dataUpdatedAt } = consulta.state
    const serve = typeof anterior === 'string' && anterior !== '' && anterior !== termo && termo.startsWith(anterior)
      && status === 'success' && !isInvalidated && Array.isArray(data)
    if (serve && (!melhor || anterior.length > melhor.termo.length)) {
      melhor = { termo: anterior, dados: data, atualizadoEm: dataUpdatedAt }
    }
  }
  return melhor
}

/**
 * Opções do TanStack Query para uma busca por prefixo.
 * - `chave`: início da queryKey, ex. ['reservas', 'busca']. Invalidar ['reservas'] limpa as buscas.
 * - `buscar(termo, { signal })`: chamada ao servidor; recebe o termo normalizado e o signal de cancelamento.
 * - `textoDe(item)`: texto comparado com o prefixo ao filtrar o cache.
 */
export function consultaPorPrefixo({ chave, buscar, textoDe, termo: texto, queryClient, staleTime = 30_000, minimo = 1 }) {
  const termo = normalizarTermo(texto)
  const prefixo = () => prefixoEmCache(queryClient, chave, termo)
  return queryOptions({
    queryKey: [...chave, termo],
    queryFn: ({ signal }) => buscar(termo, { signal }),
    enabled: termo.length >= minimo,
    staleTime,
    // Mantém a lista anterior na tela enquanto a nova chega, sem piscar o estado vazio.
    placeholderData: keepPreviousData,
    // Com a data do prefixo, o staleTime decide: fresco evita a chamada; vencido mostra o filtro e atualiza.
    initialData: () => {
      const encontrado = prefixo()
      return encontrado && filtrarPorPrefixo(encontrado.dados, termo, textoDe)
    },
    initialDataUpdatedAt: () => prefixo()?.atualizadoEm,
  })
}
