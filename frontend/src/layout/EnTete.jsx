// En-tête commun en haut de chaque page : retour facultatif, surtitre, titre, description et actions.
export default function EnTete({ surtitre, titre, description, actions, retour, onRetour, children }) {
  return (
    <header className="sc-entete">
      {retour && (
        <button type="button" className="sc-retour" onClick={onRetour}>
          <span aria-hidden="true">←</span> {retour}
        </button>
      )}
      <div className="sc-entete-ligne">
        <div className="sc-entete-texte">
          {surtitre && <p className="sc-surtitre">{surtitre}</p>}
          <h1>{titre}</h1>
          <span className="sc-trajet" aria-hidden="true" />
          {description && <p className="sc-description">{description}</p>}
          {children}
        </div>
        {actions && <div className="sc-entete-actions">{actions}</div>}
      </div>
    </header>
  );
}
