import { useId, useState } from 'react'
import { useBuscaPorPrefixo } from './useBuscaPorPrefixo'

/**
 * Campo de busca por prefixo reutilizável: a lista se atualiza enquanto se digita.
 * Encaixe qualquer consulta do tipo `LIKE 'termo%'` informando:
 * - `chave` (ex. ['hospedes', 'busca']), `buscar(termo, { signal })` e `textoDe(item)`;
 * - `children(resultado)`, que desenha os itens encontrados.
 * Opcionais: `rotulo`, `placeholder`, `valorInicial`, `atraso`, `minimo`, `staleTime`
 * e `nomes` ({ singular, plural }) para as mensagens de status.
 */
export default function CampoBuscaPrefixo({
  chave, buscar, textoDe, children, rotulo = 'Buscar', placeholder, valorInicial = '', atraso, minimo = 1, staleTime,
  nomes = { singular: 'resultado', plural: 'resultados' },
}) {
  const [texto, setTexto] = useState(valorInicial)
  const id = useId()
  const resultado = useBuscaPorPrefixo({ chave, buscar, textoDe, texto, atraso, minimo, staleTime })
  const { termo, ativa, itens, digitando, buscando, carregando, erro, mensagemErro } = resultado
  const exibido = texto.trim()

  let status = ''
  if (!ativa) status = minimo > 1 ? `Digite ao menos ${minimo} letras para buscar.` : ''
  else if (carregando) status = 'Buscando…'
  else if (!digitando && itens.length === 0) status = `Nenhum ${nomes.singular} começa com “${exibido}”.`
  else status = `${itens.length} ${itens.length === 1 ? nomes.singular : nomes.plural} começando com “${exibido}”${buscando ? ' · atualizando…' : ''}`

  return <div className="busca-prefixo">
    <form role="search" onSubmit={evento => evento.preventDefault()}>
      <label htmlFor={id}>{rotulo}</label>
      <input id={id} type="search" value={texto} placeholder={placeholder} autoComplete="off"
        onChange={evento => setTexto(evento.target.value)} aria-describedby={`${id}-status`} />
    </form>
    <p id={`${id}-status`} className="texto-apoio busca-status" role="status" aria-live="polite">{status}</p>
    {erro && <p role="alert" className="aviso aviso-erro">{mensagemErro ?? 'Falha ao buscar.'}</p>}
    {ativa && itens.length > 0 && <div aria-busy={buscando || digitando} className="busca-resultados"
      data-desatualizada={resultado.desatualizada || digitando || undefined}>
      {children({ ...resultado, termo })}
    </div>}
  </div>
}
