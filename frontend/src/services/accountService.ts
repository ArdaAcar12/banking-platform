import { apiClient } from '@/services/api/apiClient'
import type {
  AccountListResponse,
  AccountRequest,
  AccountResponse,
  DepositRequest,
  DepositResponse,
  WithdrawalRequest,
  WithdrawalResponse,
} from '@/types/account'

const ACCOUNTS_BASE = '/api/v1/accounts'

export const accountService = {
  listAccounts: (): Promise<AccountListResponse> =>
    apiClient.get(`${ACCOUNTS_BASE}`).then((r) => r.data),

  getAccount: (id: string): Promise<AccountResponse> =>
    apiClient.get(`${ACCOUNTS_BASE}/${id}`).then((r) => r.data),

  openAccount: (data: AccountRequest): Promise<AccountResponse> =>
    apiClient.post(`${ACCOUNTS_BASE}`, data).then((r) => r.data),

  deposit: (accountId: string, data: DepositRequest): Promise<DepositResponse> =>
    apiClient.post(`${ACCOUNTS_BASE}/${accountId}/deposit`, data).then((r) => r.data),

  withdraw: (accountId: string, data: WithdrawalRequest): Promise<WithdrawalResponse> =>
    apiClient.post(`${ACCOUNTS_BASE}/${accountId}/withdraw`, data).then((r) => r.data),
}

export default accountService
