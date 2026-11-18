package fr.sio.sporteo.model;

/** Quantité d'une variante dans un magasin. 0 = rupture (ou aucune ligne en base). */
public class DispoMagasin {

    private final String nomMagasin;
    private final int quantite;

    public DispoMagasin(String nomMagasin, int quantite) {
        this.nomMagasin = nomMagasin;
        this.quantite = quantite;
    }

    public String getNomMagasin() {
        return nomMagasin;
    }

    public int getQuantite() {
        return quantite;
    }
}
