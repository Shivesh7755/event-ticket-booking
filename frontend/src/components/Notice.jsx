/** A coloured message bar. Success messages use role="status", errors use role="alert". */
export default function Notice({ kind = 'success', children, onDismiss }) {
  const styles =
    kind === 'error'
      ? 'bg-rose-50 text-rose-800 ring-rose-200'
      : 'bg-emerald-50 text-emerald-800 ring-emerald-200'
  return (
    <div
      role={kind === 'error' ? 'alert' : 'status'}
      className={`mb-5 flex items-start justify-between gap-3 rounded-xl px-4 py-3 text-sm font-medium ring-1 ${styles}`}
    >
      <span>{children}</span>
      {onDismiss && (
        <button type="button" aria-label="Dismiss message" className="text-lg leading-none opacity-60 hover:opacity-100" onClick={onDismiss}>
          &times;
        </button>
      )}
    </div>
  )
}
