package fr.sio.sporteo;

import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import com.example.groupe3sporteo.R;

/**
 * Écran vide créé par Android Studio avec le projet, gardé mais plus utilisé.
 * L'appli démarre sur auth/Connexion (voir AndroidManifest.xml, « LAUNCHER »).
 */
public class MainActivity extends AppCompatActivity {

    /** Affiche la mise en page vide d'origine (activity_main.xml). */
    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }
}