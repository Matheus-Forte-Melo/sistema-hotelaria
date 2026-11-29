import assert from 'node:assert/strict'
import test from 'node:test'
import { QueryClient } from '@tanstack/react-query'
import { consultaEstrutura, consultaReservasNoPeriodo } from './consultas.js'
import { mockRepositories } from './mockRepositories.js'

test('consulta a estrutura e as reservas do período da fonte injetada, cada uma na sua chave', async () => {
  const cliente = new QueryClient()
  const pedidos = []
  const repositorios = {
    ...mockRepositories,
    reservas: { async listarPeriodo(periodo) { pedidos.push(periodo); return [{ id: 42, hospede: 'Ana' }] } },
  }
  const periodo = { inicio: '2026-11-27', fim: '2026-12-04' }
  try {
    const estrutura = await cliente.fetchQuery(consultaEstrutura(repositorios))
    const reservas = await cliente.fetchQuery(consultaReservasNoPeriodo(repositorios, periodo))
    assert.equal(estrutura.andares[0].numero, 1)
    assert.deepEqual(reservas, [{ id: 42, hospede: 'Ana' }])
    assert.deepEqual(pedidos, [{ inicio: '2026-11-27', fim: '2026-12-04', andarId: null }])
    assert.deepEqual(cliente.getQueryData(['reservas', 'periodo', '2026-11-27', '2026-12-04', null]), reservas)
  } finally {
    cliente.clear()
  }
})

test('o período só é consultado com início e fim', () => {
  assert.equal(consultaReservasNoPeriodo(mockRepositories, { inicio: undefined, fim: undefined }).enabled, false)
  assert.equal(consultaReservasNoPeriodo(mockRepositories, { inicio: '2026-11-27', fim: '2026-12-04' }).enabled, true)
})

test('as reservas do período do mock trazem só as que ocupam alguma noite, do andar pedido', async () => {
  const lista = await mockRepositories.reservas.listarPeriodo({ inicio: '2026-11-25', fim: '2026-11-27', andarId: 2 })
  assert.ok(lista.length > 0)
  assert.ok(lista.every(r => r.situacao !== 'Cancelada' && r.entrada < '2026-11-27' && r.saida > '2026-11-25'))
})
