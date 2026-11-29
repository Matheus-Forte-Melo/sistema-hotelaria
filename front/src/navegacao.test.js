import assert from 'node:assert/strict'
import test from 'node:test'
import { hrefPara, lerRota } from './navegacao.js'

test('sem hash, a recepção abre no mapa', () => {
  assert.deepEqual(lerRota(''), { pagina: 'mapa', params: {} })
  assert.deepEqual(lerRota('#'), { pagina: 'mapa', params: {} })
})

test('lê a página e os parâmetros do hash', () => {
  assert.deepEqual(lerRota('#reservas?nome=Ana%20Souza&reserva=7'),
    { pagina: 'reservas', params: { nome: 'Ana Souza', reserva: '7' } })
  assert.deepEqual(lerRota('#nova'), { pagina: 'nova', params: {} })
})

test('uma página desconhecida volta para o mapa', () => {
  assert.deepEqual(lerRota('#formulario'), { pagina: 'mapa', params: {} })
})

test('monta o link ignorando parâmetros vazios', () => {
  assert.equal(hrefPara('reservas', { nome: 'Ana Souza', reserva: 7, vazio: '' }), '#reservas?nome=Ana+Souza&reserva=7')
  assert.equal(hrefPara('mapa'), '#mapa')
})

test('o link montado é lido de volta sem perdas', () => {
  assert.deepEqual(lerRota(hrefPara('nova', { reserva: 3 })), { pagina: 'nova', params: { reserva: '3' } })
})
