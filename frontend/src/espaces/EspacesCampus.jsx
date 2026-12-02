import { useState } from 'react';
import ListeEspaces from '../admin/ListeEspaces.jsx';
import RechercheAvancee from './RechercheAvancee.jsx';

// Page « Espaces » des étudiants et enseignants : recherche avancée (SC-202) + liste.
export default function EspacesCampus({ onNonConnecte }) {
  const [resultats, setResultats] = useState(null);

  return (
    <>
      <RechercheAvancee onResultats={setResultats} onNonConnecte={onNonConnecte} />
      <ListeEspaces onNonConnecte={onNonConnecte} resultatsRecherche={resultats} />
    </>
  );
}