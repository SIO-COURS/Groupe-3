package fr.sio.sporteo.metier;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import fr.sio.sporteo.model.Magasin;

/**
 * « Le magasin le plus proche de chez moi » : on situe le client grâce au département de son code postal
 * (position de la préfecture), puis on mesure la distance à vol d'oiseau jusqu'à chaque magasin.
 * Aucune géolocalisation du téléphone : rien d'autre que le code postal saisi n'est utilisé (RGPD).
 */
public final class Proximite {

    private static final double RAYON_TERRE_KM = 6371;
    private static final Map<String, double[]> DEPARTEMENTS = new HashMap<>();

    static {
        String[] lignes = {
                "01 46.205 5.226", "02 49.564 3.620", "03 46.566 3.333", "04 44.092 6.236", "05 44.559 6.079",
                "06 43.710 7.262", "07 44.735 4.599", "08 49.773 4.720", "09 42.965 1.607", "10 48.297 4.074",
                "11 43.213 2.351", "12 44.350 2.575", "13 43.296 5.370", "14 49.183 -0.370", "15 44.926 2.440",
                "16 45.648 0.156", "17 46.160 -1.151", "18 47.081 2.399", "19 45.267 1.770", "20 41.919 8.738",
                "21 47.322 5.041", "22 48.514 -2.765", "23 46.171 1.871", "24 45.184 0.721", "25 47.238 6.024",
                "26 44.933 4.892", "27 49.024 1.151", "28 48.446 1.489", "29 47.996 -4.102", "30 43.837 4.360",
                "31 43.605 1.444", "32 43.646 0.586", "33 44.838 -0.579", "34 43.611 3.877", "35 48.117 -1.678",
                "36 46.811 1.687", "37 47.394 0.685", "38 45.188 5.725", "39 46.675 5.555", "40 43.894 -0.500",
                "41 47.586 1.336", "42 45.439 4.387", "43 45.043 3.885", "44 47.218 -1.554", "45 47.903 1.909",
                "46 44.448 1.441", "47 44.203 0.616", "48 44.518 3.500", "49 47.478 -0.563", "50 49.116 -1.091",
                "51 48.957 4.365", "52 48.111 5.139", "53 48.073 -0.770", "54 48.692 6.184", "55 48.772 5.160",
                "56 47.658 -2.760", "57 49.119 6.176", "58 46.990 3.159", "59 50.629 3.057", "60 49.430 2.081",
                "61 48.432 0.091", "62 50.291 2.777", "63 45.777 3.087", "64 43.295 -0.370", "65 43.233 0.078",
                "66 42.688 2.895", "67 48.573 7.752", "68 48.079 7.358", "69 45.764 4.836", "70 47.622 6.155",
                "71 46.307 4.828", "72 48.006 0.199", "73 45.564 5.918", "74 45.899 6.129", "75 48.857 2.352",
                "76 49.443 1.100", "77 48.540 2.661", "78 48.805 2.120", "79 46.323 -0.459", "80 49.894 2.296",
                "81 43.929 2.148", "82 44.018 1.355", "83 43.124 5.928", "84 43.949 4.806", "85 46.670 -1.426",
                "86 46.580 0.340", "87 45.833 1.262", "88 48.173 6.450", "89 47.798 3.567", "90 47.638 6.863",
                "91 48.629 2.441", "92 48.892 2.207", "93 48.909 2.440", "94 48.790 2.455", "95 49.036 2.076"};
        for (String ligne : lignes) {
            String[] morceaux = ligne.split(" ");
            DEPARTEMENTS.put(morceaux[0], new double[]{Double.parseDouble(morceaux[1]), Double.parseDouble(morceaux[2])});
        }
    }

    private Proximite() {
    }

    /** Position approximative (latitude, longitude) d'un code postal de métropole, ou null. */
    public static double[] position(String codePostal) {
        if (codePostal == null || !codePostal.trim().matches("\\d{5}")) {
            return null;
        }
        return DEPARTEMENTS.get(codePostal.trim().substring(0, 2));
    }

    /** Distance à vol d'oiseau en km (formule de haversine). */
    public static double distanceKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2) + Math.cos(Math.toRadians(lat1))
                * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return 2 * RAYON_TERRE_KM * Math.asin(Math.sqrt(a));
    }

    /** Distance en km entre le code postal et le magasin, arrondie ; null si le code postal est inconnu. */
    public static Integer distanceKm(String codePostal, Magasin m) {
        double[] ici = position(codePostal);
        return ici == null ? null : (int) Math.round(distanceKm(ici[0], ici[1], m.latitude, m.longitude));
    }

    /**
     * « ≈ 393 km », ou « < 15 km » quand c'est tout près : on ne connaît que le département du client
     * (sa préfecture), afficher « 0 km » laisserait croire à une précision qu'on n'a pas.
     */
    public static String texteDistance(Integer km) {
        if (km == null) {
            return null;
        }
        return km < 15 ? "< 15 km" : "≈ " + km + " km";
    }

    /** Le magasin le plus proche de ce code postal, ou null si on ne sait pas le situer. */
    public static Magasin plusProche(String codePostal, List<Magasin> magasins) {
        Magasin meilleur = null;
        Integer meilleureDistance = null;
        for (Magasin m : magasins) {
            Integer d = distanceKm(codePostal, m);
            if (d != null && (meilleureDistance == null || d < meilleureDistance)) {
                meilleur = m;
                meilleureDistance = d;
            }
        }
        return meilleur;
    }
}
