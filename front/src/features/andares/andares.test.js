import assert from 'node:assert/strict'
import test from 'node:test'
import { QueryClient } from '@tanstack/react-query'
import { criarRepositoriosMock } from '../../data/mockRepositories.js'
import { mutacaoCadastrarAndar } from './consultas.js'

test('cadastra andar no mock em ordem numérica e rejeita duplicado', async () => {
  const repositorios = criarRepositoriosMock()
  const criado = await repositorios.estrutura.cadastrarAndar(3)
  assert.equal(criado.numero, 3)

  const { andares } = await repositorios.estrutura.listar()
  assert.deepEqual(andares.map(a => a.numero), [1, 2, 3])

  await assert.rejects(repositorios.estrutura.cadastrarAndar(3), /duplicado|já existe/i)
})

test('mutação de cadastrar andar invalida estrutura e quartos', async () => {
  const cliente = new QueryClient()
  const repositorios = criarRepositoriosMock()
  try {
    cliente.setQueryData(['estrutura'], { andares: [], quartos: [] })
    cliente.setQueryData(['quartos', null], [])

    const mutacao = cliente.getMutationCache().build(cliente, mutacaoCadastrarAndar(repositorios, cliente))
    await mutacao.execute(4)

    assert.equal(cliente.getQueryState(['estrutura']).isInvalidated, true)
    assert.equal(cliente.getQueryState(['quartos', null]).isInvalidated, true)
  } finally {
    cliente.clear()
  }
})