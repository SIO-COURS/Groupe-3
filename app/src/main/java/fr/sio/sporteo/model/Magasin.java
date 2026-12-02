package fr.sio.sporteo.model;

/** Un magasin Sporteo (table MAGASIN) : ce que le client voit dans « Mon magasin ». */
public class Magasin {
    public final int id;
    public final String nom;
    public final String adresse;
    public final String codePostal;
    public final String ville;
    public final String telephone;
    public final String horaires;
    public final double latitude;
    public final double longitude;

    public Magasin(int id, String nom, String adresse, String codePostal, String ville, String telephone,
                   String horaires, double latitude, double longitude) {
        this.id = id;
        this.nom = nom;
        this.adresse = adresse;
        this.codePostal = codePostal;
        this.ville = ville;
        this.telephone = telephone;
        this.horaires = horaires;
        this.latitude = latitude;
        this.longitude = longitude;
    }

    /** « 52 rue de Rivoli, 75004 Paris » */
    public String adresseComplete() {
        return adresse + ", " + codePostal + " " + ville;
    }
}
