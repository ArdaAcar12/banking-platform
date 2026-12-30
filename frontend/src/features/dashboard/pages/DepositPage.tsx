import { useState } from 'react'
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query'
import { useNavigate } from 'react-router-dom'
import { useAuth } from '@/features/auth/hooks/useAuth'
import { accountService } from '@/services/accountService'
import type { DepositRequest } from '@/types/account'
import { Button } from '@/components/ui/Button'
import { Card } from '@/components/ui/Card'
import { CardContent } from '@/components/ui/Card'
import { CardDescription } from '@/components/ui/Card'
import { CardHeader } from '@/components/ui/Card'
import { CardTitle } from '@/components/ui/Card'
import { Alert } from '@/components/ui/Alert'
import { ArrowLeft, Plus } from 'lucide-react'

export function DepositPage() {
  const { user, isLoading: authLoading } = useAuth()
  const navigate = useNavigate()
  const queryClient = useQueryClient()

  const [selectedAccountId, setSelectedAccountId] = useState<string>('')
  const [formData, setFormData] = useState<DepositRequest>({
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

  const depositMutation = useMutation({
    mutationFn: (accountId: string) =>
      accountService.deposit(accountId, formData),
    onSuccess: () => {
      queryClient.invalidateQueries({ queryKey: ['accounts'] })
      queryClient.invalidateQueries({ queryKey: ['transactions'] })
      setSelectedAccountId('')
      setFormData({ amount: 0, description: '' })
      navigate('/dashboard')
    },
  })

  const isLoading = authLoading || accountsLoading
  const accounts = data?.data ?? []

  const selectedAccount = accounts.find((acc) => acc.id === selectedAccountId)

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault()
    if (!selectedAccountId) return
    depositMutation.mutate(selectedAccountId)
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
        <h1 className="text-2xl font-bold text-text-primary">Para Yatırma</h1>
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

  if (accounts.length === 0) {
    return (
      <div className="max-w-2xl mx-auto space-y-8 py-10">
        <h1 className="text-2xl font-bold text-text-primary">Para Yatırma</h1>
        <Alert variant="warning">
          Yatırım yapabileceğiniz bir hesabınız bulunmuyor. Lütfen önce hesap açın.
        </Alert>
        <Button
          onClick={() => navigate('/accounts')}
          variant="accent"
        >
          <Plus className="h-4 w-4 mr-2" /> Yeni Hesap Aç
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
          <h1 className="text-2xl font-bold text-text-primary">Para Yatırma</h1>
          <p className="text-text-secondary mt-1">
            Seçilen hesabınıza para yatırabilirsiniz. Bu işlem sadece ADMIN rolünde yapılabilir.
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
          <CardTitle>1. Hesap Seçin</CardTitle>
          <CardDescription>
            Para yatırmak istediğiniz hesabı seçin.
          </CardDescription>
        </CardHeader>
        <CardContent>
          <div className="space-y-3">
            {accounts.map((acc) => (
              <button
                key={acc.id}
                onClick={() => setSelectedAccountId(acc.id)}
                className={`
                  w-full p-4 rounded-lg border transition-colors
                  ${selectedAccountId === acc.id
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
                    <Badge
                      variant="success"
                      className="text-xs mt-1"
                    >
                      Aktif
                    </Badge>
                  </div>
                </div>
              </button>
            ))}
          </div>
        </CardContent>
      </Card>

      {selectedAccountId && (
        <Card>
          <CardHeader>
            <CardTitle>2. Yatırım Tutarı</CardTitle>
            <CardDescription>
              {selectedAccount!.accountNumber} hesabına para yatırın.
            </CardDescription>
          </CardHeader>
          <CardContent>
            <form onSubmit={handleSubmit} className="space-y-4">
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
                  disabled={depositMutation.isPending}
                />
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
                  disabled={depositMutation.isPending}
                />
              </div>
              <div className="flex items-end gap-3 pt-4">
                <Button
                  type="button"
                  variant="outline"
                  onClick={() => setSelectedAccountId('')}
                  disabled={depositMutation.isPending}
                >
                  Hesap Değiştir
                </Button>
                <Button
                  type="submit"
                  variant="accent"
                  disabled={depositMutation.isPending || formData.amount <= 0}
                >
                  {depositMutation.isPending ? 'Yatırılıyor...' : 'Para Yatır'}
                </Button>
              </div>
            </form>
          </CardContent>
        </Card>
      )}
    </div>
  )
}

function Badge({
  variant,
  className,
  children,
}: {
  variant: 'success' | 'warning' | 'error'
  className?: string
  children: React.ReactNode
}) {
  const variants = {
    success: 'bg-success/10 text-success border-success/20',
    warning: 'bg-warning/10 text-warning border-warning/20',
    error: 'bg-error/10 text-error border-error/20',
  }
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-xs font-medium ${variants[variant]} ${className || ''}`}
    >
      {children}
    </span>
  )
}
