import { expect, test } from '@playwright/test'
import { fakeApi, ticket } from './fakeApi.ts'

test('a visitor opens the catalog, filters and opens a ticket', async ({ page }) => {
  const unexpected = await fakeApi(page, { logged: false })

  await page.goto('/chamados')
  await expect(page.getByRole('heading', { name: 'Nenhum chamado por aqui' })).toBeVisible()

  // The radio itself is visually hidden: a person clicks its label
  await page.getByText('Médio', { exact: true }).click()
  await expect(page).toHaveURL(/difficulty=MEDIUM/)
  await page.getByRole('link', { name: `Ver chamado: ${ticket.title}` }).click()

  await expect(page.getByRole('heading', { level: 1, name: ticket.title })).toBeVisible()
  await expect(page.getByRole('link', { name: 'Entrar com GitHub' })).toBeVisible()
  expect(unexpected).toEqual([])
})

test('a logged user starts and delivers a ticket and sees the badge', async ({ page }) => {
  const unexpected = await fakeApi(page, { logged: true })

  await page.goto('/chamados/1')
  await page.getByRole('button', { name: 'Iniciar chamado' }).click()
  await page.getByRole('textbox', { name: 'Link da sua solução' }).fill('https://github.com/anasouza/solucao')
  await page.getByRole('button', { name: 'Entregar solução' }).click()

  await expect(page.getByText('CI passando')).toBeVisible()
  await expect(page.getByRole('link', { name: 'github.com/anasouza/solucao' })).toBeVisible()
  expect(unexpected).toEqual([])
})
