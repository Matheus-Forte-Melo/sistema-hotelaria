import { useReserva } from '../../../contexts/HotelContexts'
import FormularioReserva from './FormularioReserva'

/**
 * Seção "Criar e editar reserva". Sem `reservaIdInicial`, cria. Com ele (link `#nova?reserva=7`, aberto pelo
 * mapa ou pela consulta), carrega a reserva pela API e edita.
 */
export default function SecaoFormularioReserva({ reservaIdInicial = null }) {
  const id = reservaIdInicial ? Number(reservaIdInicial) : null
  const reserva = useReserva(id)

  if (id == null) return <FormularioReserva key="nova" />
  if (reserva.erro) return <p role="alert" className="aviso aviso-erro">{reserva.mensagemErro ?? 'Não foi possível carregar a reserva.'}</p>
  if (reserva.carregando || !reserva.dados) return <p role="status" className="texto-apoio">Carregando a reserva…</p>
  return <FormularioReserva key={reserva.dados.id} reserva={reserva.dados} />
}
