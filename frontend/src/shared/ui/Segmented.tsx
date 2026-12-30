import { useId } from 'react'

type SegmentedProps<T extends string> = {
  legend: string
  options: readonly { value: T; label: string }[]
  value: T
  onChange: (value: T) => void
  // strong: difficulty filter. soft: type filter
  tone?: 'strong' | 'soft'
}

const selected = {
  strong: 'peer-checked:bg-navy peer-checked:text-cream',
  soft: 'peer-checked:bg-paper',
}

// Native radios, so arrow keys and screen readers work without extra code
export function Segmented<T extends string>({
  legend,
  options,
  value,
  onChange,
  tone = 'strong',
}: SegmentedProps<T>) {
  const name = useId()

  return (
    <fieldset>
      <legend className="sr-only">{legend}</legend>
      <div className="inline-flex rounded-control bg-sand p-1">
        {options.map((option) => (
          <label key={option.value} className="cursor-pointer">
            <input
              type="radio"
              name={name}
              value={option.value}
              checked={option.value === value}
              onChange={() => {
                onChange(option.value)
              }}
              className="peer sr-only"
            />
            <span
              className={`block rounded-control px-3.5 py-1.5 font-bold peer-focus-visible:outline-2 peer-focus-visible:outline-orange-dark ${selected[tone]}`}
            >
              {option.label}
            </span>
          </label>
        ))}
      </div>
    </fieldset>
  )
}
