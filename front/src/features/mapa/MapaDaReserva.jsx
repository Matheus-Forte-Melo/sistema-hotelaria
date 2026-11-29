import { useEstrutura, useReservas } from '../../contexts/HotelContexts'
import { hrefPara } from '../../navegacao'
import GradeTemporal from './GradeTemporal'
import { janelaDaReserva, quartosDoAndar } from './mapa'

/**
 * Mapa temporal do andar da reserva `reservaId`, com a estadia centralizada e em destaque.
 * Usado no detalhe da consulta de reservas; "Abrir no mapa" leva à tela inicial já nessa reserva.
 */
export default function MapaDaReserva({ reservaId }) {
  const estrutura = useEstrutura()
  const reservas = useReservas()
  if (estrutura.erro || reservas.erro) return <p role="alert" className="aviso aviso-erro">Não foi possível carregar o mapa desta reserva.</p>
  if (estrutura.carregando || reservas.carregando) return <p role="status" className="texto-apoio">Carregando o mapa…</p>

  const reserva = reservas.dados.find(r => r.id === reservaId)
  const quarto = estrutura.dados.quartos.find(q => q.id === reserva?.quartoId)
  if (!reserva || !quarto) return null
  const andar = estrutura.dados.andares.find(a => a.id === quarto.andarId)
  const cancelada = reserva.situacao !== 'Vigente'

  return <section className="mapa-reserva" aria-label={`Mapa temporal da reserva de ${reserva.hospede}`}>
    <div className="mapa-topo">
      <h4>No mapa · {andar ? `${andar.numero}º andar` : `quarto ${quarto.numero}`}</h4>
      {!cancelada && <a className="botao-texto" href={hrefPara('mapa', { noite: reserva.entrada, reserva: reserva.id, andar: quarto.andarId })}>Abrir no mapa</a>}
    </div>
    {cancelada && <p className="texto-apoio">Reserva cancelada: o período dela aparece livre no quarto {quarto.numero}.</p>}
    <GradeTemporal quartos={quartosDoAndar(estrutura.dados.quartos, quarto.andarId)} reservas={reservas.dados}
      noites={janelaDaReserva(reserva)} destaqueId={reserva.id} />
  </section>
}
