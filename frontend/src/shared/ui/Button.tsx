import type { ComponentProps } from 'react'
import { buttonClass, type ButtonVariant } from './buttonClass.ts'

type ButtonProps = ComponentProps<'button'> & { variant?: ButtonVariant }

export function Button({ variant, type = 'button', className = '', ...props }: ButtonProps) {
  return <button type={type} className={`${buttonClass(variant)} ${className}`} {...props} />
}
