package fr.sio.sporteo.ui;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.http.HttpResponseCache;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;
import android.util.LruCache;
import android.view.View;
import android.widget.ImageView;

import com.example.groupe3sporteo.R;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Les photos des produits, téléchargées depuis leur adresse (colonne IMAGE_PRODUIT, Wikimedia Commons).
 *
 * L'image « photo » reste cachée tant que la photo n'est pas arrivée : on voit en dessous l'illustration
 * du rayon (ui/Visuel). Sans réseau ou sans photo, l'illustration reste : l'appli marche toujours.
 *
 *  - en mémoire : les photos déjà vues s'affichent instantanément (cache LRU) ;
 *  - sur le téléphone : HttpResponseCache garde les fichiers 50 Mo (pas de nouveau téléchargement) ;
 *  - liste qui défile : une image recyclée n'affiche jamais la photo d'un autre produit (étiquette tag_photo).
 */
public final class Photo {

    /** Wikimedia demande que chaque application se présente. */
    private static final String AGENT = "Sporteo/1.0 (application Android, projet BTS SIO)";
    private static final int TAILLE_CACHE_DISQUE = 50 * 1024 * 1024;

    private static final ExecutorService TELECHARGEMENTS = Executors.newFixedThreadPool(4);
    private static final Handler ECRAN = new Handler(Looper.getMainLooper());
    private static final Set<String> ECHECS = Collections.synchronizedSet(new HashSet<>());
    private static final LruCache<String, Bitmap> MEMOIRE =
            new LruCache<String, Bitmap>((int) (Runtime.getRuntime().maxMemory() / 1024 / 8)) {
                @Override
                protected int sizeOf(String cle, Bitmap image) {
                    return image.getByteCount() / 1024;
                }
            };
    private static boolean cacheDisquePret;

    private Photo() {
    }

    /** Affiche la photo dans « vue » (cachée tant qu'elle n'est pas arrivée). url null = pas de photo. */
    public static void afficher(ImageView vue, String url) {
        vue.setTag(R.id.tag_photo, url);
        vue.animate().cancel();
        if (url == null || url.isEmpty() || ECHECS.contains(url)) {
            vue.setImageDrawable(null);
            vue.setVisibility(View.GONE);
            return;
        }
        Bitmap deja = MEMOIRE.get(url);
        if (deja != null) {
            vue.setImageBitmap(deja);
            vue.setAlpha(1f);
            vue.setVisibility(View.VISIBLE);
            return;
        }
        vue.setImageDrawable(null);
        vue.setVisibility(View.GONE);
        preparerCacheDisque(vue.getContext());
        TELECHARGEMENTS.execute(() -> {
            Bitmap image = telecharger(url);
            ECRAN.post(() -> {
                if (image == null || !url.equals(vue.getTag(R.id.tag_photo))) {
                    return;   // échec, ou l'image montre déjà un autre produit
                }
                vue.setImageBitmap(image);
                vue.setAlpha(0f);
                vue.setVisibility(View.VISIBLE);
                vue.animate().alpha(1f).setDuration(180).start();
            });
        });
    }

    /** La même photo en 960 px de large (fiche produit). Les miniatures Commons existent en 500 et 960 px. */
    public static String grande(String url) {
        return url == null ? null : url.replace("/500px-", "/960px-");
    }

    private static synchronized void preparerCacheDisque(Context contexte) {
        if (cacheDisquePret) {
            return;
        }
        cacheDisquePret = true;
        try {
            if (HttpResponseCache.getInstalled() == null) {
                HttpResponseCache.install(new File(contexte.getApplicationContext().getCacheDir(), "photos"),
                        TAILLE_CACHE_DISQUE);
            }
        } catch (IOException e) {
            Log.w("Sporteo", "Pas de cache disque pour les photos", e);
        }
    }

    private static Bitmap telecharger(String url) {
        HttpURLConnection connexion = null;
        try {
            connexion = (HttpURLConnection) new URL(url).openConnection();
            connexion.setRequestProperty("User-Agent", AGENT);
            connexion.setUseCaches(true);
            connexion.setConnectTimeout(8000);
            connexion.setReadTimeout(15000);
            if (connexion.getResponseCode() != HttpURLConnection.HTTP_OK) {
                ECHECS.add(url);
                return null;
            }
            byte[] octets;
            try (InputStream entree = connexion.getInputStream()) {
                ByteArrayOutputStream sortie = new ByteArrayOutputStream();
                byte[] morceau = new byte[16 * 1024];
                int lus;
                while ((lus = entree.read(morceau)) > 0) {
                    sortie.write(morceau, 0, lus);
                }
                octets = sortie.toByteArray();
            }
            Bitmap image = BitmapFactory.decodeByteArray(octets, 0, octets.length);
            if (image == null) {
                ECHECS.add(url);
                return null;
            }
            MEMOIRE.put(url, image);
            return image;
        } catch (IOException | RuntimeException e) {
            Log.w("Sporteo", "Photo indisponible : " + url, e);
            return null;   // pas de réseau : on réessaiera plus tard (pas dans ECHECS)
        } finally {
            if (connexion != null) {
                connexion.disconnect();
            }
        }
    }
}
