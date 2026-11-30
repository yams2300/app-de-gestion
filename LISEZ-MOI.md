# Mon argent — V1

Application Android de gestion budgétaire par enveloppes, conçue pour des
revenus irréguliers et un usage mixte espèces / mobile money.

Kotlin, Jetpack Compose, Room. Aucune connexion réseau, aucune donnée qui
sort du téléphone.

---

## Ouvrir le projet

1. Android Studio → **Open**, et choisir le dossier `appli-argent`.
2. Laisser la synchronisation Gradle se faire. Elle télécharge les
   dépendances, donc il faut être connecté la première fois.
3. Lancer sur un téléphone ou un émulateur, API 26 minimum.

Le wrapper Gradle est inclus, donc `./gradlew assembleDebug` fonctionne
aussi en ligne de commande.

### Ce qui peut coincer au premier build

Je n'ai pas pu compiler ce projet avant de te le donner : l'environnement
où je l'ai écrit n'a pas le SDK Android et n'atteint pas le dépôt Maven de
Google. Les erreurs possibles sont donc concentrées sur les versions, pas
sur la logique.

Le fichier à surveiller est `gradle/libs.versions.toml`. Les numéros y sont
cohérents entre eux, mais si Android Studio signale une version
introuvable ou une incompatibilité, accepte sa proposition de mise à jour.
Les quatre lignes qui doivent rester accordées ensemble sont `agp`,
`kotlin`, `ksp` et `composeBom` : `ksp` commence toujours par le numéro
exact de `kotlin`.

---

## Compiler sans rien installer

Le projet contient `.github/workflows/build.yml`. Pousse-le sur GitHub et
l'APK est construit sur leurs serveurs.

1. Crée un dépôt sur GitHub. Si tu n'as pas git installé, le bouton
   **Add file → Upload files** accepte un glisser-déposer du dossier entier
   depuis le navigateur.
2. Le build démarre tout seul au premier envoi. Onglet **Actions**, puis le
   dernier run.
3. S'il est vert, l'APK est en bas de la page du run, section
   **Artifacts**, sous le nom `mon-argent-apk`. C'est un fichier zip à
   décompresser, l'APK est dedans.
4. S'il est rouge, ouvre l'étape **Compiler** : l'erreur de Gradle est
   écrite en clair dans le journal. Un artefact `rapports-echec` est aussi
   publié.

Pour installer l'APK, autorise les installations depuis une source
inconnue dans les réglages de ton téléphone.

Le build se relance à chaque envoi, et manuellement par
**Actions → Construire l'APK → Run workflow**.

---

## Premier lancement

L'application crée deux comptes (Mobile money, Espèces) et les sept
enveloppes validées. **Aucun montant n'est inventé** : les plafonds, la
règle d'épargne et l'objectif sont à zéro.

Va donc d'abord dans **Réglage** et renseigne :

- le plafond mensuel de Transport, Nourriture, Divers et social ;
- la règle de l'Épargne objectif (par exemple 20 % de chaque rentrée) ;
- le montant fixe de Connexion et data ;
- le montant cible de l'objectif d'épargne.

---

## Comment le code est organisé

```
data/
  Modele.kt          entités, enums, POJO de lecture, convertisseurs Room
  Dao.kt             requêtes, dont le calcul des soldes
  ArgentDatabase.kt  la base
  Depot.kt           TOUTES les règles métier
ui/
  Theme.kt           palette et typographie
  Format.kt          formatage FCFA
  Composants.kt      blocs, barres, pavé numérique, boutons
  Vm.kt              le ViewModel unique
  Navigation.kt      les routes
  *Ecran.kt          un fichier par écran
```

Règle d'architecture à tenir : **aucun écran ne construit d'opération
lui-même**. Les écrans appellent le dépôt, et c'est tout. Si tu te
retrouves à écrire `Operation(...)` dans un fichier `*Ecran.kt`, c'est
qu'une règle métier est en train de fuir dans l'interface.

---

## Les deux décisions de modèle à ne pas défaire

**Les montants sont des `Long` en francs CFA.** Pas de `Float`, pas de
`Double`, pas de décimales : le franc CFA ne se divise pas, et un flottant
accumule des erreurs d'arrondi sur les totaux.

**Aucun solde n'est stocké.** Les soldes de comptes et d'enveloppes sont
recalculés par somme des opérations à chaque lecture. Une colonne `solde`
finirait toujours par diverger de l'historique, et la réconcilier coûte
plus cher que la calculer.

---

## Les quatre types d'opération

La règle est uniforme : *source* = là où l'argent part, *dest* = là où il
arrive.

| Type | Comptes | Enveloppes |
| --- | --- | --- |
| DEPENSE | compteSource | enveloppeSource |
| RENTREE | compteDest | enveloppeDest |
| TRANSFERT | compteSource + compteDest | aucune |
| AFFECTATION | aucun | enveloppeSource + enveloppeDest |

**Correction par rapport à la spécification.** Le document disait que pour
une dépense, l'enveloppe était la *destination*. C'était faux :
une dépense fait baisser l'enveloppe, donc l'enveloppe est la *source*.
La version ci-dessus est symétrique, et c'est elle qui est implémentée.

Elle a une conséquence précieuse : **la somme des comptes est toujours
égale à la somme des enveloppes**, quel que soit l'historique. Chaque type
fait bouger les deux côtés du même montant, ou aucun des deux.

C'est ton test le plus utile. Il est câblé dans l'application :
Réglage → *Vérifier l'équilibre*. Si les deux totaux diffèrent, une
opération a été écrite sans respecter la symétrie source / destination.

---

## Où vivent les quatre règles

| Règle | Dans le code |
| --- | --- |
| L'épargne est servie en premier | `Depot.repartitionProposee` |
| Une enveloppe vide demande un arbitrage, jamais un refus | `Depot.tenterDepense` → `ResultatDepense.ArbitrageRequis`, puis `ArbitrageEcran` |
| Les soldes se reportent d'un mois sur l'autre | conséquence du calcul cumulatif dans `Dao.avecSoldes` : il n'y a aucune remise à zéro à écrire |
| Aucune opération n'est perdue faute de classement | `aClasser` sur `Operation`, `Depot.classer`, `AClasserEcran` |

Deux points méritent ton attention sur la règle 2.

L'épargne objectif est **exclue** des sources d'arbitrage
(`Depot.sourcesPossibles`). Sans cela, la règle 1 ne vaudrait rien.

Si aucune enveloppe ne peut couvrir le manque, l'application ne refuse
toujours pas : elle propose d'enregistrer la dépense et l'enveloppe passe
en négatif. C'est volontaire. L'argent est réellement parti du compte, et
le cacher serait un mensonge qui fausserait tous les chiffres suivants.

---

## Ce qui n'est pas dans la V1

Conformément au découpage : la lecture des SMS mobile money est la V2,
l'objectif d'épargne avec projection de date la V3, les graphiques la V4.

La V1 n'a rien de spectaculaire, et c'est le but : c'est la seule version
qui répond à la question de départ. Les suivantes ne font que réduire
l'effort de saisie ou ajouter du confort de lecture.

Ne commence pas par les SMS.
