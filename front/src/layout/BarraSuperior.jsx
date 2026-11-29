import { useEffect, useRef, useState } from 'react'
import { hrefPara } from '../navegacao'

const ABAS = [['mapa', 'Mapa'], ['reservas', 'Reservas'], ['cadastros', 'Cadastros']]

function Seta() {
  return <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2.4"
    strokeLinecap="round" aria-hidden="true"><path d="M12 5v14M5 12h14" /></svg>
}

/** Logotipo só tipográfico: "Per" reto e "noite" em itálico, sem ícone. */
export function Logotipo() {
  return <span className="logotipo">Per<em>noite</em></span>
}

export default function BarraSuperior({ pagina, demonstracao = false }) {
  const [nome, setNome] = useState('')
  const campo = useRef(null)

  // "/" leva à busca, como em outras ferramentas de balcão, exceto quando já se digita em um campo.
  useEffect(() => {
    function atalho(evento) {
      const digitando = evento.target.closest?.('input, textarea, select, [contenteditable="true"]')
      if (evento.key === '/' && !digitando) {
        evento.preventDefault()
        campo.current?.focus()
      }
    }
    window.addEventListener('keydown', atalho)
    return () => window.removeEventListener('keydown', atalho)
  }, [])

  function buscar(evento) {
    evento.preventDefault()
    if (!nome.trim()) return
    window.location.hash = hrefPara('reservas', { nome: nome.trim() })
    setNome('')
  }

  return <header className="barra-superior">
    <a href={hrefPara('mapa')} className="barra-marca" aria-label="Pernoite, ir para o mapa"><Logotipo /></a>
    {demonstracao && <span className="selo selo-demonstracao" title="VITE_FONTE=mock: dados fictícios do navegador, sem backend">Dados de demonstração</span>}
    <nav aria-label="Principal" className="barra-abas">
      {ABAS.map(([id, titulo]) => <a key={id} href={hrefPara(id)} aria-current={pagina === id ? 'page' : undefined}>{titulo}</a>)}
    </nav>
    <form role="search" className="barra-busca" onSubmit={buscar}>
      <svg width="16" height="16" viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="2" strokeLinecap="round"
        aria-hidden="true"><circle cx="11" cy="11" r="7" /><path d="m20 20-3.5-3.5" /></svg>
      <input ref={campo} type="search" value={nome} onChange={e => setNome(e.target.value)}
        placeholder="Buscar hóspede pelo nome" aria-label="Buscar hóspede pelo nome" />
      <kbd aria-hidden="true">/</kbd>
    </form>
    <a href={hrefPara('nova')} className="barra-acao" aria-current={pagina === 'nova' ? 'page' : undefined}>
      <Seta />Nova reserva
    </a>
  </header>
}
