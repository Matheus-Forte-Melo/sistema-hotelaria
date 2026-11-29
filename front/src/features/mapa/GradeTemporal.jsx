import { useEffect, useRef } from 'react'
import { formatarMoeda } from '../reservas/formulario/logicaFormulario'
import { hojeISO, linhaDoQuarto, ocupacaoPorNoite, rotuloNoite } from './mapa'

const pessoas = n => `${n} ${n === 1 ? 'pessoa' : 'pessoas'}`
const curta = iso => rotuloNoite(iso).dia
const descricao = (reserva, quarto) =>
  `${reserva.hospede}, quarto ${quarto.numero}, de ${curta(reserva.entrada)} a ${curta(reserva.saida)}`

function CabecalhoNoite({ noite, consultada, ocupados, total, onNoite }) {
  const { semana, dia } = rotuloNoite(noite)
  const conteudo = <>
    <span className="grade-semana">{semana}{noite === hojeISO() && ' · hoje'}</span>
    <strong>{dia}</strong>
    <span className="trilho"><span style={{ width: `${total ? ocupados / total * 100 : 0}%` }} /></span>
    <span className="grade-ocupacao">{ocupados}/{total}</span>
  </>
  if (!onNoite) return <div className="grade-noite" data-ativa={consultada || undefined}>{conteudo}</div>
  return <button type="button" className="grade-noite" aria-pressed={consultada} onClick={() => onNoite(noite)}
    aria-label={`Consultar a noite de ${dia}, ${ocupados} de ${total} quartos ocupados`}>{conteudo}</button>
}

/**
 * Grade do mapa temporal: quartos nas linhas, noites nas colunas, com a ocupação de cada noite no cabeçalho.
 * - `noite`: coluna consultada (opcional). `onNoite(noite)` torna o cabeçalho clicável.
 * - `selecionadaId` e `onEscolher(id)`: seleção de reserva pelas barras (opcional).
 * - `destaqueId`: reserva em destaque; as demais ficam esmaecidas e a barra destacada é centralizada na rolagem.
 */
export default function GradeTemporal({ quartos, reservas, noites, noite, selecionadaId, destaqueId, onNoite, onEscolher }) {
  const ocupacao = ocupacaoPorNoite(quartos, reservas, noites)
  const rolagem = useRef(null)

  // Em telas estreitas a grade rola na horizontal: leva a barra em destaque para o centro da área visível.
  useEffect(() => {
    const caixa = rolagem.current
    const barra = caixa?.querySelector('[data-destaque-barra]')
    if (!caixa || !barra) return
    const deslocamento = barra.offsetLeft - caixa.clientWidth / 2 + barra.offsetWidth / 2
    caixa.scrollLeft = Math.max(0, deslocamento)
  }, [destaqueId, noites])

  return <div className="grade-rolagem" ref={rolagem}>
    <div className="grade" style={{ '--noites': noites.length }} data-com-destaque={destaqueId != null || undefined}>
      <div className="grade-linha grade-cabecalho">
        <div className="grade-rotulo"><span>Quarto</span><span className="texto-apoio">ocupação por noite</span></div>
        {noites.map((n, i) => <CabecalhoNoite key={n} noite={n} consultada={n === noite} onNoite={onNoite}
          ocupados={ocupacao[i].ocupados} total={ocupacao[i].total} />)}
      </div>
      {quartos.map(quarto => {
        const celulas = linhaDoQuarto(reservas, quarto.id, noites)
        const temDestaque = destaqueId != null && celulas.some(c => c.reserva?.id === destaqueId)
        return <div key={quarto.id} className="grade-linha" data-destaque={temDestaque || undefined}>
          <div className="grade-rotulo">
            <strong>{quarto.numero}</strong>
            <span className="texto-apoio">{pessoas(quarto.capacidade)} · {formatarMoeda(quarto.diaria)}</span>
          </div>
          {celulas.map(celula => {
            const { reserva } = celula
            const atributos = {
              className: 'barra-reserva',
              'data-inicio': celula.inicio || undefined,
              'data-fim': celula.fim || undefined,
              'data-destaque-barra': (reserva && reserva.id === destaqueId) || undefined,
              title: reserva && descricao(reserva, quarto),
            }
            return <div key={celula.noite} className="grade-celula" data-consultada={celula.noite === noite || undefined}>
              {reserva && (onEscolher
                ? <button type="button" {...atributos} aria-pressed={reserva.id === selecionadaId}
                  aria-label={descricao(reserva, quarto)} onClick={() => onEscolher(reserva.id)}>
                  {celula.inicio ? reserva.hospede : ''}
                </button>
                : <span {...atributos} role="img" aria-label={descricao(reserva, quarto)}>{celula.inicio ? reserva.hospede : ''}</span>)}
            </div>
          })}
        </div>
      })}
    </div>
  </div>
}
