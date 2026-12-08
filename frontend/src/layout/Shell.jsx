import Cloche from '../Cloche.jsx';
import LogoutButton from '../LogoutButton.jsx';
import './shell.css';

// Mise en page commune à toutes les pages connectées :
// une barre du haut avec la marque, la navigation selon le rôle, la cloche et le compte.

const NAVIGATION = {
  ETUDIANT: [
    { chemin: '/accueil', libelle: 'Accueil' },
    { chemin: '/espaces', libelle: 'Espaces' },
    { chemin: '/reservations', libelle: 'Mes réservations' },
    { chemin: '/reservations/historique', libelle: 'Historique des réservations' },
    { chemin: '/signalements', libelle: 'Mes signalements' },
  ],
  ENSEIGNANT: [
    { chemin: '/accueil', libelle: 'Accueil' },
    { chemin: '/espaces', libelle: 'Espaces' },
    { chemin: '/reservations', libelle: 'Mes réservations' },
    { chemin: '/reservations/historique', libelle: 'Historique des réservations' },
    { chemin: '/signalements', libelle: 'Mes signalements' },
  ],
  ADMINISTRATEUR: [
    { chemin: '/accueil?onglet=tableau-de-bord', libelle: 'Tableau de bord', onglet: 'tableau-de-bord' },
    { chemin: '/accueil?onglet=statistiques', libelle: 'Statistiques', onglet: 'statistiques' },
    { chemin: '/accueil?onglet=comptes', libelle: 'Comptes', onglet: 'comptes' },
    { chemin: '/accueil?onglet=espaces', libelle: 'Espaces', onglet: 'espaces' },
    { chemin: '/accueil?onglet=reservations', libelle: 'Réservations', onglet: 'reservations' },
    { chemin: '/reservations/historique', libelle: 'Historique des réservations' },
    { chemin: '/accueil?onglet=annonces', libelle: 'Annonces', onglet: 'annonces' },
    { chemin: '/accueil?onglet=signalements', libelle: 'Signalements', onglet: 'signalements' },
  ],
};

const LIBELLES_ROLE = {
  ETUDIANT: 'Étudiant',
  ENSEIGNANT: 'Enseignant',
  ADMINISTRATEUR: 'Administrateur',
};

function initiales(utilisateur) {
  return `${utilisateur.prenom?.[0] || ''}${utilisateur.nom?.[0] || ''}`.toUpperCase() || 'SC';
}

/** Lien actif : même page (et même onglet pour l'administrateur). */
function estActif(lien, chemin, onglet) {
  if (lien.onglet) return chemin === '/accueil' && onglet === lien.onglet;
  if (lien.chemin === '/espaces') return chemin === '/espaces' || chemin.startsWith('/espaces/');
  return chemin === lien.chemin;
}

export default function Shell({ utilisateur, chemin, onglet, naviguer, onDeconnexion, onMonCompte, children }) {
  const liens = NAVIGATION[utilisateur.role] || [];

  function aller(evenement, vers) {
    evenement.preventDefault();
    naviguer(vers);
  }

  return (
    <div className="sc-app admin-shell">
      <header className="sc-barre">
        <div className="sc-barre-interieur">
          <a className="sc-marque" href="/accueil" onClick={(e) => aller(e, liens[0]?.chemin || '/accueil')}>
            <span className="sc-logo" aria-hidden="true">SC</span>
            <span>SmartCampus</span>
          </a>

          <nav className="sc-nav" aria-label="Navigation principale">
            {liens.map((lien) => {
              const actif = estActif(lien, chemin, onglet);
              return (
                <a
                  key={lien.chemin}
                  href={lien.chemin}
                  className={actif ? 'sc-nav-lien actif' : 'sc-nav-lien'}
                  aria-current={actif ? 'page' : undefined}
                  onClick={(e) => aller(e, lien.chemin)}
                >
                  {lien.libelle}
                </a>
              );
            })}
          </nav>

          <div className="sc-compte">
            <Cloche />
            <button
              type="button"
              className="sc-utilisateur"
              title="Mon compte : changer mon mot de passe"
              onClick={onMonCompte}
            >
              <span className="sc-avatar" aria-hidden="true">{initiales(utilisateur)}</span>
              <span className="sc-utilisateur-texte">
                <strong>{utilisateur.prenom} {utilisateur.nom}</strong>
                <small>{LIBELLES_ROLE[utilisateur.role] || utilisateur.role}</small>
              </span>
            </button>
            <LogoutButton onLogout={onDeconnexion} />
          </div>
        </div>
      </header>

      <main className="sc-page">{children}</main>

      <footer className="sc-pied">SmartCampus · ENSA Khouribga · Votre campus, au même endroit.</footer>
    </div>
  );
}
