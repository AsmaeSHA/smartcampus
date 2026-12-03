import AnnoncesPubliques from '../annonce/AnnoncesPubliques.jsx';
import CampusMap from '../CampusMap.jsx';

// Accueil commun à l'étudiant et à l'enseignant : raccourcis, annonces, profil et sécurité.

function Icone({ children }) {
  return (
    <svg viewBox="0 0 24 24" width="22" height="22" fill="none" stroke="currentColor" strokeWidth="1.8"
      strokeLinecap="round" strokeLinejoin="round" aria-hidden="true">{children}</svg>
  );
}

const RACCOURCIS = [
  {
    chemin: '/espaces',
    titre: 'Consulter les espaces',
    texte: 'Voir les salles, leurs disponibilités, et demander une réservation.',
    icone: <path d="M4 21V8l8-5 8 5v13M9 21v-6h6v6" />,
  },
  {
    chemin: '/reservations',
    titre: 'Mes réservations',
    texte: 'Suivre vos demandes et annuler jusqu’à 24 h avant le début.',
    icone: <><rect x="4" y="5" width="16" height="15" rx="2" /><path d="M4 10h16M9 3v4M15 3v4" /></>,
  },
  {
    chemin: '/reservations/historique',
    titre: 'Historique des réservations',
    texte: 'Retrouvez les décisions et le détail de vos demandes précédentes.',
    icone: <><path d="M3 12a9 9 0 109-9 9.7 9.7 0 00-6.4 2.4L3 8" /><path d="M3 3v5h5M12 7v5l3 2" /></>,
  },
  {
    chemin: '/signalements',
    titre: 'Mes signalements',
    texte: 'Signaler un problème dans une salle et suivre son traitement.',
    icone: <path d="M12 9v4M12 17h.01M10.3 4l-8 14a2 2 0 001.7 3h16a2 2 0 001.7-3l-8-14a2 2 0 00-3.4 0z" />,
  },
];

function Info({ label, value }) {
  return <div className="profil-info"><span>{label}</span><strong>{value || 'Non renseigné'}</strong></div>;
}

export default function Accueil({ utilisateur, surtitre, description, titreProfil, infos, naviguer, onChangerMotDePasse }) {
  return (
    <div className="sc-accueil">
      {/* Bandeau d'accueil : le même plan du campus que sur la page de connexion */}
      <section className="sc-hero">
        <div className="sc-hero-texte">
          <p className="sc-surtitre">{surtitre}</p>
          <h1>Bonjour, {utilisateur.prenom}</h1>
          <span className="sc-trajet" aria-hidden="true" />
          <p>{description}</p>
        </div>
        <div className="sc-hero-plan"><CampusMap /></div>
      </section>

      <nav className="sc-raccourcis" aria-label="Raccourcis">
        {RACCOURCIS.map((r, index) => (
          <a key={r.chemin} href={r.chemin} className="sc-raccourci"
            onClick={(e) => { e.preventDefault(); naviguer(r.chemin); }}>
            <span className="sc-etape" aria-hidden="true">0{index + 1}</span>
            <span className="sc-raccourci-icone"><Icone>{r.icone}</Icone></span>
            <span className="sc-raccourci-texte">
              <strong>{r.titre}</strong>
              <span>{r.texte}</span>
            </span>
            <span className="sc-raccourci-fleche" aria-hidden="true">→</span>
          </a>
        ))}
      </nav>

      <AnnoncesPubliques />

      <section className="role-content-grid">
        <article className="role-card profil-card">
          <div className="role-card-heading">
            <div><p className="eyebrow">Votre profil</p><h2>{titreProfil}</h2></div>
          </div>
          <div className="profil-grid">
            {infos.map(([label, value]) => <Info key={label} label={label} value={value} />)}
          </div>
          <div className="profil-email"><span>Adresse institutionnelle</span><strong>{utilisateur.email}</strong></div>
        </article>
        <aside className="role-card account-card">
          <p className="eyebrow">Compte</p>
          <h2>Votre sécurité</h2>
          <p>Gardez votre mot de passe confidentiel et choisissez un mot de passe difficile à deviner.</p>
          <button className="bouton-secondaire" type="button" onClick={onChangerMotDePasse}>Changer mon mot de passe</button>
        </aside>
      </section>
    </div>
  );
}
