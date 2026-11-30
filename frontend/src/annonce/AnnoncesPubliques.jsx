import { useEffect, useState } from 'react';
import './annonces-publiques.css';

function dateHeure(valeur) {
  const date = new Date(valeur);
  if (!valeur || Number.isNaN(date.getTime())) return '—';
  return date.toLocaleString('fr-FR', { dateStyle: 'medium', timeStyle: 'short' });
}

export default function AnnoncesPubliques() {
  const [annonces, setAnnonces] = useState([]);
  const [erreur, setErreur] = useState('');

  useEffect(() => {
    let active = true;

    async function charger() {
      try {
        const reponse = await fetch('/api/annonces', { credentials: 'include' });
        if (!reponse.ok) {
          if (reponse.status === 401) throw new Error('Votre session a expiré. Reconnectez-vous.');
          throw new Error('Impossible de charger les annonces du campus.');
        }
        const resultat = await reponse.json();
        if (active) setAnnonces(resultat);
      } catch (e) {
        if (active) setErreur(e.message || 'Impossible de charger les annonces du campus.');
      }
    }

    charger();
    return () => {
      active = false;
    };
  }, []);

  if (erreur) {
    return <p className="annonces-publiques-erreur" role="alert">{erreur}</p>;
  }
  if (annonces.length === 0) return null;

  return (
    <section className="annonces-publiques" aria-labelledby="titre-annonces-publiques">
      <header>
        <p className="eyebrow">INFORMATIONS</p>
        <h2 id="titre-annonces-publiques">Annonces du campus</h2>
      </header>
      <div className="annonces-publiques-liste">
        {annonces.map((annonce) => (
          <article className="annonce-publique" key={annonce.id}>
            <h3>{annonce.titre}</h3>
            <p>{annonce.contenu}</p>
            <small>Publié le {dateHeure(annonce.publieeLe)}</small>
          </article>
        ))}
      </div>
    </section>
  );
}
