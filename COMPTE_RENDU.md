# Compte Rendu — TP Android : Gestion des Contacts (Version 4)

**Technologies :** Kotlin • Android Studio • XML (Material 3) • SQLite (`SQLiteOpenHelper`) • Coroutines • AndroidX Preference • Google Maps SDK  
**Emplacement du projet :** `TP_Contacts_V4/`

---

## 1. Architecture générale de l’application

L’application suit une architecture **Single-Activity** avec séparation claire des responsabilités :

| Couche / Composant | Rôle |
| :--- | :--- |
| **`data/Contact.kt`** | Modèle métier (`id`, `nom`, `prenom`, `telephone`, `email`, `photoUri`, `latitude`, `longitude`). `id` vaut `0L` avant insertion, puis prend la valeur `_id` générée par SQLite. |
| **`data/ContactContract.kt`** | Objet centralisant le nom de la base (`contacts.db`), la version (`1`), le nom de la table (`contacts`) et toutes les colonnes (`_id`, `nom`, `prenom`, `telephone`, `email`, `photo_uri`, `latitude`, `longitude`). |
| **`data/ContactDbHelper.kt`** | Singleton héritant de `SQLiteOpenHelper`, initialisé avec `applicationContext`. Crée la table dans `onCreate()` et insère 6 contacts de démonstration (dont 2 sans coordonnées GPS). |
| **`data/ContactDao.kt`** | Seule classe contenant du SQL. Implémente le CRUD (`insert`, `update`, `delete`, `getAll`, `getById`, `search`) avec requêtes paramétrées (`?`) et fermeture systématique des `Cursor` via `.use { }`. |
| **`prefs/PreferencesManager.kt`** | Centralise la lecture et la conversion des `SharedPreferences` (`taille_police`, `couleur_preferee`, `appel_depuis_liste`) et adapte automatiquement la couleur en thème sombre. |
| **`viewmodel/ContactViewModel.kt`** | `AndroidViewModel` partagé entre les fragments. Exécute les appels DAO hors du thread principal (`viewModelScope` + `withContext(Dispatchers.IO)`). |
| **`ui/MainActivity.kt`** | Héberge les fragments dans un `FragmentContainerView` et gère la `MaterialToolbar` (titre dynamique, flèche retour, menu Paramètres). |
| **`ui/ListeContactsFragment.kt`** | `RecyclerView` + `ContactAdapter` (`DiffUtil`), barre de recherche temps réel, FAB « Nouveau », appel rapide depuis la liste et relecture des préférences dans `onResume()`. |
| **`ui/DetailContactFragment.kt`** | Création, consultation, modification et suppression (`AlertDialog` de confirmation), validation des champs, galerie/caméra persistées en stockage interne, appel, e-mail et accès carte. |
| **`ui/CarteContactFragment.kt`** | Affiche la position du contact sur Google Maps (`SupportMapFragment`) avec marqueur, ou un message explicite si les coordonnées sont absentes/invalides. |
| **`ui/ParametresFragment.kt`** | Hérite de `PreferenceFragmentCompat` et charge `res/xml/preferences.xml`. |

---

## 2. Conception de la base SQLite et choix techniques

### 2.1 Schéma de la table `contacts`
```sql
CREATE TABLE contacts (
    _id        INTEGER PRIMARY KEY AUTOINCREMENT,
    nom        TEXT NOT NULL,
    prenom     TEXT NOT NULL,
    telephone  TEXT NOT NULL,
    email      TEXT,
    photo_uri  TEXT,
    latitude   REAL,
    longitude  REAL
);
```
- **Téléphone en `TEXT` :** permet de conserver les zéros initiaux (`06...`), l’indicatif international (`+216...`) et les espaces.
- **Coordonnées GPS en `REAL` nullable :** `NULL` dans les deux colonnes lorsqu’aucune position n’est définie.
- **Tri :** `ORDER BY nom COLLATE NOCASE ASC, prenom COLLATE NOCASE ASC` pour un tri alphabétique insensible à la casse.

### 2.2 Stratégie de threads
Aucun accès SQLite ni copie de fichier image n’est exécuté sur le thread principal (`Main`). Toutes les opérations DAO passent par `ContactViewModel` avec `viewModelScope.launch` et `withContext(Dispatchers.IO)`, et la copie des photos vers `filesDir` utilise `lifecycleScope` + `withContext(Dispatchers.IO)`.

### 2.3 Choix du filtrage (SQL `LIKE` vs mémoire)
Le filtrage est effectué **en SQL via `ContactDao.search(texte)`** avec l’opérateur `LIKE ? COLLATE NOCASE` sur `nom`, `prenom` et `telephone` et des `selectionArgs` paramétrés (`%texte%`).
- **Justification :** évite de charger toute la table en mémoire si le carnet d’adresses grandit, délègue le tri et le filtrage directement au moteur SQLite, et reste 100 % immunisé contre les injections SQL ou apostrophes grâce aux arguments `?`.

### 2.4 Persistance des photos
Les URI renvoyées par la galerie (`ACTION_GET_CONTENT`) ou temporaires de la caméra peuvent expirer après redémarrage. `ImageStorageHelper` copie donc l’image sélectionnée dans le stockage interne privé de l’application (`context.filesDir/contacts_photos/contact_<uuid>.jpg`) et enregistre ce chemin absolu en base.

### 2.5 Sécurité de la clé API Google Maps
La clé API n’est jamais écrite en dur dans `AndroidManifest.xml` ni versionnée dans Git : `app/build.gradle.kts` lit `MAPS_API_KEY` depuis `secrets.properties` (listé dans `.gitignore`) ou depuis une variable d’environnement, et l’injecte via `manifestPlaceholders`. Un fichier modèle `secrets.properties.example` est fourni.

---

## 3. Préférences utilisateur (`SharedPreferences`)

Trois préférences sont configurées dans `res/xml/preferences.xml` et `res/values/arrays.xml` :
1. **`taille_police`** (`ListPreference`) : `14 sp` (Petite), `16 sp` (Moyenne, défaut), `20 sp` (Grande).
2. **`couleur_preferee`** (`ListPreference`) : Noir, Bleu, Vert, Rouge, Violet (`#RRGGBB`), avec adaptation automatique en thème sombre pour préserver le contraste.
3. **`appel_depuis_liste`** (`SwitchPreferenceCompat`) : affiche ou masque (`View.GONE`) le bouton Appeler sur chaque ligne de la `RecyclerView`.

Au retour sur `ListeContactsFragment` ou `DetailContactFragment`, `onResume()` relit `PreferencesManager.getDisplayPrefs()` et met à jour l’adapter ou les champs immédiatement sans redémarrer l’application.

---

## 4. Design moderne (Material 3)

- Palette **Indigo / Slate** cohérente en mode clair et mode sombre (`values-night`).
- Cartes arrondies (`MaterialCardView`, rayon `16dp` / `20dp`) avec bordures subtiles (`1dp`).
- Avatars circulaires (`ShapeableImageView`) avec pastille d’initiales en secours lorsqu’aucune photo n’est définie.
- Barre de recherche en pilule (`28dp`), bouton flottant étendu (`ExtendedFloatingActionButton`), et boutons d’action tonaux dédiés (Appeler vert, E-mail bleu, Supprimer rouge).

---

## 5. Tests unitaires et vérifications

Des tests unitaires automatisés (Robolectric) ont été écrits et exécutés avec succès :
- `ContactDaoTest` : insertion initiale des 6 contacts de démo (dont 2 sans GPS), CRUD complet (`insert`, `getById`, `update`, `delete`), tri `COLLATE NOCASE`, et recherche avec apostrophes (`O'Neil`, `L'Ariana`, `'`).
- `PreferencesManagerTest` : valeurs par défaut et lecture/conversion des préférences modifiées.

---

## 6. Réponses aux questions de compréhension

1. **Quand `onCreate` et `onUpgrade` sont-elles appelées ? Que se passe-t-il si l’on modifie `onCreate` sans changer la version ?**
   `onCreate(db)` est appelée uniquement lors de la première création du fichier `contacts.db`. `onUpgrade(db, oldVersion, newVersion)` est appelée lorsque `DATABASE_VERSION` augmente par rapport à la version enregistrée dans la base existante. Si l’on modifie `onCreate` sans incrémenter `DATABASE_VERSION` (ni désinstaller l’app), `onCreate` ne sera pas réexécutée et l’ancien schéma restera en place.

2. **Pourquoi utiliser des arguments `?` plutôt que concaténer les valeurs ? Exemple qui casse :**
   Les arguments `?` (`selectionArgs`) séparent la structure SQL des données utilisateur, empêchant toute erreur de syntaxe et toute injection SQL. Exemple : saisir `O'Neil` ou `'` dans une requête concaténée `WHERE nom LIKE '%O'Neil%'` provoque une `SQLiteException` (apostrophe non fermée).

3. **Que renvoient `insert()`, `update()` et `delete()` ? Comment les exploiter ?**
   - `insert()` renvoie l’`_id` de la ligne insérée (`Long`), ou `-1L` en cas d’échec.
   - `update()` et `delete()` renvoient le nombre de lignes affectées (`Int`).
   Dans `ContactViewModel`, ces valeurs permettent de vérifier le succès de l’opération et d’émettre `OperationResult.Saved` / `Deleted` ou `OperationResult.Error` vers l’interface.

4. **Pourquoi ne pas accéder à la base sur le thread principal ? Comment l’éviter ?**
   Les opérations disque SQLite peuvent bloquer le thread UI (> 16 ms), provoquant des saccades ou une erreur ANR (*Application Not Responding*). On l’évite en exécutant les appels DAO dans `viewModelScope` avec `withContext(Dispatchers.IO)`.

5. **Pourquoi le helper doit-il être unique (singleton) et construit avec `applicationContext` ?**
   Un singleton évite les ouvertures concurrentes et verrous SQLite (`SQLiteDatabaseLockedException`). L’utilisation de `applicationContext` évite de retenir une référence vers une `Activity` détruite (prévention des fuites mémoire).

6. **`SharedPreferences` ou `SQLite` : critères de choix ?**
   - `SharedPreferences` convient aux réglages simples clé/valeur peu volumineux (taille de police, couleur, interrupteur).
   - `SQLite` convient aux données structurées, relationnelles ou répétitives nécessitant requêtes, tris, filtres et identifiants uniques (liste de contacts).

7. **Comment les préférences modifiées sont-elles appliquées sans redémarrer ?**
   Dans `onResume()` de `ListeContactsFragment` (et `DetailContactFragment`), `PreferencesManager` relit les `SharedPreferences` à jour et appelle `adapter.updatePrefs(prefs)`, qui rafraîchit les vues immédiatement.

8. **Différence entre `ACTION_DIAL` et `ACTION_CALL` ?**
   `ACTION_DIAL` ouvre le composeur téléphonique prérempli et laisse l’utilisateur lancer l’appel (aucune permission requise). `ACTION_CALL` passe l’appel directement sans confirmation et exige la permission sensible `CALL_PHONE`.

9. **Que deviennent la base et les préférences lors d’une désinstallation ou d’un effacement des données ?**
   Dans les deux cas, Android supprime le répertoire privé de l’application (`/data/data/<package>/`), effaçant définitivement `contacts.db`, les `SharedPreferences` et les photos copiées dans `filesDir`.
