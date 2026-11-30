import { useMutation, useQueryClient } from '@tanstack/react-query'
import { useRepositorios } from '../../contexts/HotelContexts'
import { mutacaoCadastrarAndar } from './consultas'

export function useCadastrarAndar() {
  return useMutation(mutacaoCadastrarAndar(useRepositorios(), useQueryClient()))
}