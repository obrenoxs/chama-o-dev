import { Route, Routes } from 'react-router'

export function App() {
  return (
    <Routes>
      <Route
        path="*"
        element={
          <main>
            <h1>Chama o Dev</h1>
            <p>Estamos montando as telas</p>
          </main>
        }
      />
    </Routes>
  )
}
