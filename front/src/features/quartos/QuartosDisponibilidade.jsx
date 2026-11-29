import { useState } from 'react'
import { useEstrutura } from '../../contexts/HotelContexts'
import { useCadastrarQuarto, useDisponibilidade, useEditarQuarto, useExcluirQuarto, useQuartos } from './hooks'
import { formatarMoeda, validarBusca, validarQuarto } from './quartos'

const formatarData = data => data.split('-').reverse().join('/')
const QUARTO_VAZIO = { numero: '', capacidade: '', diaria: '' }

// TODO(#6): trocar useEstrutura().andares pelo hook de andares quando a #6 for integrada.
function useAndares() {
  const { dados, carregando, erro } = useEstrutura()
  return { dados: dados?.andares, carregando, erro }
}

/**
 * CRUD de quartos (issue #7 e entrega final). O andar escolhido filtra a lista e recebe os quartos novos.
 * Ao editar, o formulário passa a mostrar o quarto escolhido, inclusive o andar dele.
 */
function CadastroQuarto({ andares }) {
  const [andarId, setAndarId] = useState(String(andares[0]?.id ?? ''))
  const [quarto, setQuarto] = useState(QUARTO_VAZIO)
  const [editando, setEditando] = useState(null)
  const [excluindo, setExcluindo] = useState(null)
  const [aviso, setAviso] = useState(null)
  const cadastro = useCadastrarQuarto()
  const edicao = useEditarQuarto()
  const exclusao = useExcluirQuarto()
  const lista = useQuartos(andarId === '' ? undefined : Number(andarId))
  const alterar = campo => evento => setQuarto(atual => ({ ...atual, [campo]: evento.target.value }))
  const salvando = cadastro.isPending || edicao.isPending
  const falhou = e => setAviso({ erro: true, texto: e.message })

  function encerrarEdicao() {
    setEditando(null)
    setQuarto(QUARTO_VAZIO)
  }

  function editar(q) {
    setExcluindo(null)
    setAviso(null)
    setEditando(q)
    setQuarto({ andarId: String(q.andarId), numero: q.numero, capacidade: String(q.capacidade), diaria: String(q.diaria) })
  }

  function salvar(evento) {
    evento.preventDefault()
    const pedido = editando ? quarto : { ...quarto, andarId }
    const erro = validarQuarto(pedido)
    if (erro) return setAviso({ erro: true, texto: erro })
    setAviso(null)
    if (editando) {
      return edicao.mutate({ id: editando.id, ...pedido }, {
        onSuccess: editado => {
          encerrarEdicao()
          setAndarId(String(editado.andarId))
          setAviso({ erro: false, texto: `Quarto ${editado.numero} atualizado.` })
        },
        onError: falhou,
      })
    }
    cadastro.mutate(pedido, {
      onSuccess: criado => {
        setQuarto(QUARTO_VAZIO)
        setAviso({ erro: false, texto: `Quarto ${criado.numero} cadastrado no ${criado.andar}º andar.` })
      },
      onError: falhou,
    })
  }

  function excluir() {
    const alvo = excluindo
    exclusao.mutate(alvo.id, {
      onSuccess: () => {
        if (editando?.id === alvo.id) encerrarEdicao()
        setAviso({ erro: false, texto: `Quarto ${alvo.numero} excluído.` })
      },
      onError: falhou,
      onSettled: () => setExcluindo(null),
    })
  }

  const andarDoFormulario = editando ? quarto.andarId : andarId
  const trocarAndar = e => (editando ? alterar('andarId')(e) : setAndarId(e.target.value))

  return <div className="mt-8">
    <h3 className="font-semibold">{editando ? `Editar quarto ${editando.numero}` : 'Cadastrar quarto'}</h3>
    <form className="campos" onSubmit={salvar} noValidate aria-label={editando ? 'Editar quarto' : 'Cadastrar quarto'}>
      <label>Andar<select value={andarDoFormulario} onChange={trocarAndar}>
        {andares.map(a => <option key={a.id} value={a.id}>{a.numero}º andar</option>)}
      </select></label>
      <label>Identificação<input value={quarto.numero} onChange={alterar('numero')} maxLength={10} /></label>
      <label>Capacidade<input type="number" min="1" step="1" value={quarto.capacidade} onChange={alterar('capacidade')} /></label>
      <label>Diária padrão (R$)<input type="number" min="0" step="0.01" value={quarto.diaria} onChange={alterar('diaria')} /></label>
      <button type="submit" className="primario" disabled={salvando}>
        {editando ? (edicao.isPending ? 'Salvando…' : 'Salvar alterações') : (cadastro.isPending ? 'Cadastrando…' : 'Cadastrar quarto')}
      </button>
      {editando && <button type="button" className="botao-texto" onClick={() => { encerrarEdicao(); setAviso(null) }}>Cancelar edição</button>}
    </form>
    {editando && <p className="texto-apoio">A nova diária padrão vale para reservas novas. As reservas existentes mantêm a diária combinada.</p>}
    {aviso && <p role={aviso.erro ? 'alert' : 'status'} className={aviso.erro ? 'text-red-800' : 'text-green-800'}>{aviso.texto}</p>}
    {lista.erro && <p role="alert">{lista.mensagemErro ?? 'Falha ao carregar os quartos.'}</p>}
    {lista.dados?.length === 0 && <p className="text-stone-600">Nenhum quarto cadastrado neste andar.</p>}
    {lista.dados?.length > 0 && <div className="overflow-x-auto mt-4"><table aria-label="Quartos do andar">
      <thead><tr>{['Quarto', 'Capacidade', 'Diária padrão', 'Ações'].map(t => <th key={t}>{t}</th>)}</tr></thead>
      <tbody>{lista.dados.map(q => <tr key={q.id} aria-selected={editando?.id === q.id}
        className={editando?.id === q.id ? 'bg-stone-100' : undefined}>
        <th scope="row">{q.numero}</th>
        <td>{q.capacidade} {q.capacidade === 1 ? 'pessoa' : 'pessoas'}</td>
        <td>{formatarMoeda(q.diaria)}</td>
        <td><div className="acoes">
          <button type="button" className="botao-tonal" onClick={() => editar(q)}>Editar</button>
          <button type="button" className="botao-perigo-texto" onClick={() => { setAviso(null); setExcluindo(q) }}>Excluir</button>
        </div></td>
      </tr>)}</tbody>
    </table></div>}
    {excluindo && <div role="alertdialog" aria-label="Confirmar exclusão" className="confirmacao">
      <p>Excluir o quarto <strong>{excluindo.numero}</strong> do {excluindo.andar}º andar? Quartos com reservas, mesmo
        canceladas, não podem ser excluídos.</p>
      <div className="acoes">
        <button type="button" className="botao-perigo" disabled={exclusao.isPending} onClick={excluir}>
          {exclusao.isPending ? 'Excluindo…' : 'Confirmar exclusão'}</button>
        <button type="button" className="botao-texto" onClick={() => setExcluindo(null)}>Desistir</button>
      </div>
    </div>}
  </div>
}

/**
 * Busca de disponibilidade e cadastro de quartos (issue #7). Ao escolher um quarto, chama
 * `onEscolher({ quartoId, numero, andar, diaria, entrada, saida, pessoas })`, ponto de integração com a #8.
 */
export default function QuartosDisponibilidade({ onEscolher }) {
  const andares = useAndares()
  const [busca, setBusca] = useState({ entrada: '', saida: '', pessoas: '' })
  const [filtro, setFiltro] = useState(null)
  const [aviso, setAviso] = useState(null)
  const [escolhido, setEscolhido] = useState(null)
  const disponiveis = useDisponibilidade(filtro)
  const alterar = campo => evento => setBusca(atual => ({ ...atual, [campo]: evento.target.value }))

  function buscar(evento) {
    evento.preventDefault()
    const erro = validarBusca(busca)
    setAviso(erro)
    setEscolhido(null)
    setFiltro(erro ? null : { ...busca, pessoas: Number(busca.pessoas) })
  }

  function escolher(quarto) {
    const selecao = { quartoId: quarto.id, numero: quarto.numero, andar: quarto.andar, diaria: quarto.diaria, ...filtro }
    setEscolhido(selecao)
    onEscolher?.(selecao)
  }

  return <section id="quartos" className="feature">
    <h2 className="section-title">Quartos e disponibilidade</h2>
    <h3 className="font-semibold">Disponibilidade por período</h3>
    <form className="campos" onSubmit={buscar} noValidate role="search">
      <label>Entrada<input type="date" value={busca.entrada} onChange={alterar('entrada')} /></label>
      <label>Saída<input type="date" value={busca.saida} min={busca.entrada || undefined} onChange={alterar('saida')} /></label>
      <label>Pessoas<input type="number" min="1" step="1" value={busca.pessoas} onChange={alterar('pessoas')} /></label>
      <button type="submit">Buscar quartos</button>
    </form>
    {aviso && <p role="alert" className="text-red-800">{aviso}</p>}
    {disponiveis.erro && <p role="alert" className="text-red-800">{disponiveis.mensagemErro ?? 'Falha ao buscar os quartos.'}</p>}
    {disponiveis.carregando && <p role="status">Buscando quartos…</p>}
    {filtro && disponiveis.dados?.length === 0 && <p role="status">
      Nenhum quarto comporta {filtro.pessoas} {filtro.pessoas === 1 ? 'pessoa' : 'pessoas'} em todas as noites
      de {formatarData(filtro.entrada)} a {formatarData(filtro.saida)}. Tente outro período ou outra quantidade de pessoas.
    </p>}
    {filtro && disponiveis.dados?.length > 0 && <div className="overflow-x-auto"><table>
      <caption className="sr-only">Quartos disponíveis de {formatarData(filtro.entrada)} a {formatarData(filtro.saida)}</caption>
      <thead><tr>{['Quarto', 'Andar', 'Capacidade', 'Diária padrão', 'Ação'].map(t => <th key={t}>{t}</th>)}</tr></thead>
      <tbody>{disponiveis.dados.map(q => <tr key={q.id} aria-selected={escolhido?.quartoId === q.id}
        className={escolhido?.quartoId === q.id ? 'bg-stone-100' : undefined}>
        <th scope="row">{q.numero}</th><td>{q.andar}º andar</td>
        <td>{q.capacidade} {q.capacidade === 1 ? 'pessoa' : 'pessoas'}</td><td>{formatarMoeda(q.diaria)}</td>
        <td><button type="button" onClick={() => escolher(q)}>{escolhido?.quartoId === q.id ? 'Escolhido' : 'Escolher'}</button></td>
      </tr>)}</tbody>
    </table></div>}
    {escolhido && <p role="status" className="total">Quarto {escolhido.numero} escolhido para {escolhido.pessoas}
      {escolhido.pessoas === 1 ? ' pessoa' : ' pessoas'} de {formatarData(escolhido.entrada)} a {formatarData(escolhido.saida)}
      {' · '}diária padrão {formatarMoeda(escolhido.diaria)}</p>}

    {andares.erro && <p role="alert">Falha ao carregar os andares.</p>}
    {andares.dados && <CadastroQuarto andares={andares.dados} />}
  </section>
}
