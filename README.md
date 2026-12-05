<p align="center">
  <a href="https://discord.gg/t3pkWvFjb2"><img src="https://img.shields.io/badge/Discord-Rejoindre%20le%20serveur-5865F2?style=for-the-badge&logo=discord&logoColor=white" alt="Discord"></a>
  <br>
  <b>💬 Besoin d'aide ou d'un plugin ? → <a href="https://discord.gg/t3pkWvFjb2">discord.gg/t3pkWvFjb2</a></b>
</p>

<h1 align="center">✸ Quests — Sealife Edition ✸</h1>

<p align="center">
  Fork du plugin <a href="https://github.com/LMBishop/Quests">Quests 3.12</a> de <b>LMBishop</b>, adapté pour les serveurs <b>Minecraft 1.8.8</b>.<br>
  Ajoute l'intégration <b>WorldGuard</b>, un <b>bouton retour configurable</b> dans les catégories et le support des têtes <b>HeadDatabase</b>.
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Java-8-orange?style=flat-square" alt="Java 8">
  <img src="https://img.shields.io/badge/Minecraft-1.8.8-brightgreen?style=flat-square" alt="Minecraft 1.8.8">
  <img src="https://img.shields.io/badge/Build-Gradle-02303A?style=flat-square&logo=gradle" alt="Gradle">
  <img src="https://img.shields.io/badge/Quests-3.12-blue?style=flat-square" alt="Quests 3.12">
  <img src="https://img.shields.io/badge/WorldGuard-6.x-red?style=flat-square" alt="WorldGuard 6">
</p>

<br>

<h2>📋 Spécifications techniques</h2>

| Élément | Valeur |
|---|---|
| **Base** | Quests 3.12 (LMBishop) |
| **Version Java** | 8 |
| **Version Minecraft** | 1.8.8 (Spigot / Paper / forks) |
| **Build** | Gradle |
| **Dépendances optionnelles** | WorldGuard 6.x, WorldEdit 6.x, HeadDatabase, PlaceholderAPI |

<br>

<h2>✨ Fonctionnalités ajoutées</h2>

<h3>🗺️ Tâche <code>worldguardregion</code></h3>

Validée dès que le joueur **entre dans une région WorldGuard**, à pied ou par téléportation (`/warp`, `/spawn`, portail…).

```yaml
tasks:
  t1:
    type: "worldguardregion"
    region: "farmzone"        # ou regions: ["farmzone", "farmzone2"]
    world: "world"            # optionnel
```

<h3>⚔️ Tâche <code>mobkillingregion</code></h3>

Comme `mobkillingcertain`, mais le kill ne compte **que si le mob meurt dans la région WorldGuard** indiquée.

```yaml
tasks:
  t1:
    type: "mobkillingregion"
    mob: IRON_GOLEM           # ou mobs: [IRON_GOLEM, CREEPER]
    region: "dimension"       # ou regions: ["a", "b"]
    amount: 500
```

> Les deux tâches s'activent automatiquement si **WorldGuard** est présent sur le serveur (vérifiable avec `/q a types`).

<h3>↩️ Bouton retour configurable dans les catégories</h3>

Quand une catégorie est ouverte par commande (`/quests c <catégorie>`, par exemple depuis **DeluxeMenus**), le plugin d'origine n'affiche aucun bouton retour. Ce fork ajoute un bouton entièrement configurable qui exécute des commandes au clic.

```yaml
gui:
  category-back-button:
    enabled: true
    slot: 49                       # 45 à 53 (dernière ligne)
    type: "hdb-37793"              # tête HeadDatabase, ou un matériau classique
    name: "&c&lRetour"
    lore:
    - "&7Retourner au menu des quêtes."
    commands:
    - "dm open quest {player}"     # exécutée par la console
    # - "[player] spawn"           # exécutée par le joueur
```

- `{player}` est remplacé par le pseudo du joueur.
- Préfixe `[player]` → la commande est exécutée par le joueur, sinon par la console (`[console]` optionnel).
- Les petites catégories (menu réduit) reçoivent automatiquement une ligne en bas pour le bouton.

<h3>🧑 Têtes HeadDatabase partout</h3>

Tous les items configurables de Quests acceptent `type: "hdb-<id>"` (icônes de quêtes, boutons, éléments custom). Si HeadDatabase est absent ou pas encore chargé, une tête par défaut est utilisée.

<h3>🤖 Fake-players ignorés</h3>

Les joueurs portant la métadonnée Bukkit **`fake-player`** sont totalement ignorés par Quests : aucun chargement, aucune sauvegarde, donc **aucun fichier playerdata créé** pour eux. La métadonnée doit être posée au plus tard 1 tick après la connexion.

<h3>🐛 Correction</h3>

Les `custom-elements` avec un item `display` n'étaient jamais ajoutés au menu des catégories (bug du code d'origine) : ils s'affichent maintenant correctement.

<br>

<h2>⌨️ Commandes & Permissions</h2>

Aucune nouvelle commande : toutes les commandes et permissions de Quests 3.12 restent identiques.

| Commande | Description | Permission |
|---|---|---|
| `/quests` | Ouvrir le menu des quêtes | `quests.command` |
| `/quests c <catégorie>` | Ouvrir une catégorie | `quests.command` |
| `/quests a reload` | Recharger la config et les quêtes | `quests.admin` |
| `/quests a types` | Lister les types de tâches (vérifier `worldguardregion` / `mobkillingregion`) | `quests.admin` |
| `/quests a reset <joueur> <quête>` | Réinitialiser une quête pour un joueur | `quests.admin` |

<br>

<h2>🔨 Compilation</h2>

Le projet ne contient **que les classes modifiées**. Le jar final est construit à partir du jar original de Quests, dont les classes patchées sont remplacées.

<b>1.</b> Créer un dossier `libs/` à la racine et y placer :

| Fichier | Source |
|---|---|
| `Quests-3.12.jar` | Jar original de Quests 3.12 |
| `WorldGuard.jar` | WorldGuard 6.x |
| `WorldEdit.jar` | WorldEdit 6.x |

<b>2.</b> Compiler avec Java 8 :

```bash
gradle build
```

<b>3.</b> Le jar est généré dans `build/libs/Quests-3.12-Sealife.jar`. Il remplace le jar de Quests dans `plugins/`, puis **redémarrer le serveur** (un `/q a reload` ne suffit pas pour un changement de jar).

<br>

<h2>📁 Fichiers modifiés</h2>

| Classe | Modification |
|---|---|
| `bukkit/menu/QuestQMenu` | Bouton retour configurable + correction des custom-elements |
| `bukkit/hook/itemgetter/ItemGetter_Late_1_8` | Support des têtes `hdb-<id>` |
| `bukkit/tasktype/BukkitTaskTypeManager` | Enregistrement des nouvelles tâches WorldGuard |
| `bukkit/tasktype/type/dependent/WorldGuardRegionTaskType` | Nouvelle tâche `worldguardregion` |
| `bukkit/tasktype/type/dependent/MobkillingRegionTaskType` | Nouvelle tâche `mobkillingregion` |
| `common/player/QPlayerManager` | Ignore les joueurs avec la métadonnée `fake-player` (pas de playerdata) |

<br>

<h2>📜 Licence & crédits</h2>

Basé sur **[Quests](https://github.com/LMBishop/Quests)** par **LMBishop**, distribué sous licence **GNU GPL v3**. Ce fork est distribué sous la même licence.

<p align="center">
  <br>
  <b>✸ <a href="https://discord.gg/t3pkWvFjb2">Rejoindre le Discord</a> ✸</b>
</p>
