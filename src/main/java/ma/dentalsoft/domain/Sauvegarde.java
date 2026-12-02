package ma.dentalsoft.domain;

import java.time.LocalDateTime;

public class Sauvegarde {
    private Long id;
    private String nomFichier;
    private String cheminAcces;
    private long tailleKo;
    private LocalDateTime dateCreation;
    private Long creePar;

    public Sauvegarde() {}

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public String getNomFichier() { return nomFichier; }
    public void setNomFichier(String nomFichier) { this.nomFichier = nomFichier; }
    public String getCheminAcces() { return cheminAcces; }
    public void setCheminAcces(String cheminAcces) { this.cheminAcces = cheminAcces; }
    public long getTailleKo() { return tailleKo; }
    public void setTailleKo(long tailleKo) { this.tailleKo = tailleKo; }
    public LocalDateTime getDateCreation() { return dateCreation; }
    public void setDateCreation(LocalDateTime dateCreation) { this.dateCreation = dateCreation; }
    public Long getCreePar() { return creePar; }
    public void setCreePar(Long creePar) { this.creePar = creePar; }
}