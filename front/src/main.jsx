import { QueryClient, QueryClientProvider } from '@tanstack/react-query'
import { createRoot } from 'react-dom/client'
import { HotelProvider } from './contexts/HotelContexts'
import { criarRepositorios } from './data/repositorios'
import App from './App'
import './styles.css'

const queryClient = new QueryClient()
// API do Spring por padrão (backend no perfil dev, com o seed). VITE_FONTE=mock usa os dados de demonstração.
const repositories = criarRepositorios(import.meta.env.VITE_FONTE)

createRoot(document.getElementById('root')).render(
  <QueryClientProvider client={queryClient}>
    <HotelProvider repositories={repositories}><App /></HotelProvider>
  </QueryClientProvider>,
)
