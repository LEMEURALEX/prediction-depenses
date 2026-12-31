import { useEffect, useState } from 'react'

function App() {
  const [message, setMessage] = useState('Chargement…')

  useEffect(() => {
    const controleur = new AbortController()
    fetch('/api/utilisateurs/moi', { signal: controleur.signal })
      .then((reponse) => {
        if (reponse.ok) setMessage('Connecté')
        else if (reponse.status === 401) setMessage('Non connecté')
        // Réponse du proxy quand le backend est arrêté
        else if (reponse.status === 502) setMessage('API injoignable')
        else setMessage(`Erreur ${reponse.status}`)
      })
      .catch(() => {
        if (!controleur.signal.aborted) setMessage('API injoignable')
      })
    return () => controleur.abort()
  }, [])

  return (
    <main>
      <h1>Prédiction des dépenses</h1>
      <p role="status">{message}</p>
    </main>
  )
}

export default App
