import assert from 'node:assert/strict'
import test from 'node:test'
import { QueryClient } from '@tanstack/react-query'
import { consultaPorPrefixo, filtrarPorPrefixo, normalizarTermo, prefixoEmCache } from './buscaPorPrefixo.js'

const HOSPEDES = ['Marina Costa', 'Mariana Lima', 'Mário Reis', 'Ana Souza'].map((nome, i) => ({ id: i + 1, nome }))

/** Busca falsa que conta as chamadas, como faria o backend com LIKE 'termo%'. */
function criarBusca(itens = HOSPEDES) {
  const chamadas = []
  const buscar = async (termo, { signal } = {}) => {
    chamadas.push({ termo, signal })
    return itens.filter(item => normalizarTermo(item.nome).startsWith(termo))
  }
  return { buscar, chamadas }
}

const opcoes = (queryClient, buscar, termo, extra = {}) =>
  consultaPorPrefixo({ chave: ['hospedes', 'busca'], buscar, textoDe: h => h.nome, termo, queryClient, ...extra })

test('normaliza o termo: sem espaços nas pontas e em minúsculas', () => {
  assert.equal(normalizarTermo('  MARina '), 'marina')
  assert.equal(normalizarTermo(undefined), '')
})

test('filtra pelo início do texto, sem diferenciar maiúsculas', () => {
  assert.deepEqual(filtrarPorPrefixo(HOSPEDES, 'mari', h => h.nome).map(h => h.nome), ['Marina Costa', 'Mariana Lima'])
  assert.deepEqual(filtrarPorPrefixo(HOSPEDES, 'costa', h => h.nome), [])
})

test('a chave usa o termo normalizado, para "Mar" e "mar" dividirem o cache', () => {
  const queryClient = new QueryClient()
  const { buscar } = criarBusca()
  assert.deepEqual(opcoes(queryClient, buscar, ' Mar ').queryKey, ['hospedes', 'busca', 'mar'])
  assert.deepEqual(opcoes(queryClient, buscar, 'mar').queryKey, ['hospedes', 'busca', 'mar'])
})

test('não busca com o campo vazio nem abaixo do mínimo de letras', () => {
  const queryClient = new QueryClient()
  const { buscar } = criarBusca()
  assert.equal(opcoes(queryClient, buscar, '   ').enabled, false)
  assert.equal(opcoes(queryClient, buscar, 'm', { minimo: 2 }).enabled, false)
  assert.equal(opcoes(queryClient, buscar, 'ma', { minimo: 2 }).enabled, true)
})

test('repassa o termo normalizado e o signal de cancelamento à busca', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, ' MAR '))
  assert.equal(chamadas[0].termo, 'mar')
  assert.ok(chamadas[0].signal instanceof AbortSignal)
})

test('termos mais longos são filtrados do cache do prefixo, sem nova chamada', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()

  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  const mari = await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mari'))
  const marin = await queryClient.fetchQuery(opcoes(queryClient, buscar, 'Marin'))

  assert.deepEqual(chamadas.map(c => c.termo), ['mar'])
  assert.deepEqual(mari.map(h => h.nome), ['Marina Costa', 'Mariana Lima'])
  assert.deepEqual(marin.map(h => h.nome), ['Marina Costa'])
})

test('usa o prefixo mais longo disponível no cache', async () => {
  const queryClient = new QueryClient()
  const { buscar } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'm'))
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'ma'))
  assert.equal(prefixoEmCache(queryClient, ['hospedes', 'busca'], 'mari').termo, 'ma')
})

test('apagar letras reaproveita o termo curto já buscado', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mari'))
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  assert.equal(chamadas.length, 1)
})

test('um termo que não começa com nada em cache vai ao servidor', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  const ana = await queryClient.fetchQuery(opcoes(queryClient, buscar, 'an'))
  assert.deepEqual(chamadas.map(c => c.termo), ['mar', 'an'])
  assert.deepEqual(ana.map(h => h.nome), ['Ana Souza'])
})

test('um prefixo vencido não evita a chamada', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar', { staleTime: 0 }))
  await new Promise(resolve => setTimeout(resolve, 5))
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mari', { staleTime: 0 }))
  assert.deepEqual(chamadas.map(c => c.termo), ['mar', 'mari'])
})

test('depois de uma invalidação, o prefixo deixa de ser usado e a busca volta ao servidor', async () => {
  const queryClient = new QueryClient()
  const { buscar, chamadas } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  await queryClient.invalidateQueries({ queryKey: ['hospedes'] })
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mari'))
  assert.deepEqual(chamadas.map(c => c.termo), ['mar', 'mari'])
})

test('buscas de chaves diferentes não se misturam', async () => {
  const queryClient = new QueryClient()
  const { buscar } = criarBusca()
  await queryClient.fetchQuery(opcoes(queryClient, buscar, 'mar'))
  assert.equal(prefixoEmCache(queryClient, ['quartos', 'busca'], 'mari'), undefined)
})
