import { mutationOptions } from '@tanstack/react-query'

export const consultasAfetadasPorAndar = [['estrutura'], ['quartos']]

export function mutacaoCadastrarAndar(repositories, queryClient) {
  return mutationOptions({
    mutationFn: numero => repositories.estrutura.cadastrarAndar(numero),
    onSuccess: () => Promise.all(
      consultasAfetadasPorAndar.map(queryKey => queryClient.invalidateQueries({ queryKey })),
    ),
  })
}