package fr.sio.sporteo.ui;

import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.graphics.drawable.GradientDrawable;
import android.view.View;
import android.widget.ImageView;

import androidx.core.content.ContextCompat;
import androidx.core.graphics.ColorUtils;

import com.example.groupe3sporteo.R;

import java.util.Locale;

/**
 * L'illustration d'un produit ou d'un rayon. Il n'y a pas de photo en base : on choisit une icône d'après
 * le nom de la catégorie, et une couleur d'après l'univers. Le même produit a donc la même allure partout
 * (catalogue, fiche, panier, commande).
 */
public final class Visuel {

    private Visuel() {
    }

    /** L'icône qui ressemble le plus à la catégorie ; à défaut, celle de l'univers. */
    public static int icone(String univers, String categorie) {
        String c = minuscules(categorie);
        if (c.contains("chaussure")) {
            return R.drawable.ic_rayon_chaussure;
        } else if (c.contains("casque")) {
            return R.drawable.ic_rayon_casque;
        } else if (c.contains("haltère") || c.contains("poids")) {
            return R.drawable.ic_rayon_fitness;
        } else if (c.contains("bain")) {
            return R.drawable.ic_rayon_natation;
        } else if (c.contains("textile") || c.contains("veste") || c.contains("maillot")) {
            return R.drawable.ic_rayon_textile;
        } else if (c.contains("sac")) {
            return R.drawable.ic_rayon_sac;
        } else if (c.contains("tente") || c.contains("bivouac")) {
            return R.drawable.ic_rayon_tente;
        } else if (c.contains("accessoires fitness")) {
            return R.drawable.ic_rayon_yoga;
        }
        String u = minuscules(univers);
        if (u.contains("running")) {
            return R.drawable.ic_rayon_running;
        } else if (u.contains("fitness")) {
            return R.drawable.ic_rayon_fitness;
        } else if (u.contains("cyclisme")) {
            return R.drawable.ic_rayon_cyclisme;
        } else if (u.contains("randonnée")) {
            return R.drawable.ic_rayon_randonnee;
        } else if (u.contains("natation")) {
            return R.drawable.ic_rayon_natation;
        } else if (u.contains("collectif")) {
            return R.drawable.ic_rayon_collectif;
        } else if (u.contains("raquette")) {
            return R.drawable.ic_rayon_raquette;
        }
        return R.drawable.ic_nav_panier;
    }

    /** Les deux couleurs du dégradé d'un univers (couleurs.xml, « univers_… »). */
    private static int[] couleurs(Context contexte, String univers) {
        String u = minuscules(univers);
        int debut = R.color.sporteo_bleu;
        int fin = R.color.sporteo_turquoise;
        if (u.contains("running")) {
            debut = R.color.univers_running_1;
            fin = R.color.univers_running_2;
        } else if (u.contains("fitness")) {
            debut = R.color.univers_fitness_1;
            fin = R.color.univers_fitness_2;
        } else if (u.contains("cyclisme")) {
            debut = R.color.univers_cyclisme_1;
            fin = R.color.univers_cyclisme_2;
        } else if (u.contains("randonnée")) {
            debut = R.color.univers_randonnee_1;
            fin = R.color.univers_randonnee_2;
        } else if (u.contains("natation")) {
            debut = R.color.univers_natation_1;
            fin = R.color.univers_natation_2;
        } else if (u.contains("collectif")) {
            debut = R.color.univers_collectif_1;
            fin = R.color.univers_collectif_2;
        } else if (u.contains("raquette")) {
            debut = R.color.univers_raquette_1;
            fin = R.color.univers_raquette_2;
        }
        return new int[]{ContextCompat.getColor(contexte, debut), ContextCompat.getColor(contexte, fin)};
    }

    /** Couleur vive d'un univers (carte d'univers) : dégradé plein, icône blanche. */
    public static void vif(View fond, ImageView image, String univers, String categorie, int rayonDp) {
        fond.setBackground(degrade(fond.getContext(), couleurs(fond.getContext(), univers), rayonDp));
        image.setImageResource(icone(univers, categorie));
        image.setImageTintList(ColorStateList.valueOf(Color.WHITE));
    }

    /** Version douce (produit) : fond très clair, icône dans la couleur de l'univers. Grisée si en rupture. */
    public static void doux(View fond, ImageView image, String univers, String categorie, int rayonDp, boolean enRupture) {
        Context contexte = fond.getContext();
        int[] vives = couleurs(contexte, univers);
        if (enRupture) {
            int gris = ContextCompat.getColor(contexte, R.color.sporteo_gris_desactive);
            vives = new int[]{gris, gris};
        }
        int[] claires = {ColorUtils.blendARGB(Color.WHITE, vives[1], 0.12f), ColorUtils.blendARGB(Color.WHITE, vives[0], 0.26f)};
        fond.setBackground(degrade(contexte, claires, rayonDp));
        image.setImageResource(icone(univers, categorie));
        image.setImageTintList(ColorStateList.valueOf(vives[0]));
    }

    /** La vraie couleur d'un article (« Noir », « Bleu »…), ou null si on ne la connaît pas. */
    public static Integer couleurArticle(String nom) {
        String c = minuscules(nom);
        String[][] teintes = {{"noir", "#1B1F24"}, {"blanc", "#FFFFFF"}, {"bleu", "#2F6FD6"}, {"rouge", "#D7352B"},
                {"gris", "#9AA3AE"}, {"jaune", "#F5C518"}, {"vert", "#2E9E5B"}, {"orange", "#F47B20"}, {"rose", "#EC6FA4"},
                {"violet", "#7C4DBC"}, {"marron", "#7A4B2A"}, {"beige", "#DCC9A3"}, {"kaki", "#7A7B4A"},
                {"turquoise", "#11C2C2"}};
        for (String[] t : teintes) {
            if (c.startsWith(t[0])) {
                return Color.parseColor(t[1]);
            }
        }
        return null;
    }

    /** Un rond de couleur, cerclé de gris pour que le blanc reste visible. */
    public static GradientDrawable rond(Context contexte, int couleur) {
        GradientDrawable d = new GradientDrawable();
        d.setShape(GradientDrawable.OVAL);
        d.setColor(couleur);
        d.setStroke((int) contexte.getResources().getDisplayMetrics().density,
                ContextCompat.getColor(contexte, R.color.sporteo_gris_desactive));
        return d;
    }

    /** Le rond d'une couleur pour les filtres ; « Multicolore » est un arc-en-ciel. */
    public static GradientDrawable pastilleCouleur(Context contexte, String nom) {
        Integer teinte = couleurArticle(nom);
        GradientDrawable d = rond(contexte, teinte == null ? Color.WHITE : teinte);
        if (teinte == null) {
            d.setGradientType(GradientDrawable.SWEEP_GRADIENT);
            d.setColors(new int[]{Color.parseColor("#D7352B"), Color.parseColor("#F5C518"), Color.parseColor("#2E9E5B"),
                    Color.parseColor("#2F6FD6"), Color.parseColor("#7C4DBC"), Color.parseColor("#D7352B")});
        }
        return d;
    }

    /** Un fond en dégradé aux coins arrondis. */
    private static GradientDrawable degrade(Context contexte, int[] couleurs, int rayonDp) {
        GradientDrawable d = new GradientDrawable(GradientDrawable.Orientation.TL_BR, couleurs);
        d.setCornerRadius(rayonDp * contexte.getResources().getDisplayMetrics().density);
        return d;
    }

    /** Le texte en minuscules (chaîne vide si null), pour comparer sans se soucier des majuscules. */
    private static String minuscules(String texte) {
        return texte == null ? "" : texte.toLowerCase(Locale.FRANCE);
    }
}
