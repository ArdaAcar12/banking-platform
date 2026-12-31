import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '@/features/auth/hooks/useAuth'
import { accountService } from '@/services/accountService'
import { transactionService } from '@/services/transactionService'
import type { TransferRequest } from '@/types/transaction'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { CardContent } from '@/components/ui/Card'
import { CardDescription } from '@/components/ui/Card'
import { CardHeader } from '@/components/ui/Card'
import { CardTitle } from '@/components/ui/Card'
import { Alert } from '@/components/ui/Alert'
import { ArrowLeft } from 'lucide-react'

export function TransferPage() {
  const { user, isLoading: authLoading } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [fromAccountId, setFromAccountId] = useState<string>('')
  const [formData, setFormData] = useState<TransferRequest>({
    fromAccountId: '',
    toAccountId: '',
    amount: 0,
    description: '',
  })

  const {
    data,
    isLoading: accountsLoading,
    error: accountsError,
  } = useQuery({
    queryKey: ['accounts'],
    queryFn: accountService.listAccounts,
    enabled: !!user,
    retry: 1,
  })

  const transferMutation = useMutation({
    mutationFn: (data: TransferRequest) =>
      transactionService.transfer(data),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['transactions'] })
      setFromAccountId('')
      setFormData({ fromAccountId: '', toAccountId: '', amount: 0, description: '' })
      navigate('/dashboard')
    },
  })

  const isLoading = authLoading || accountsLoading
  const accounts = data?.data ?? []

  const selectedFromAccount = accounts.find((acc) => acc.id === fromAccountId)
  const availableToAccounts = accounts.filter((acc) => acc.id !== fromAccountId)

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!fromAccountId || !formData.toAccountId) return
    transferMutation.mutate({ ...formData, fromAccountId })
  }

  if (isLoading) {
    return (
      <div className="max-w-md mx-auto py-10 flex items-center justify-center">
        <div className="animate-spin rounded-full h-8 w-8 border-b-2 border-accent"></div>
      </div>
    )
  }

  if (accountsError) {
    return (
      <div className="max-w-2xl mx-auto space-y-8 py-10">
        <h1 className="text-2xl font-bold text-text-primary">Para Transferi</h1>
        <Alert variant="error">
          Hesaplar yüklenemedi. Lütfen tekrar deneyin.
        </Alert>
        <Button
          onClick={() => navigate('/dashboard')}
          variant="outline"
        >
          <ArrowLeft className="h-4 w-4 mr-2" /> Geri Dön
        </Button>
      </div>
    )
  }

  if (accounts.length < 2) {
    return (
      <div className="max-w-2xl mx-auto space-y-8 py-10">
        <h1 className="text-2xl font-bold text-text-primary">Para Transferi</h1>
        <Alert variant="warning">
          Transfer yapabilmeniz için en az iki hesabınızın olması gerekir.
        </Alert>
        <Button
          onClick={() => navigate('/accounts')}
          variant="accent"
        >
          Yeni Hesap Aç
        </Button>
        <Button
          onClick={() => navigate('/dashboard')}
          variant="outline"
        >
          <ArrowLeft className="h-4 w-4 mr-2" /> Geri Dön
        </Button>
      </div>
    )
  }

  return (
    <div className="max-w-2xl mx-auto space-y-8 py-6">
      <div className="flex flex-col lg:flex-row lg:items-start justify-between gap-4">
        <div>
          <h1 className="text-2xl font-bold text-text-primary">Para Transferi</h1>
          <p className="text-text-secondary mt-1">
            Bir hesabınızdan diğerinize para transferi yapabilirsiniz.
          </p>
        </div>
        <div className="flex items-end gap-3">
          <Button
            onClick={() => navigate('/dashboard')}
            variant="outline"
          >
            <ArrowLeft className="h-4 w-4 mr-2" /> Geri Dön
          </Button>
        </div>
      </div>

      <Card>
        <CardHeader>
          <CardTitle>1. Kaynak Hesap Seçin</CardTitle>
          <CardDescription>
            Para çekilecek hesabı seçin.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="space-y-3">
            {accounts.map((acc) => (
              <button
                key={acc.id}
                onClick={() => setFromAccountId(acc.id)}
                className={`
                  w-full p-4 rounded-lg border transition-colors
                  ${fromAccountId === acc.id
                    ? 'border-accent bg-accent/10 ring-1 ring-accent'
                    : 'border-border bg-surface hover:bg-muted/50'}
                  text-left
                `}
              >
                <div className="flex justify-between items-start">
                  <div>
                    <p className="text-sm font-medium text-text-primary">
                      {acc.accountType === 'CURRENT' ? 'Vadesiz Hesap' : 'Birikim Hesabı'}
                    </p>
                    <p className="text-xs text-text-secondary">
                      {acc.accountNumber} • {acc.iban}
                    </p>
                  </div>
                  <div className="text-right">
                    <p className="text-sm font-medium text-text-primary">
                      {new Intl.NumberFormat('tr-TR', {
                        style: 'currency',
                        currency: acc.currency,
                        minimumFractionDigits: 2,
                        maximumFractionDigits: 2,
                      }).format(acc.availableBalance)}
                    </p>
                  </div>
                </div>
              </button>
            ))}
          </div>
        </CardContent>
      </Card>

      {fromAccountId && (
        <Card>
          <CardHeader>
            <CardTitle>2. Hedef Hesap ve Tutar</CardTitle>
            <CardDescription>
              {selectedFromAccount!.accountNumber} hesabından transfer yapın.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="space-y-4">
              <div className="space-y-3">
                <label className="block text-xs font-medium text-text-secondary mb-1">
                  Hedef Hesap
                </label>
                <select
                  value={formData.toAccountId}
                  onChange={(e) =>
                    setFormData({ ...formData, toAccountId: e.target.value })
                  }
                  className="w-full h-10 rounded-md border border-border bg-surface px-4 py-2 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-accent focus-visible:border-accent"
                  disabled={transferMutation.isPending}
                >
                  <option value="">Hedef hesabı seçin</option>
                  {availableToAccounts.map((acc) => (
                    <option key={acc.id} value={acc.id}>
                      {acc.accountNumber} • {acc.iban} ({acc.currency})
                    </option>
                  ))}
                </select>
              </div>
              <div className="space-y-3">
                <label className="block text-xs font-medium text-text-secondary mb-1">
                  Miktar (₺)
                </label>
                <input
                  type="number"
                  step="0.01"
                  min="0.01"
                  value={formData.amount}
                  onChange={(e) =>
                    setFormData({ ...formData, amount: parseFloat(e.target.value) || 0 })
                  }
                  placeholder="0,00"
                  className="w-full h-10 rounded-md border border-border bg-surface px-4 py-2 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-accent focus-visible:border-accent"
                  disabled={transferMutation.isPending}
                />
                {
                  selectedFromAccount &&
                  formData.amount > selectedFromAccount.availableBalance && (
                    <p className="text-xs text-error-foreground">
                      Yetersiz kullanılabilir bakiye.
                    </p>
                  )
                }
              </div>
              <div className="space-y-3">
                <label className="block text-xs font-medium text-text-secondary mb-1">
                  Açıklama (İsteğe bağlı)
                </label>
                <input
                  type="text"
                  value={formData.description}
                  onChange={(e) =>
                    setFormData({ ...formData, description: e.target.value })
                  }
                  placeholder="Açıklama girin..."
                  className="w-full h-10 rounded-md border border-border bg-surface px-4 py-2 text-sm shadow-sm transition-colors focus-visible:outline-none focus-visible:ring-1 focus-visible:ring-accent focus-visible:border-accent"
                  disabled={transferMutation.isPending}
                />
              </div>
              <div className="flex items-end gap-3 pt-4">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setFromAccountId('')}
                  disabled={transferMutation.isPending}
                >
                  Hesap Değiştir
                </Button>
                <Button
                  type="submit"
                  variant="accent"
                  disabled={
                    transferMutation.isPending ||
                    formData.amount <= 0 ||
                    !formData.toAccountId ||
                    (selectedFromAccount &&
                      formData.amount > selectedFromAccount.availableBalance)
                  }
                >
                  {transferMutation.isPending ? 'Transfer Ediliyor...' : 'Transfer Yap'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  )
}
