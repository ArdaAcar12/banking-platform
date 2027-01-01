import { apiClient } from '@/services/api/apiClient'
import type {
  AccountListResponse,
  AccountRequest,
  AccountResponse,
  AccountStatusUpdateRequest,
} from '@/types/account'

const ACCOUNTS_BASE = '/api/v1/accounts'

export const accountService = {
  listAccounts: (): Promise<AccountListResponse> =>
    apiClient.get(`${ACCOUNTS_BASE}`).then((r) => r.data),

  getAccount: (id: string): Promise<AccountResponse> =>
    apiClient.get(`${ACCOUNTS_BASE}/${id}`).then((r) => r.data),

  openAccount: (data: AccountRequest): Promise<AccountResponse> =>
    apiClient.post(`${ACCOUNTS_BASE}`, data).then((r) => r.data),

  updateAccountStatus: ({
    userId,
    accountId,
    request,
  }: {
    userId: string
    accountId: string
    request: AccountStatusUpdateRequest
  }) =>
    apiClient
      .put(`${ACCOUNTS_BASE}/${accountId}/status`, request)
      .then((r) => r.data),
}

export default accountService