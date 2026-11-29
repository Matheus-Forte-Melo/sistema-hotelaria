import { useEffect, useSyncExternalStore } from 'react'
import { useEstrutura, useRepositorios } from './contexts/HotelContexts'
import MapaTemporal from './features/mapa/MapaTemporal'
import QuartosDisponibilidade from './features/quartos/QuartosDisponibilidade'
import ConsultaReservas from './features/reservas/consulta/ConsultaReservas'
import SecaoFormularioReserva from './features/reservas/formulario/SecaoFormularioReserva'
import HealthCheck from './HealthCheck'
import BarraSuperior from './layout/BarraSuperior'
import { hrefPara, lerRota } from './navegacao'

const TITULOS = { mapa: 'Mapa', reservas: 'Reservas', nova: 'Nova reserva', cadastros: 'Cadastros' }

function useRota() {
  const hash = useSyncExternalStore(
    avisar => { window.addEventListener('hashchange', avisar); return () => window.removeEventListener('hashchange', avisar) },
    () => window.location.hash,
  )
  return lerRota(hash)
}

function Cabecalho({ titulo, children }) {
  return <header className="cabecalho-pagina"><h1>{titulo}</h1>{children && <p className="texto-apoio">{children}</p>}</header>
}

function Andares() {
  const { dados } = useEstrutura()
  return <section className="feature" aria-labelledby="andares-titulo">
    <h2 id="andares-titulo" className="section-title">Andares</h2>
    <p className="texto-apoio">O cadastro de andares chega com as issues #1 e #6. Até lá, a lista vem dos andares que já têm quartos:</p>
    <ul className="floor-list">{dados?.andares.map(andar => <li key={andar.id}>{andar.numero}º andar</li>)}</ul>
  </section>
}

function Pagina({ rota }) {
  const { pagina, params } = rota
  if (pagina === 'reservas') return <>
    <Cabecalho titulo="Reservas">Busque pelo nome de referência. Reservas com o mesmo nome se distinguem pelo quarto e pelo período.</Cabecalho>
    <ConsultaReservas key={`${params.nome}-${params.reserva}`} nomeInicial={params.nome}
      reservaInicial={params.reserva ? Number(params.reserva) : null}
      onEditar={id => { window.location.hash = hrefPara('nova', { reserva: id }) }} />
  </>
  if (pagina === 'nova') return <>
    <Cabecalho titulo={params.reserva ? 'Editar reserva' : 'Nova reserva'}>
      Informe o período e o grupo. Só aparecem quartos livres em todas as noites que comportam o grupo.
    </Cabecalho>
    <section className="feature"><SecaoFormularioReserva key={params.reserva ?? 'nova'} reservaIdInicial={params.reserva} /></section>
  </>
  if (pagina === 'cadastros') return <>
    <Cabecalho titulo="Cadastros">Quartos, andares e a conexão com a API.</Cabecalho>
    <QuartosDisponibilidade />
    <Andares />
    <HealthCheck />
  </>
  const numero = valor => (valor ? Number(valor) : null)
  return <MapaTemporal key={`${params.noite}-${params.andar}-${params.reserva}`} noiteInicial={params.noite}
    andarInicial={numero(params.andar)} reservaInicial={numero(params.reserva)} />
}

export default function App() {
  const rota = useRota()
  useEffect(() => { document.title = `${TITULOS[rota.pagina]} · Pernoite` }, [rota.pagina])
  return <>
    <BarraSuperior pagina={rota.pagina} demonstracao={useRepositorios()?.fonte === 'mock'} />
    <main className="conteudo"><Pagina rota={rota} /></main>
  </>
}
