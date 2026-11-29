import { criarQuartosHttp } from '../features/quartos/quartosHttp.js'
import { criarQuartosMock } from '../features/quartos/quartosMock.js'
import { criarEstruturaHttp } from './estruturaHttp.js'
import { criarRepositoriosMock } from './mockRepositories.js'
import { criarReservasHttp } from './reservasHttp.js'

/**
 * Repositórios injetados no HotelProvider. Por padrão usam a API do Spring (rode o backend com o perfil dev,
 * que carrega o seed). `VITE_FONTE=mock` em front/.env.local usa os dados de demonstração, sem backend.
 */
export function criarRepositorios(fonte) {
  if (fonte === 'mock') {
    const mock = criarRepositoriosMock()
    return { fonte: 'mock', ...mock, quartos: criarQuartosMock(mock) }
  }
  return { fonte: 'api', estrutura: criarEstruturaHttp(), reservas: criarReservasHttp(), quartos: criarQuartosHttp() }
}
