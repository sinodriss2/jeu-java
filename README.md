# jeu-java

Jeu d'action 2D en Java développé sous `fr.ul.acl` avec Java JDK 17 et les bibliothèques standards AWT, Swing et Sound (`javax.sound.sampled`), sans dépendance externe obligatoire pour le cœur du jeu.

## Présentation du jeu

Le joueur traverse 4 mondes structurés chacun en 3 vagues (`WAVES_PER_WORLD = 3`), avec une difficulté fixe et non mise à l'échelle. L'histoire s'articule autour d'une boucle infernale et maléfique, ponctuée de dialogues et d'affrontements contre différents types de zombies jusqu'au boss final.

- **Progression des dialogues :** L'avancée des dialogues se fait uniquement avec la touche `ENTREE` (`VK_ENTER`), sans avancée au clic gauche.
- **Armes et actions :** Alternance des armes (`MAINS_NUES`, `COUTEAU`, `ARME_A_FEU`), attaque, dash directionnel, tir de projectiles, rechargement, ramassage de munitions et passage de portail entre les mondes.
- **Boss final :** Inflige un *one-shot* au joueur au contact, mais alterne avec des phases de repos offrant des fenêtres pour l'éviter, se repositionner et attaquer.

## Contrôles

- **Déplacements :** Touches directionnelles ou `ZQSD`.
- **Attaque et tir :** Clic gauche pour attaquer au corps à corps (`MAINS_NUES`, `COUTEAU`) ou tirer (`ARME_A_FEU`).
- **Dash directionnel :** Touche de dash ('espace') pour esquiver rapidement (notamment face aux attaques du boss).
- **Changement d'arme et rechargement :** Touches d'alternance d'arme ('A') (`WeaponType`) et de rechargement des munitions.
- **Dialogues :** Touche `ENTREE` (`VK_ENTER`) uniquement.

## Auteurs et direction artistique

- **Auteur / Développeur :** Antoine, Marvin, Timéo, Ramazan KAHVECI, Anas DAHI, Yassine DRISS
- **Direction artistique et sprites :** Créations visuelles réalisées exclusivement dans Pixelorama par Ramazan KAHVECI.

## Architecture et documentation du projet

- `fr.ul.acl.start.Main` : Point d'entrée de l'application qui instancie et lance `MonJeu`.
- `fr.ul.acl.model` : Cœur métier, rendu et boucle de jeu (`MonJeu`, `Player`, `Mob`, `Projectile`, `AmmoPickup`, `Portal`, `GameWorld`, `GameMenu`, `HealthBar`, `DialogueBox`, ainsi que les énumérations `WeaponType` et `ZombieType`).
- `fr.ul.acl.test.Test` : Suite de tests unitaires et de simulation dédiée à la classe `Player` (et aux interactions de base avec `GameWorld` et `Projectile`).
- `src/main/resources` : Sprites, cartes et ressources audio copiés dans `target/classes` lors de la compilation Maven.
- `Diagramme de Classe` et `Diagramme de séquence` : Diagrammes UML du projet illustrant la structure des classes et les interactions clés.

## Composants graphiques et audio

- **AWT / Swing :** `JPanel` (`MonJeu`), `Graphics2D`, `BufferedImage`, `ImageObserver`, `Rectangle`, gestion des événements clavier/souris et boucle cadencée par timer.
- **Audio (`javax.sound.sampled`) :** Lecture des clips audio (`Clip`) et réglage du gain (`FloatControl.Type.MASTER_GAIN`) pour la musique de monde, les déplacements, les attaques et les réactions des monstres.

## Prérequis

- **Java JDK 17** (`javac` et `java` disponibles).
- **Apache Maven** (via l'intégration m2e d'Eclipse ou une installation Maven).
- **Eclipse IDE** (optionnel, projet situé par exemple dans `C:\Users\pc\eclipse-workspace\jeu-java`).

## Compilation et exécution

### Avec Maven

Depuis la racine du projet :

mvn compile

Lancer la classe de test `fr.ul.acl.test.Test` via `exec-maven-plugin` :

mvn exec:java -Dexec.mainClass=fr.ul.acl.test.Test

Lancer le jeu (`fr.ul.acl.start.Main`) :

mvn exec:java

### Dans Eclipse

1. Sélectionner le projet `jeu-java` et appuyer sur `F5` pour rafraîchir l'arborescence.
2. Faire un clic droit sur le projet puis **Maven > Update Project...** (`Alt+F5`).
3. Pour lancer `Test.java` ou `Main.java`, utiliser **Run As > Java Application** ou exécuter une configuration **Maven build...**.

### En ligne de commande directe (`javac` / `java`)

javac -encoding UTF-8 -d target/classes -sourcepath src/main/java src/main/java/fr/ul/acl/test/Test.java
java -cp target/classes fr.ul.acl.test.Test
