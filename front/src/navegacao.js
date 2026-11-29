// Navegação por hash entre as páginas da recepção, sem biblioteca de rotas.
// Ex.: #reservas?nome=Ana&reserva=7 abre a consulta já buscando "Ana" com a reserva 7 aberta.

export const PAGINAS = ['mapa', 'reservas', 'nova', 'cadastros']

export function lerRota(hash) {
  const [pagina, consulta = ''] = hash.replace(/^#/, '').split('?')
  if (!PAGINAS.includes(pagina)) return { pagina: 'mapa', params: {} }
  return { pagina, params: Object.fromEntries(new URLSearchParams(consulta)) }
}

export function hrefPara(pagina, params = {}) {
  const definidos = Object.entries(params).filter(([, valor]) => valor != null && valor !== '')
  const consulta = new URLSearchParams(definidos.map(([chave, valor]) => [chave, String(valor)])).toString()
  return `#${pagina}${consulta ? `?${consulta}` : ''}`
}
