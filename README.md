# Ultimate Zoo Taming (Forge 1.20.1)

Mod compagnon du modpack **Animals Zoo** (curseforge.com/minecraft/modpacks/animals-zoo) :
apprivoise n'importe quel animal, construis de vrais enclos de forme libre, et gere
un zoo vivant avec bien-etre, habitats, soigneurs et reproduction automatisee.

## Les bases
- **Croquettes** (3 regimes : Herbivore / Carnivore / Piscivore, 3 tiers chacun) :
  nourris un animal sauvage pour gagner sa confiance et l'apprivoiser. Le regime
  doit correspondre a l'animal (indice affiche en visant avec une croquette en main).
- **Cages piege** (4 tailles : 1x1, 2x2, 3x3, 5x5 incassable) : pose, appate avec des
  croquettes, l'animal attire declenche la capture (jamais les soigneurs).
- **Filets aquatiques** (3 tiers) : pareil pour les poissons/dauphins, sur l'eau.
- **Sifflet** (touche K) : GUI de gestion des familiers (Assis / Suivre / Rappeler /
  Garder / rayon / Localiser / Liberer) + barre de bien-etre.

## Les enclos (Baton d'arpenteur : 1 emeraude + 2 batons)
- **Clic sol dans ton enclos construit** -> detection automatique de la forme EXACTE.
- **Clic sol dans une zone** -> selectionner. **Sneak+clic** -> supprimer.
- **Clic sur un familier/soigneur** -> l'assigner a la zone selectionnee.
- **Clic droit dans le vide** -> GUI de gestion : renommer les enclos, panneau d'infos
  (animaux, bien-etre moyen, mangeoires, malades), affecter les soigneurs (plusieurs
  par enclos ; ils s'y rendent a pied ou sont teleportes si trop loin).
- Bordures en particules tant que le Baton est en main (remontent au-dessus de l'eau).

## Bien-etre & habitats
Jauge 0-100 recalculee periodiquement : Espace (30) + Habitat (25) + Nourriture (20)
+ Compagnie (15) + Sante (10). Barre HUD en visant l'animal.
- **Profils d'habitat par BLOCS** (pas besoin de vrais biomes) : Plage (sable+eau),
  Foret, Desert, Toundra, Marais, Rocheux, Jungle, Aquatique, Nether, ou Auto.
  Attribution automatique (aquatiques, mobs du Nether...) + **commande admin
  `/zootame habitats`** (OP) : GUI avec recherche listant TOUS les mobs (vanilla +
  mods) pour forcer l'habitat ET le regime (Herbivore/Carnivore/Piscivore/Omnivore)
  de chaque espece. Sauvegarde par monde, le diagnostic s'adapte au profil.
- **Traits** (~45% des captures, pastille coloree au-dessus) : Glouton, Calin,
  Grognon, Energique, Robuste, Sociable. **Herites a 40% par les bebes** (auto-
  apprivoises a la naissance).
- Malheureux trop longtemps = **malade** (croix verte au-dessus) : soigne au
  Remede animal (sucre + slime + fleur) ou par un soigneur.

## Mangeoires (6 variantes) — FOURRAGE uniquement
La mangeoire n'accepte que du **Fourrage** (3 types : vegetal ble+carotte, patee carnee
viandes+os, patee de poisson) : les animaux du bon regime mangent pour leur BONHEUR,
sans reproduction. Le tas 3D montre le type (paille/viande/poisson) et le niveau.
Les **croquettes servent a la capture** (main, cages, filets) et, sur un familier :
croquette sur un adulte = amour/reproduction, sur un bebe = croissance.
Modele 3D GeckoLib (auge sur pieds). Variantes assorties aux habitats :
**bois** (planches), **pierre**, **glacee** (glace compactee), **gres**,
**jungle** (planches jungle), **Nether** (briques du Nether). Meme recette en
croix (5 du materiau), memes fonctions.

## Soigneurs
- Oeuf creatif OU villageois sans metier place pres d'une Mangeoire.
- **Non apprivoisable**, prenom francais aleatoire, 4 skins au hasard (format skin
  Minecraft standard : remplace textures/entity/keeper/zookeeper_1..4.png).
- Assigne a un enclos : patrouille, **guerit les malades** (Remede depuis un coffre
  de l'enclos) et **ravitaille les mangeoires** (animation de versement). Il ne
  "buff" PAS le bonheur : la satisfaction reflete les vraies conditions.
- **Vestiaire de soigneur** (8 planches + coffre) : les soigneurs SANS enclos
  retournent trainer autour du vestiaire le plus proche (128 blocs) au lieu d'errer.
- Clic droit main vide sur un soigneur = diagnostic complet de son enclos.
- **METIERS** (sneak+clic main vide pour changer) : Polyvalent, Veterinaire
  (soigne tout le zoo), Nourrisseur (remplit toutes les mangeoires), Gardien
  (attaque les monstres proches des enclos). Tag [V]/[N]/[G] dans le GUI.

## Config serveur (ultimatezootame-server.toml)
Tout l'equilibrage : intervalles/seuils de bien-etre, maladie on/off, rayon des
mangeoires, croissance des bebes, soins, **multiplicateur global de capture**
(applique au taming a la main, aux cages ET aux filets).

## Mode tycoon
- **Tableau de bord** (Baton, clic dans le vide), 2 onglets :
  - **Enclos** : note globale /100 + rang (Petit refuge -> Zoo de renommee
    mondiale), barres de bien-etre, alertes, animaux de chaque enclos,
    affectation des soigneurs, renommage, **tresorerie** affichee en haut, et
    **Voir les animaux** : fiche de chaque pensionnaire (bien-etre, trait, malade,
    bebe) avec **liberation** (double-clic de securite).
  - **Zones employes** : cree une zone au Baton, puis change son TYPE ici —
    **Salle de repos** (les employes en pause y flanent au lieu du rayon du
    Vestiaire), **Zone de vente** (boutiques), **Zone de stockage** (reserve de
    fourrage ou les soigneurs se servent). Ces zones ne comptent pas dans la note.
- **Alertes** : un message discret previent quand un enclos passe au rouge.
- **MULTIJOUEUR** : le zoo est gere en commun — tous les joueurs voient et gerent
  tous les enclos et soigneurs.
- **Guide du Zoo** (livre + graines) : manuel complet en jeu, 8 pages.
- Panneau d'enclos : diagnostic sur place, avec les especes manquant de congeneres.
- Seuls les vrais animaux sont capturables (jamais les PNJ ni les monstres).

## Economie & boutiques (tycoon)
- **Caisse du Zoo** (4 fer + 4 pierre + emeraude) : la tresorerie. Clic avec des
  emeraudes = depot, sneak+clic = retrait, clic = solde.
- **Boutiques** (souvenir / repas / glaces / boissons) : pose-les, clic avec des
  produits pour remplir le STOCK. Un soigneur en metier **Vendeur** se poste
  derriere le comptoir. Les visiteurs (a venir) achetent : l'argent va a la Caisse.
- **Produits** : Peluche (vierge au craft, clique un animal apprivoise pour faire
  la "Peluche de Cochon" — couleur unique par espece, 4 em.), Casquette (3),
  Badge (2), Popcorn (2), Glace (2), Limonade (1).
- **SALAIRES** : chaque employe est paye periodiquement depuis la Caisse
  (config `salaryPeriod` 24000 ticks = 1 jour, `salaryAmount` 2 emeraudes).
  Caisse vide = employes **EN GREVE**, ils cessent tout travail.

## Journee du zoo
- **Ouverture au lever du jour, fermeture a la nuit** : les visiteurs n'entrent
  que de jour et rentrent chez eux le soir.
- **Bilan quotidien** a la fermeture : visiteurs recus, billets, ventes, salaires
  et benefice du jour.
- **Jalons** annonces une fois : 10 especes, note 50/70/90, 1000 emeraudes gagnees.

## Visiteurs
- **Entree du Zoo** (4 planches + 2 emeraudes + laine verte) : pose-la au bout de
  ton allee. Clic droit = note du zoo, prix du billet et affluence.
- Les visiteurs arrivent **selon la note du zoo** (moins de 10/100 : personne ne
  vient). Le **billet** (1 a 5 emeraudes selon la note) va dans la Caisse.
- Ils vont admirer les enclos : un enclos a fort bien-etre les rend **contents**
  (coeurs verts), et un visiteur content **achete en boutique** (l'argent va a la
  Caisse). Puis ils repartent par l'entree.
- **Besoins** : faim, soif et fatigue montent pendant la visite. Ils achetent au
  stand REPAS/GLACES ou BOISSONS, et se reposent sur les **Bancs de zoo**. Apres
  un achat ils cherchent une **Poubelle de zoo** pour jeter leur emballage.
- **Avis** : ils commentent ce qui cloche ("Les animaux ont l'air malheureux",
  "Aucun stand de boissons ?", "Il faudrait des bancs...") — un avis toutes les
  45s max, aux joueurs proches.
- **Skins** : ils utilisent les skins Minecraft par defaut (Steve/Alex/Ari/Efe/
  Kai/Makena/Noor/Sunny/Zuri). Config `visitorSkins` : liste de pseudos dont les
  vrais skins sont telecharges chez Mojang, ex. ["Notch", "jeb_"].
- Anti-lag : plafond configurable (`maxVisitors`, defaut 12), visite limitee dans
  le temps, despawn a la sortie, disparition s'ils s'eloignent trop.
  `visitorsEnabled = false` pour les desactiver.

## Compilation
`.\gradlew compileJava` puis `.\gradlew runClient` (Java 17, Forge 47.2.0, GeckoLib 4.4.4).
