// Estrutura do hotel (andares e quartos) pela API.
// Enquanto não existe GET /api/andares (issue #1), os andares são derivados dos quartos de GET /api/quartos:
// cada quarto traz andarId e andarNumero. Um andar sem quartos não aparece até a #1 entrar.
// Quando ela entrar, buscar /api/andares em `listar` e apagar `andaresDosQuartos`.
import { criarQuartosHttp } from '../features/quartos/quartosHttp.js'

export function andaresDosQuartos(quartos) {
  const porId = new Map(quartos.map(quarto => [quarto.andarId, { id: quarto.andarId, numero: quarto.andar }]))
  return [...porId.values()].sort((a, b) => a.numero - b.numero)
}

export function criarEstruturaHttp(fetchApi = (...args) => globalThis.fetch(...args)) {
  const quartos = criarQuartosHttp(fetchApi)
  return {
    async listar() {
      const lista = await quartos.listar()
      return { andares: andaresDosQuartos(lista), quartos: lista }
    },
  }
}
