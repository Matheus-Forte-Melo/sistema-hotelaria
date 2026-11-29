// Regras do mapa temporal e do fluxo do dia (issue #10), separadas dos componentes para os testes.
// Usa a mesma convenção de pernoite do backend: a noite da entrada está ocupada e a da saída fica livre.
// Datas em AAAA-MM-DD podem ser comparadas como texto.

const MS_POR_DIA = 24 * 60 * 60 * 1000
const SEMANA = ['Dom', 'Seg', 'Ter', 'Qua', 'Qui', 'Sex', 'Sáb']
const SEMANA_LONGA = ['Domingo', 'Segunda-feira', 'Terça-feira', 'Quarta-feira', 'Quinta-feira', 'Sexta-feira', 'Sábado']
const MESES = ['jan', 'fev', 'mar', 'abr', 'mai', 'jun', 'jul', 'ago', 'set', 'out', 'nov', 'dez']
const MESES_LONGOS = ['janeiro', 'fevereiro', 'março', 'abril', 'maio', 'junho', 'julho', 'agosto', 'setembro',
  'outubro', 'novembro', 'dezembro']

const paraUTC = iso => {
  const [ano, mes, dia] = iso.split('-').map(Number)
  return new Date(Date.UTC(ano, mes - 1, dia))
}
const doUTC = data => data.toISOString().slice(0, 10)
const doisDigitos = n => String(n).padStart(2, '0')

export const hojeISO = (agora = new Date()) =>
  `${agora.getFullYear()}-${doisDigitos(agora.getMonth() + 1)}-${doisDigitos(agora.getDate())}`

export const somarDias = (iso, dias) => doUTC(new Date(paraUTC(iso).getTime() + dias * MS_POR_DIA))

/** Noites exibidas na grade: algumas antes da consultada, para mostrar quem já está hospedado. */
export function janelaDeNoites(noite, { antes = 2, total = 7 } = {}) {
  return Array.from({ length: total }, (_, i) => somarDias(noite, i - antes))
}

/**
 * Noites para mostrar uma reserva centralizada: todas as noites da estadia, com ao menos uma de folga
 * de cada lado, completando `minimo` com o mesmo número de noites antes e depois (a sobra vai para depois).
 */
export function janelaDaReserva({ entrada, saida }, { minimo = 7 } = {}) {
  const estadia = Math.round((paraUTC(saida) - paraUTC(entrada)) / MS_POR_DIA)
  const total = Math.max(minimo, estadia + 2)
  const antes = Math.floor((total - estadia) / 2)
  return Array.from({ length: total }, (_, i) => somarDias(entrada, i - antes))
}

/** Situações que ocupam o quarto, como no backend: confirmada (Vigente) ou em andamento. */
export const SITUACOES_QUE_OCUPAM = ['Vigente', 'Em andamento']
export const ocupaQuarto = reserva => SITUACOES_QUE_OCUPAM.includes(reserva.situacao)

export const quartosDoAndar = (quartos, andarId) =>
  andarId == null ? quartos : quartos.filter(quarto => quarto.andarId === andarId)

/** Reserva vigente que ocupa o quarto na noite informada, ou null. */
export function reservaNaNoite(reservas, quartoId, noite) {
  return reservas.find(r => ocupaQuarto(r) && r.quartoId === quartoId
    && r.entrada <= noite && noite < r.saida) ?? null
}

/** Quem chega, quantos quartos pernoitam ocupados e quem sai na data, considerando só os quartos informados. */
export function fluxoDoDia(quartos, reservas, noite) {
  const ids = new Set(quartos.map(quarto => quarto.id))
  const vigentes = reservas.filter(r => ocupaQuarto(r) && ids.has(r.quartoId))
  const pernoitam = quartos.filter(quarto => reservaNaNoite(vigentes, quarto.id, noite)).length
  const total = quartos.length
  return {
    chegam: vigentes.filter(r => r.entrada === noite),
    saem: vigentes.filter(r => r.saida === noite),
    pernoitam,
    total,
    livres: total - pernoitam,
    ocupacao: total ? Math.round(pernoitam / total * 100) : 0,
  }
}

export function ocupacaoPorNoite(quartos, reservas, noites) {
  return noites.map(noite => ({
    noite,
    ocupados: quartos.filter(quarto => reservaNaNoite(reservas, quarto.id, noite)).length,
    total: quartos.length,
  }))
}

/** Uma célula por noite. `inicio` e `fim` indicam onde a barra da reserva arredonda os cantos. */
export function linhaDoQuarto(reservas, quartoId, noites) {
  return noites.map((noite, i) => {
    const reserva = reservaNaNoite(reservas, quartoId, noite)
    if (!reserva) return { noite, reserva: null, inicio: false, fim: false }
    return {
      noite,
      reserva,
      inicio: i === 0 || noite === reserva.entrada,
      fim: i === noites.length - 1 || noite === somarDias(reserva.saida, -1),
    }
  })
}

export function rotuloNoite(iso) {
  const data = paraUTC(iso)
  return { semana: SEMANA[data.getUTCDay()], dia: `${data.getUTCDate()} ${MESES[data.getUTCMonth()]}` }
}

export function formatarDataLonga(iso) {
  const data = paraUTC(iso)
  return `${SEMANA_LONGA[data.getUTCDay()]}, ${data.getUTCDate()} de ${MESES_LONGOS[data.getUTCMonth()]}`
}
