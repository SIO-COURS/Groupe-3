package fr.sio.sporteo.model;

/** Quantité d'une variante dans un magasin. 0 = rupture (ou aucune ligne en base). */
public class DispoMagasin {

    private final int idMagasin;
    private final String nomMagasin;
    private final int quantite;

    public DispoMagasin(int idMagasin, String nomMagasin, int quantite) {
        this.idMagasin = idMagasin;
        this.nomMagasin = nomMagasin;
        this.quantite = quantite;
    }

    public int getIdMagasin() {
        return idMagasin;
    }

    public String getNomMagasin() {
        return nomMagasin;
    }

    public int getQuantite() {
        return quantite;
    }
}
