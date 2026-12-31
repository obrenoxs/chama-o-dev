type PaginationProps = {
  // Zero-based, as in the API
  page: number
  totalPages: number
  onChange: (page: number) => void
}

const button =
  'size-8 rounded-control font-bold cursor-pointer disabled:cursor-default disabled:opacity-40'

export function Pagination({ page, totalPages, onChange }: PaginationProps) {
  if (totalPages <= 1) {
    return null
  }

  return (
    <nav aria-label="Paginação" className="flex flex-wrap justify-center gap-1.5">
      <button
        type="button"
        aria-label="Página anterior"
        className={button}
        disabled={page <= 0}
        onClick={() => {
          onChange(page - 1)
        }}
      >
        ‹
      </button>
      {Array.from({ length: totalPages }, (_, index) => (
        <button
          key={index}
          type="button"
          aria-label={`Página ${String(index + 1)}`}
          aria-current={index === page ? 'page' : undefined}
          className={`${button} ${index === page ? 'bg-navy text-cream' : ''}`}
          onClick={() => {
            onChange(index)
          }}
        >
          {index + 1}
        </button>
      ))}
      <button
        type="button"
        aria-label="Próxima página"
        className={button}
        disabled={page >= totalPages - 1}
        onClick={() => {
          onChange(page + 1)
        }}
      >
        ›
      </button>
    </nav>
  )
}
