package ma.dentalsoft.domain;

public class Antecedent extends BaseEntity {
    private String nom;
    private String categorie;
    private String niveauRisque; // FAIBLE | MOYEN | ELEVE

    public Antecedent() { super(); }

    public String getNom() { return nom; }
    public void setNom(String nom) { this.nom = nom; }
    public String getCategorie() { return categorie; }
    public void setCategorie(String categorie) { this.categorie = categorie; }
    public String getNiveauRisque() { return niveauRisque; }
    public void setNiveauRisque(String niveauRisque) { this.niveauRisque = niveauRisque; }

    @Override
    public String toString() { return nom; }
}