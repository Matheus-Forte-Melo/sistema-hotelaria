import { useState } from 'react'
import { useEstrutura, useReservas } from '../../contexts/HotelContexts'
import { hrefPara } from '../../navegacao'
import { formatarMoeda } from '../reservas/formulario/logicaFormulario'
import {
  fluxoDoDia, formatarDataLonga, hojeISO, janelaDeNoites, linhaDoQuarto, ocupacaoPorNoite, quartosDoAndar,
  rotuloNoite, somarDias,
} from './mapa'

const pessoas = n => `${n} ${n === 1 ? 'pessoa' : 'pessoas'}`
const curta = iso => rotuloNoite(iso).dia

function SetaFluxo() {
  return <svg className="fluxo-seta" width="28" height="28" viewBox="0 0 28 28" fill="none" stroke="currentColor"
    strokeWidth="2" strokeLinecap="round" strokeLinejoin="round" aria-hidden="true"><path d="M4 14h18M16 7l7 7-7 7" /></svg>
}

function Hospedes({ reservas, numeroDoQuarto, onEscolher, vazio }) {
  if (reservas.length === 0) return <p className="texto-apoio">{vazio}</p>
  return <ul className="fluxo-hospedes">
    {reservas.map(r => <li key={r.id}>
      <button type="button" className="pilula" onClick={() => onEscolher(r.id)}
        aria-label={`${r.hospede}, quarto ${numeroDoQuarto(r.quartoId)}, ${pessoas(r.pessoas)}. Ver detalhes`}>
        <strong>{r.hospede}</strong><span>{numeroDoQuarto(r.quartoId)}</span>
      </button>
    </li>)}
  </ul>
}

/** Quem chega, quantos quartos pernoitam ocupados e quem sai na data consultada. */
function FluxoDoDia({ fluxo, escopo, numeroDoQuarto, onEscolher }) {
  const livres = fluxo.livres === 0 ? 'Nenhum quarto livre nesta noite.'
    : `${fluxo.livres} ${fluxo.livres === 1 ? 'quarto livre' : 'quartos livres'} para nova reserva`
  return <section className="fluxo superficie" aria-label="Fluxo do dia" aria-live="polite">
    <div className="fluxo-etapa">
      <p className="fluxo-titulo"><span className="numero-destaque">{fluxo.chegam.length}</span> {fluxo.chegam.length === 1 ? 'chega' : 'chegam'}</p>
      <Hospedes reservas={fluxo.chegam} numeroDoQuarto={numeroDoQuarto} onEscolher={onEscolher} vazio="Ninguém chega nesta data." />
    </div>
    <SetaFluxo />
    <div className="fluxo-etapa fluxo-pernoite">
      <p className="fluxo-titulo"><span className="numero-destaque">{fluxo.pernoitam}</span> {fluxo.pernoitam === 1 ? 'pernoita' : 'pernoitam'}</p>
      <p>de {fluxo.total} quartos {escopo} · {fluxo.ocupacao}% de ocupação</p>
      <p className="fluxo-livres">{livres}</p>
    </div>
    <SetaFluxo />
    <div className="fluxo-etapa">
      <p className="fluxo-titulo"><span className="numero-destaque">{fluxo.saem.length}</span> {fluxo.saem.length === 1 ? 'sai' : 'saem'}</p>
      <Hospedes reservas={fluxo.saem} numeroDoQuarto={numeroDoQuarto} onEscolher={onEscolher} vazio="Ninguém sai nesta data." />
    </div>
  </section>
}

function Grade({ quartos, reservas, noites, noite, ocupacao, selecionadaId, onNoite, onEscolher }) {
  return <div className="grade-rolagem">
    <div className="grade" style={{ '--noites': noites.length }}>
      <div className="grade-linha grade-cabecalho">
        <div className="grade-rotulo"><span>Quarto</span><span className="texto-apoio">ocupação por noite</span></div>
        {noites.map((n, i) => {
          const { semana, dia } = rotuloNoite(n)
          const { ocupados, total } = ocupacao[i]
          const hoje = n === hojeISO()
          return <button key={n} type="button" className="grade-noite" aria-pressed={n === noite} onClick={() => onNoite(n)}
            aria-label={`Consultar a noite de ${dia}, ${ocupados} de ${total} quartos ocupados`}>
            <span className="grade-semana">{semana}{hoje && ' · hoje'}</span>
            <strong>{dia}</strong>
            <span className="trilho"><span style={{ width: `${total ? ocupados / total * 100 : 0}%` }} /></span>
            <span className="grade-ocupacao">{ocupados}/{total}</span>
          </button>
        })}
      </div>
      {quartos.map(quarto => <div key={quarto.id} className="grade-linha">
        <div className="grade-rotulo">
          <strong>{quarto.numero}</strong>
          <span className="texto-apoio">{pessoas(quarto.capacidade)} · {formatarMoeda(quarto.diaria)}</span>
        </div>
        {linhaDoQuarto(reservas, quarto.id, noites).map(celula => <div key={celula.noite} className="grade-celula"
          data-consultada={celula.noite === noite || undefined}>
          {celula.reserva && <button type="button" className="barra-reserva"
            data-inicio={celula.inicio || undefined} data-fim={celula.fim || undefined}
            aria-pressed={celula.reserva.id === selecionadaId} onClick={() => onEscolher(celula.reserva.id)}
            title={`${celula.reserva.hospede}, de ${curta(celula.reserva.entrada)} a ${curta(celula.reserva.saida)}`}
            aria-label={`${celula.reserva.hospede}, quarto ${quarto.numero}, de ${curta(celula.reserva.entrada)} a ${curta(celula.reserva.saida)}`}>
            {celula.inicio ? celula.reserva.hospede : ''}
          </button>}
        </div>)}
      </div>)}
    </div>
  </div>
}

function DetalheReserva({ reserva, quarto, andar }) {
  if (!reserva) return <section className="superficie detalhe" aria-label="Reserva selecionada">
    <h2>Nenhuma reserva selecionada</h2>
    <p className="texto-apoio">Clique em uma barra do mapa ou em um nome do fluxo do dia para ver os detalhes.</p>
  </section>
  const noites = (Date.parse(reserva.saida) - Date.parse(reserva.entrada)) / 86_400_000
  return <section className="superficie detalhe" aria-labelledby="detalhe-titulo">
    <div className="detalhe-topo">
      <div><span className="texto-apoio">Reserva selecionada</span><h2 id="detalhe-titulo">{reserva.hospede}</h2></div>
      <span className="selo selo-vigente">Vigente</span>
    </div>
    <dl className="lista-dados">
      <dt>Quarto</dt><dd>{quarto?.numero ?? '—'}{andar != null && ` · ${andar}º andar`}</dd>
      <dt>Período</dt><dd>{curta(reserva.entrada)} → {curta(reserva.saida)}</dd>
      <dt>Pessoas</dt><dd>{reserva.pessoas}{quarto && ` de ${quarto.capacidade}`}</dd>
      <dt>Diária acordada</dt><dd>{formatarMoeda(reserva.diaria)}</dd>
    </dl>
    <p className="detalhe-soma"><span>Total · {noites} {noites === 1 ? 'diária' : 'diárias'}</span>
      <strong className="numero-destaque">{formatarMoeda(noites * reserva.diaria)}</strong></p>
    <div className="acoes">
      <a className="botao botao-tonal" href={hrefPara('nova', { reserva: reserva.id })}>Editar</a>
      <a className="botao botao-perigo-texto" href={hrefPara('reservas', { nome: reserva.hospede, reserva: reserva.id })}>Cancelar reserva</a>
    </div>
  </section>
}

/** Página inicial: mapa temporal por andar com o fluxo do dia (issue #10). */
export default function MapaTemporal() {
  const estrutura = useEstrutura()
  const reservas = useReservas()
  const [noite, setNoite] = useState(hojeISO)
  const [andarId, setAndarId] = useState(null)
  const [selecionadaId, setSelecionadaId] = useState(null)

  if (estrutura.erro || reservas.erro) return <p role="alert" className="aviso aviso-erro">Não foi possível carregar o mapa. Verifique a conexão com a API e recarregue a página.</p>
  if (estrutura.carregando || reservas.carregando) return <p role="status" className="texto-apoio">Carregando o mapa…</p>

  const andares = [...estrutura.dados.andares].sort((a, b) => a.numero - b.numero)
  const todosQuartos = estrutura.dados.quartos
  const quartos = quartosDoAndar(todosQuartos, andarId)
  const noites = janelaDeNoites(noite)
  const fluxo = fluxoDoDia(quartos, reservas.dados, noite)
  const ocupacao = ocupacaoPorNoite(quartos, reservas.dados, noites)
  const andarAtual = andares.find(a => a.id === andarId)
  const numeroDoQuarto = id => todosQuartos.find(q => q.id === id)?.numero ?? '—'
  const selecionada = reservas.dados.find(r => r.id === selecionadaId && r.situacao === 'Vigente') ?? null
  const quartoSelecionado = todosQuartos.find(q => q.id === selecionada?.quartoId)
  const andarSelecionado = andares.find(a => a.id === quartoSelecionado?.andarId)?.numero
  const ehHoje = noite === hojeISO()

  return <>
    <section className="cabecalho-noite" aria-label="Noite consultada">
      <div className="navegacao-noite">
        <button type="button" className="botao-icone" aria-label="Noite anterior" onClick={() => setNoite(somarDias(noite, -1))}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true"><path d="m15 18-6-6 6-6" /></svg>
        </button>
        <button type="button" className="botao-icone" aria-label="Próxima noite" onClick={() => setNoite(somarDias(noite, 1))}>
          <svg width="18" height="18" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round" aria-hidden="true"><path d="m9 18 6-6-6-6" /></svg>
        </button>
        <h1>{formatarDataLonga(noite)}</h1>
        {ehHoje
          ? <span className="selo">Hoje</span>
          : <button type="button" className="botao-texto" onClick={() => setNoite(hojeISO())}>Voltar para hoje</button>}
      </div>
      <div role="group" aria-label="Andar" className="segmentado">
        <button type="button" aria-pressed={andarId == null} onClick={() => setAndarId(null)}>Todos</button>
        {andares.map(a => <button key={a.id} type="button" aria-pressed={andarId === a.id} onClick={() => setAndarId(a.id)}>{a.numero}º andar</button>)}
      </div>
    </section>

    <FluxoDoDia fluxo={fluxo} escopo={andarAtual ? `do ${andarAtual.numero}º andar` : 'do hotel'}
      numeroDoQuarto={numeroDoQuarto} onEscolher={setSelecionadaId} />

    <div className="mapa-colunas">
      <section className="superficie mapa" aria-labelledby="mapa-titulo">
        <div className="mapa-topo">
          <h2 id="mapa-titulo">Mapa temporal · {andarAtual ? `${andarAtual.numero}º andar` : 'todos os andares'}</h2>
          <ul className="legenda" aria-label="Legenda">
            <li><span className="amostra amostra-reservado" />Reservado</li>
            <li><span className="amostra amostra-selecionado" />Selecionado</li>
            <li><span className="amostra amostra-consultada" />Noite consultada</li>
          </ul>
        </div>
        {quartos.length === 0
          ? <p className="texto-apoio mapa-vazio">Nenhum quarto cadastrado neste andar. <a href={hrefPara('cadastros')}>Cadastrar quarto</a></p>
          : <Grade quartos={quartos} reservas={reservas.dados} noites={noites} noite={noite} ocupacao={ocupacao}
            selecionadaId={selecionadaId} onNoite={setNoite} onEscolher={setSelecionadaId} />}
        <p className="texto-apoio mapa-dica">Clique em um dia para consultar outra noite, ou em uma reserva para ver os detalhes.</p>
      </section>
      <DetalheReserva reserva={selecionada} quarto={quartoSelecionado} andar={andarSelecionado} />
    </div>
  </>
}
