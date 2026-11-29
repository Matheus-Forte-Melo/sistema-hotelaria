import { useEstrutura, useReserva, useReservasNoPeriodo } from '../../contexts/HotelContexts'
import { hrefPara } from '../../navegacao'
import GradeTemporal from './GradeTemporal'
import { janelaDaReserva, ocupaQuarto, quartosDoAndar, somarDias } from './mapa'

/**
 * Mapa temporal do andar da reserva `reservaId`, com a estadia centralizada e em destaque.
 * Usado no detalhe da consulta de reservas; "Abrir no mapa" leva à tela inicial já nessa reserva.
 */
export default function MapaDaReserva({ reservaId }) {
  const estrutura = useEstrutura()
  const detalhe = useReserva(reservaId)
  const reserva = detalhe.dados
  const quarto = estrutura.dados?.quartos.find(q => q.id === reserva?.quartoId)
  const noites = reserva ? janelaDaReserva(reserva) : []
  const vizinhas = useReservasNoPeriodo({
    inicio: noites[0], fim: noites.length ? somarDias(noites.at(-1), 1) : undefined, andarId: quarto?.andarId ?? null,
  })

  if (estrutura.erro || detalhe.erro || vizinhas.erro) return <p role="alert" className="aviso aviso-erro">Não foi possível carregar o mapa desta reserva.</p>
  if (!reserva || !quarto || !vizinhas.dados) return <p role="status" className="texto-apoio">Carregando o mapa…</p>

  const andar = estrutura.dados.andares.find(a => a.id === quarto.andarId)
  const ocupa = ocupaQuarto(reserva)

  return <section className="mapa-reserva" aria-label={`Mapa temporal da reserva de ${reserva.hospede}`}>
    <div className="mapa-topo">
      <h4>No mapa · {andar ? `${andar.numero}º andar` : `quarto ${quarto.numero}`}</h4>
      {ocupa && <a className="botao-texto" href={hrefPara('mapa', { noite: reserva.entrada, reserva: reserva.id, andar: quarto.andarId })}>Abrir no mapa</a>}
    </div>
    {!ocupa && <p className="texto-apoio">Reserva {reserva.situacao.toLowerCase()}: o período dela aparece livre no quarto {quarto.numero}.</p>}
    <GradeTemporal quartos={quartosDoAndar(estrutura.dados.quartos, quarto.andarId)} reservas={vizinhas.dados}
      noites={noites} destaqueId={reserva.id} />
  </section>
}
