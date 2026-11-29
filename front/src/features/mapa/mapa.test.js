import assert from 'node:assert/strict'
import test from 'node:test'
import {
  fluxoDoDia, formatarDataLonga, hojeISO, janelaDaReserva, janelaDeNoites, linhaDoQuarto, ocupacaoPorNoite, quartosDoAndar,
  ocupaQuarto, reservaNaNoite, rotuloNoite, somarDias,
} from './mapa.js'

const quartos = [
  { id: 1, andarId: 1, numero: '101', capacidade: 2, diaria: 180 },
  { id: 2, andarId: 1, numero: '102', capacidade: 3, diaria: 220 },
  { id: 3, andarId: 2, numero: '201', capacidade: 2, diaria: 190 },
]
const reserva = (id, quartoId, entrada, saida, situacao = 'Vigente') =>
  ({ id, quartoId, hospede: `Hóspede ${id}`, entrada, saida, pessoas: 2, diaria: 180, situacao })

test('soma dias atravessando o fim do mês', () => {
  assert.equal(somarDias('2026-11-29', 3), '2026-12-02')
  assert.equal(somarDias('2026-12-01', -1), '2026-11-30')
})

test('usa a data local de hoje no formato AAAA-MM-DD', () => {
  assert.equal(hojeISO(new Date(2026, 10, 9, 23, 30)), '2026-11-09')
})

test('a janela mostra duas noites antes da consultada e sete no total', () => {
  assert.deepEqual(janelaDeNoites('2026-11-29'), [
    '2026-11-27', '2026-11-28', '2026-11-29', '2026-11-30', '2026-12-01', '2026-12-02', '2026-12-03',
  ])
})

test('a noite da entrada está ocupada e a noite da saída fica livre', () => {
  const reservas = [reserva(1, 1, '2026-11-10', '2026-11-12'), reserva(2, 1, '2026-11-12', '2026-11-14')]
  assert.equal(reservaNaNoite(reservas, 1, '2026-11-11').id, 1)
  assert.equal(reservaNaNoite(reservas, 1, '2026-11-12').id, 2)
  assert.equal(reservaNaNoite(reservas, 1, '2026-11-14'), null)
})

test('reservas canceladas não ocupam a noite', () => {
  assert.equal(reservaNaNoite([reserva(1, 1, '2026-11-10', '2026-11-12', 'Cancelada')], 1, '2026-11-10'), null)
})

test('filtra os quartos pelo andar, ou mantém todos sem andar escolhido', () => {
  assert.deepEqual(quartosDoAndar(quartos, 1).map(q => q.numero), ['101', '102'])
  assert.equal(quartosDoAndar(quartos, null).length, 3)
})

test('o fluxo do dia separa quem chega, quem pernoita e quem sai', () => {
  const reservas = [
    reserva(1, 1, '2026-11-27', '2026-11-29'),
    reserva(2, 1, '2026-11-29', '2026-12-01'),
    reserva(3, 2, '2026-11-28', '2026-11-30'),
    reserva(4, 2, '2026-11-29', '2026-11-30', 'Cancelada'),
    reserva(5, 3, '2026-11-29', '2026-11-30'),
  ]
  const fluxo = fluxoDoDia(quartosDoAndar(quartos, 1), reservas, '2026-11-29')
  assert.deepEqual(fluxo.chegam.map(r => r.id), [2])
  assert.deepEqual(fluxo.saem.map(r => r.id), [1])
  assert.equal(fluxo.pernoitam, 2)
  assert.equal(fluxo.total, 2)
  assert.equal(fluxo.livres, 0)
  assert.equal(fluxo.ocupacao, 100)
})

test('o fluxo de um andar sem quartos não divide por zero', () => {
  assert.deepEqual(fluxoDoDia([], [], '2026-11-29'),
    { chegam: [], saem: [], pernoitam: 0, total: 0, livres: 0, ocupacao: 0 })
})

test('conta os quartos ocupados em cada noite da janela', () => {
  const reservas = [reserva(1, 1, '2026-11-28', '2026-11-30'), reserva(2, 2, '2026-11-29', '2026-11-30')]
  assert.deepEqual(ocupacaoPorNoite(quartos, reservas, ['2026-11-28', '2026-11-29', '2026-11-30']), [
    { noite: '2026-11-28', ocupados: 1, total: 3 },
    { noite: '2026-11-29', ocupados: 2, total: 3 },
    { noite: '2026-11-30', ocupados: 0, total: 3 },
  ])
})

test('a linha do quarto marca o começo e o fim de cada barra de reserva', () => {
  const reservas = [reserva(1, 1, '2026-11-26', '2026-11-29'), reserva(2, 1, '2026-11-29', '2026-11-30')]
  const linha = linhaDoQuarto(reservas, 1, ['2026-11-27', '2026-11-28', '2026-11-29', '2026-11-30'])
  assert.deepEqual(linha.map(c => [c.reserva?.id ?? null, c.inicio, c.fim]), [
    [1, true, false], // começou antes da janela: a barra abre na primeira coluna
    [1, false, true],
    [2, true, true],
    [null, false, false],
  ])
})

test('rótulos de data em português', () => {
  assert.deepEqual(rotuloNoite('2026-11-29'), { semana: 'Dom', dia: '29 nov' })
  assert.equal(formatarDataLonga('2026-12-01'), 'Terça-feira, 1 de dezembro')
})

test('a janela da reserva cobre a estadia com uma noite antes e a noite da saída', () => {
  assert.deepEqual(janelaDaReserva(reserva(1, 1, '2026-11-25', '2026-11-28'), { minimo: 0 }),
    ['2026-11-24', '2026-11-25', '2026-11-26', '2026-11-27', '2026-11-28'])
})

test('estadias curtas ficam centralizadas: as noites que faltam se dividem antes e depois', () => {
  const janela = janelaDaReserva(reserva(1, 1, '2026-11-29', '2026-11-30'))
  assert.deepEqual(janela, ['2026-11-26', '2026-11-27', '2026-11-28', '2026-11-29', '2026-11-30', '2026-12-01', '2026-12-02'])
  assert.equal(janela.indexOf('2026-11-29'), 3, 'a única noite da estadia fica na coluna do meio')
})

test('com folga ímpar, a estadia continua no centro', () => {
  const janela = janelaDaReserva(reserva(1, 1, '2026-11-29', '2026-12-01'))
  assert.equal(janela.length, 7)
  assert.deepEqual([janela.indexOf('2026-11-29'), janela.length - 1 - janela.indexOf('2026-11-30')], [2, 3])
})

test('estadias longas mostram todas as noites', () => {
  assert.equal(janelaDaReserva(reserva(1, 1, '2026-11-01', '2026-11-15')).length, 16)
})

test('reservas em andamento ocupam o quarto; canceladas e finalizadas não', () => {
  const reservas = [
    { ...reserva(1, 1, '2026-11-28', '2026-11-30'), situacao: 'Em andamento' },
    reserva(2, 2, '2026-11-28', '2026-11-30', 'Finalizada'),
    reserva(3, 3, '2026-11-28', '2026-11-30', 'Cancelada'),
  ]
  assert.equal(ocupaQuarto(reservas[0]), true)
  assert.equal(reservaNaNoite(reservas, 1, '2026-11-29').id, 1)
  assert.equal(reservaNaNoite(reservas, 2, '2026-11-29'), null)
  assert.equal(fluxoDoDia(quartos, reservas, '2026-11-30').saem.length, 1)
})
