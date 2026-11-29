import assert from 'node:assert/strict'
import test from 'node:test'
import { criarQuartosHttp } from '../features/quartos/quartosHttp.js'
import { criarEstruturaHttp } from './estruturaHttp.js'
import { criarRepositorios } from './repositorios.js'
import { criarReservasHttp } from './reservasHttp.js'

/** fetch falso que registra as chamadas e responde com `corpo`. */
function fetchFalso(corpo, { ok = true, status = 200 } = {}) {
  const chamadas = []
  const fetchApi = async (url, opcoes = {}) => {
    chamadas.push({ url, metodo: opcoes.method ?? 'GET', corpo: opcoes.body && JSON.parse(opcoes.body) })
    return { ok, status, json: async () => (typeof corpo === 'function' ? corpo(url) : corpo) }
  }
  return { fetchApi, chamadas }
}

const RESERVA_API = {
  id: 7, nomeHospede: 'Ana Souza', quartoId: 3, quartoIdentificacao: '103', andarNumero: 1,
  dataEntrada: '2026-11-28', dataSaida: '2026-12-02', quantidadePessoas: 3,
  valorDiaria: 320, quantidadeDiarias: 4, valorTotal: 1280, situacao: 'EM_ANDAMENTO',
}

test('cria a reserva enviando os campos no formato da API', async () => {
  const { fetchApi, chamadas } = fetchFalso({ ...RESERVA_API, situacao: 'CONFIRMADA' })
  const criada = await criarReservasHttp(fetchApi).criar({
    hospede: ' Ana Souza ', quartoId: 3, entrada: '2026-11-28', saida: '2026-12-02', pessoas: 3, diaria: 320,
  })

  assert.deepEqual(chamadas, [{
    url: '/api/reservas', metodo: 'POST',
    corpo: { nomeHospede: 'Ana Souza', quartoId: 3, dataEntrada: '2026-11-28', dataSaida: '2026-12-02', quantidadePessoas: 3, valorDiaria: 320 },
  }])
  assert.equal(criada.hospede, 'Ana Souza')
  assert.equal(criada.situacao, 'Vigente')
})

test('edita a reserva com PUT no identificador', async () => {
  const { fetchApi, chamadas } = fetchFalso(RESERVA_API)
  await criarReservasHttp(fetchApi).editar(7, {
    hospede: 'Ana Souza', quartoId: 3, entrada: '2026-11-28', saida: '2026-12-03', pessoas: 3, diaria: 320,
  })
  assert.equal(chamadas[0].url, '/api/reservas/7')
  assert.equal(chamadas[0].metodo, 'PUT')
  assert.equal(chamadas[0].corpo.dataSaida, '2026-12-03')
})

test('a recusa da API vira erro com a mensagem, para o formulário mostrar o motivo', async () => {
  const { fetchApi } = fetchFalso({ mensagem: 'O quarto 103 já está reservado' }, { ok: false, status: 409 })
  await assert.rejects(criarReservasHttp(fetchApi).criar({ hospede: 'Ana', quartoId: 3 }), { message: 'O quarto 103 já está reservado' })
})

test('lista as reservas do período pela rota do mapa e converte a situação', async () => {
  const { fetchApi, chamadas } = fetchFalso([RESERVA_API])
  const [reserva] = await criarReservasHttp(fetchApi).listarPeriodo({ inicio: '2026-11-27', fim: '2026-12-04', andarId: 1 })
  assert.equal(chamadas[0].url, '/api/mapa/reservas?inicio=2026-11-27&fim=2026-12-04&andarId=1')
  assert.equal(reserva.situacao, 'Em andamento')
  assert.equal(reserva.quartoId, 3)
})

test('sem andar, o período vale para o hotel todo', async () => {
  const { fetchApi, chamadas } = fetchFalso([])
  await criarReservasHttp(fetchApi).listarPeriodo({ inicio: '2026-11-27', fim: '2026-12-04' })
  assert.equal(chamadas[0].url, '/api/mapa/reservas?inicio=2026-11-27&fim=2026-12-04')
})

test('a estrutura usa os quartos da API e deriva os andares deles, sem repetir e em ordem', async () => {
  const { fetchApi } = fetchFalso([
    { id: 9, andarId: 2, andarNumero: 2, identificacao: '201', capacidade: 2, valorDiariaPadrao: 190 },
    { id: 4, andarId: 1, andarNumero: 1, identificacao: '101', capacidade: 2, valorDiariaPadrao: 180 },
    { id: 5, andarId: 1, andarNumero: 1, identificacao: '102', capacidade: 3, valorDiariaPadrao: 220 },
  ])
  const { andares, quartos } = await criarEstruturaHttp(fetchApi).listar()
  assert.deepEqual(andares, [{ id: 1, numero: 1 }, { id: 2, numero: 2 }])
  assert.deepEqual(quartos.map(q => [q.id, q.andarId, q.numero, q.diaria]), [[9, 2, '201', 190], [4, 1, '101', 180], [5, 1, '102', 220]])
})

test('a disponibilidade na edição pede à API para ignorar a própria reserva', async () => {
  const { fetchApi, chamadas } = fetchFalso([])
  await criarQuartosHttp(fetchApi).buscarDisponiveis({ entrada: '2026-11-28', saida: '2026-11-30', pessoas: 2, ignorarReserva: 7 })
  assert.equal(chamadas[0].url, '/api/quartos/disponiveis?entrada=2026-11-28&saida=2026-11-30&pessoas=2&ignorarReserva=7')
})

test('por padrão a aplicação usa a API; VITE_FONTE=mock usa os dados de demonstração', () => {
  const api = criarRepositorios('api')
  const mock = criarRepositorios('mock')
  for (const repositorios of [api, mock]) {
    for (const metodo of ['criar', 'editar', 'listarPeriodo', 'buscarPorNome', 'detalhar', 'cancelar']) {
      assert.equal(typeof repositorios.reservas[metodo], 'function', metodo)
    }
    assert.equal(typeof repositorios.estrutura.listar, 'function')
    assert.equal(typeof repositorios.quartos.buscarDisponiveis, 'function')
  }
  assert.equal(api.fonte, 'api')
  assert.equal(mock.fonte, 'mock')
  assert.equal(criarRepositorios(undefined).fonte, 'api')
})

test('a estrutura busca os andares ordenados e os quartos da API', async () => {
  const { fetchApi, chamadas } = fetchFalso(url => {
    if (url.startsWith('/api/andares')) {
      return [{ id: 20, numero: 2 }, { id: 10, numero: 1 }]
    }
    return [
      { id: 9, andarId: 20, andarNumero: 2, identificacao: '201', capacidade: 2, valorDiariaPadrao: 190 },
      { id: 4, andarId: 10, andarNumero: 1, identificacao: '101', capacidade: 2, valorDiariaPadrao: 180 },
    ]
  })
  const { andares, quartos } = await criarEstruturaHttp(fetchApi).listar()
  assert.deepEqual(andares, [{ id: 10, numero: 1 }, { id: 20, numero: 2 }])
  assert.equal(quartos.length, 2)
  assert.ok(chamadas.some(c => c.url === '/api/andares'))
  assert.ok(chamadas.some(c => c.url === '/api/quartos'))
})