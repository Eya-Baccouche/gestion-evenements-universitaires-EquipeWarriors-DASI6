import React, { createContext, useCallback, useContext, useState } from 'react';
import { CheckCircle2, AlertCircle, Info, X, Loader2 } from 'lucide-react';

const ToastContext = createContext(null);

export function ToastProvider({ children }) {
  const [toasts, setToasts] = useState([]);

  const remove = useCallback((id) => {
    setToasts((prev) => prev.filter((t) => t.id !== id));
  }, []);

  const notify = useCallback(
    (title, description = '', variant = 'success') => {
      const id = Date.now() + Math.random();
      setToasts((prev) => [...prev, { id, title, description, variant }]);
      setTimeout(() => remove(id), 5000);
    },
    [remove]
  );

  return (
    <ToastContext.Provider value={{ notify }}>
      {children}
      <div className="fixed bottom-5 right-5 z-50 flex max-w-md flex-col gap-2.5">
        {toasts.map((t) => {
          const styles =
            t.variant === 'error'
              ? 'border-rose-500/35 bg-[#151b28]/95 text-rose-100'
              : t.variant === 'info'
                ? 'border-sky-500/35 bg-[#151b28]/95 text-slate-100'
                : 'border-emerald-500/35 bg-[#151b28]/95 text-slate-100';
          const Icon =
            t.variant === 'error'
              ? AlertCircle
              : t.variant === 'info'
                ? Info
                : CheckCircle2;
          const iconColor =
            t.variant === 'error'
              ? 'text-rose-400'
              : t.variant === 'info'
                ? 'text-sky-400'
                : 'text-emerald-400';

          return (
            <div
              key={t.id}
              className={`flex items-start gap-3 rounded-2xl border px-4 py-3.5 shadow-2xl backdrop-blur-xl ${styles}`}
            >
              <Icon className={`mt-0.5 h-5 w-5 shrink-0 ${iconColor}`} />
              <div className="min-w-0 flex-1">
                <p className="text-sm font-semibold text-white">{t.title}</p>
                {t.description && (
                  <p className="mt-0.5 text-xs text-slate-300">{t.description}</p>
                )}
              </div>
              <button
                onClick={() => remove(t.id)}
                className="rounded-lg p-1 text-slate-400 hover:bg-white/10 hover:text-white"
              >
                <X className="h-4 w-4" />
              </button>
            </div>
          );
        })}
      </div>
    </ToastContext.Provider>
  );
}

export function useToast() {
  return useContext(ToastContext);
}

export function PageHeader({ eyebrow, title, subtitle, actions }) {
  return (
    <div className="mb-7 flex flex-col gap-4 sm:flex-row sm:items-end sm:justify-between">
      <div>
        {eyebrow && (
          <span className="inline-flex items-center gap-1.5 rounded-full border border-crimson-500/30 bg-crimson-500/10 px-3 py-1 text-[11px] font-semibold uppercase tracking-wider text-crimson-300">
            {eyebrow}
          </span>
        )}
        <h1 className="mt-2 font-display text-2xl font-bold text-white sm:text-3xl">
          {title}
        </h1>
        {subtitle && (
          <p className="mt-1.5 max-w-2xl text-sm text-slate-400">{subtitle}</p>
        )}
      </div>
      {actions && <div className="flex flex-wrap items-center gap-2.5">{actions}</div>}
    </div>
  );
}

export function StatCard({ label, value, hint, icon: Icon, accent = 'slate' }) {
  const accentMap = {
    crimson: 'bg-crimson-500/15 text-crimson-400 border-crimson-500/25',
    emerald: 'bg-emerald-500/15 text-emerald-400 border-emerald-500/25',
    sky: 'bg-sky-500/15 text-sky-400 border-sky-500/25',
    amber: 'bg-amber-500/15 text-amber-400 border-amber-500/25',
    slate: 'bg-white/10 text-slate-300 border-white/15',
  };
  return (
    <div className="glass-card glass-card-hover rounded-2xl p-5">
      <div className="flex items-start justify-between gap-3">
        <div>
          <p className="text-xs font-semibold uppercase tracking-wider text-slate-400">
            {label}
          </p>
          <p className="mt-2 font-display text-2xl font-bold text-white sm:text-3xl">
            {value}
          </p>
          {hint && <p className="mt-1 text-xs text-slate-400">{hint}</p>}
        </div>
        {Icon && (
          <div
            className={`flex h-11 w-11 shrink-0 items-center justify-center rounded-xl border ${accentMap[accent] || accentMap.slate}`}
          >
            <Icon className="h-5 w-5" />
          </div>
        )}
      </div>
    </div>
  );
}

const BADGE_VARIANTS = {
  PUBLIE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  EN_COURS: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
  INSCRIPTION_OUVERTE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  EVALUATION: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
  OUVERTE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  VALIDEE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  PAYE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  ACCEPTEE: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
  APPROUVE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  DISPONIBLE: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  BON_ETAT: 'bg-emerald-500/15 text-emerald-300 border-emerald-500/30',
  PLANIFIEE: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  BROUILLON: 'bg-white/10 text-slate-300 border-white/15',
  EN_ATTENTE: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  SOLLICITATION: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  RESERVE: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
  EMPRUNTE: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
  RESTITUE: 'bg-teal-500/15 text-teal-300 border-teal-500/30',
  TERMINEE: 'bg-white/10 text-slate-300 border-white/15',
  TERMINE: 'bg-white/10 text-slate-300 border-white/15',
  ANNULE: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  ANNULEE: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  REFUSEE: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  ENDOMMAGE: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  MANQUANT: 'bg-rose-500/15 text-rose-300 border-rose-500/30',
  URGENT: 'bg-crimson-500/20 text-crimson-300 border-crimson-500/35',
  DEADLINE: 'bg-amber-500/15 text-amber-300 border-amber-500/30',
  INFO: 'bg-sky-500/15 text-sky-300 border-sky-500/30',
  LOGISTIQUE: 'bg-indigo-500/15 text-indigo-300 border-indigo-500/30',
};

const LABEL_MAP = {
  PUBLIE: 'Publié',
  EN_COURS: 'En cours',
  INSCRIPTION_OUVERTE: 'Inscriptions ouvertes',
  EVALUATION: 'Évaluation jury',
  OUVERTE: 'Ouverte',
  PLANIFIEE: 'Planifiée',
  TERMINEE: 'Terminée',
  TERMINE: 'Terminé',
  BROUILLON: 'Brouillon',
  ANNULE: 'Annulé',
  ANNULEE: 'Annulée',
  EN_ATTENTE: 'En attente',
  VALIDEE: 'Validée',
  PAYE: 'Validée & Payée',
  ACCEPTEE: 'Acceptée',
  REFUSEE: 'Refusée',
  DISPONIBLE: 'Disponible',
  RESERVE: 'Réservé',
  EMPRUNTE: 'Emprunté',
  RESTITUE: 'Restitué',
  BON_ETAT: 'Bon état',
  ENDOMMAGE: 'Endommagé',
  MANQUANT: 'Manquant',
  APPROUVE: 'Approuvé',
};

export function StatusBadge({ status }) {
  const key = String(status || '').toUpperCase();
  const cls =
    BADGE_VARIANTS[key] || 'bg-white/10 text-slate-300 border-white/15';
  return (
    <span
      className={`inline-flex items-center rounded-full border px-2.5 py-0.5 text-[11px] font-semibold tracking-wide ${cls}`}
    >
      {LABEL_MAP[key] || status || '—'}
    </span>
  );
}

export function Modal({ open, onClose, title, subtitle, children, size = 'md' }) {
  if (!open) return null;
  const maxW =
    size === 'lg' ? 'max-w-2xl' : size === 'xl' ? 'max-w-4xl' : 'max-w-lg';
  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center bg-black/65 p-4 backdrop-blur-md">
      <div
        className={`glass-panel max-h-[90vh] w-full ${maxW} overflow-y-auto rounded-3xl border-t-2 border-t-crimson-600 bg-[#141a26]/95 p-6 shadow-2xl`}
      >
        <div className="mb-5 flex items-start justify-between gap-4 border-b border-white/10 pb-4">
          <div>
            <h3 className="font-display text-lg font-bold text-white">
              {title}
            </h3>
            {subtitle && (
              <p className="mt-0.5 text-xs text-slate-400">{subtitle}</p>
            )}
          </div>
          <button
            onClick={onClose}
            className="rounded-xl p-1.5 text-slate-400 transition hover:bg-white/10 hover:text-white"
          >
            <X className="h-5 w-5" />
          </button>
        </div>
        {children}
      </div>
    </div>
  );
}

export function EmptyState({ icon: Icon, title, description, action }) {
  return (
    <div className="glass-card flex flex-col items-center justify-center rounded-3xl px-6 py-14 text-center">
      {Icon && (
        <div className="mb-4 flex h-14 w-14 items-center justify-center rounded-2xl border border-white/10 bg-white/[0.05] text-slate-300">
          <Icon className="h-6 w-6" />
        </div>
      )}
      <h3 className="font-display text-base font-bold text-white">{title}</h3>
      {description && (
        <p className="mt-1.5 max-w-md text-sm text-slate-400">{description}</p>
      )}
      {action && <div className="mt-5">{action}</div>}
    </div>
  );
}

export function LoadingState({ label = 'Chargement en cours...' }) {
  return (
    <div className="flex flex-col items-center justify-center py-20 text-slate-400">
      <Loader2 className="h-7 w-7 animate-spin text-crimson-500" />
      <p className="mt-3 text-sm font-medium">{label}</p>
    </div>
  );
}
