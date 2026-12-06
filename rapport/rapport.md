# DAA Laboratoire 5

## Tâches asynchrones et coroutines : galerie d’images

**Auteurs :** François de Courville, Jonatan Perret 

## Introduction

Notre application affiche les images du serveur du cours dans une grille de trois colonnes. Les images ont des identifiants de 0 à 10 000. Chaque cellule affiche une barre de progression pendant le chargement. Le menu permet de vider le cache.

## Implémentation et choix

`MainActivity` crée la grille. `ImageAdapter` affiche les images dans les cellules. `ImageRepository` lit le cache, télécharge les images et les décode. `CacheCleanWorker` vide le cache.

Une image est réutilisée si son fichier a moins de cinq minutes. Si le fichier manque ou a expiré, nous téléchargeons l’image et la mettons en cache. Les lectures et écritures de fichiers ainsi que le réseau tournent sur `Dispatchers.IO`. Le décodage tourne sur `Dispatchers.Default`. La mise à jour des vues se fait sur le thread principal.

## Questions

> 3.1 : Comment arrêter le chargement d’une cellule quand elle est recyclée ?

Nous gardons le `Job` dans le `ViewHolder`. Nous l’annulons dans `onViewRecycled()` et avant de réutiliser la cellule dans `onBindViewHolder()`. Nous effaçons l’ancienne image au début du nouveau chargement. Juste avant d’afficher le résultat, `isActive` vérifie que le job est encore actif.

> 3.2 : Comment arrêter les coroutines quand l’activité est quittée ?

Nous lançons les chargements dans `lifecycleScope`. Android annule ce scope quand l’activité est détruite. C’est le choix le plus simple ici, puisque le cycle de vie gère déjà l’annulation. Une lecture HTTP déjà bloquée peut finir plus tard. La coroutine annulée ne met plus la vue à jour.

> 3.3 : Quel dispatcher choisir pour les téléchargements ?

`HttpURLConnection` bloque le thread en attendant les données. Nous utilisons donc `Dispatchers.IO`. `Dispatchers.Default` sert ici à décoder les images, ce qui demande du calcul. Le test en fin de rapport compare les deux dispatchers pour un téléchargement bloquant.

> 3.4 : Comment gérer le clic et donner un retour visuel ?

Dans `onCreateViewHolder()`, nous ajoutons un listener à la cellule. Il prend le bitmap déjà affiché dans celle-ci et le passe à l’activité, qui l’ouvre dans un dialogue plein écran. Le ripple `selectableItemBackground` affiche le retour visuel sur la cellule touchée.


> 4.1 : Comment rafraîchir la galerie après le nettoyage ponctuel ?

Le menu lance un worker ponctuel. Nous observons ce travail par son identifiant et demandons à l’adapter de recharger la grille lorsqu’il réussit.

```kotlin
workManager.getWorkInfoByIdLiveData(request.id).observe(this) { info ->
    if (info?.state == WorkInfo.State.SUCCEEDED) {
        adapter.notifyDataSetChanged()
    }
}
```

> 4.2 : Comment éviter les doublons et retrouver la tâche après un redémarrage ?

Nous donnons un nom au travail périodique et utilisons `enqueueUniquePeriodicWork()` avec `KEEP`. Si le travail existe déjà, WorkManager le conserve. Après un redémarrage, WorkManager relit sa base locale et replanifie les travaux avec `JobScheduler`. Nous demandons un intervalle de 15 minutes, le minimum autorisé. Le système choisit le moment d’exécution.

## Tests effectués et résultats

Nous avons comparé les deux dispatchers sur la JVM du Mac (10 processeurs logiques). Pour chaque essai, 24 requêtes ont été lancées en parallèle avec `HttpURLConnection`, vers un serveur local qui attendait 150 ms avant de renvoyer un JPEG. Nous avons alterné l’ordre des dispatchers. Les 24 réponses étaient correctes à chaque essai.

| Essai | `Dispatchers.IO` | `Dispatchers.Default` |
| --- | --- | --- |
| 1 | 165 ms | 464 ms |
| 2 | 161 ms | 461 ms |
| 3 | 160 ms | 466 ms |
| **Médiane** | **161 ms** | **464 ms** |

Dans ce test, `IO` a terminé plus vite. La mesure porte sur le téléchargement isolé en local. La compilation, le test unitaire d’exemple et lint passent depuis le ZIP. La galerie et le nettoyage restent à vérifier sur Android.

## Utilisation d’outils d’IA

Nous avons utilisé Claude Code (Anthropic) pendant ce laboratoire. Voici ce qui vient de l'outil et ce qui vient de nous.

Manipulations : l'IA a été utilisée pour renommer le projet (package name), ainsi qu'en tant que correcteur d'orthographe pour ce rapport.
Tests : l'IA a exécuté les manipulations et les tests sur l'émulateur et a mis en forme les résultats.
Rapport et commentaires : l'IA a mis en forme le rapport ainsi que les diagrammes, rédigé les descriptions d'implémentation à partir du code et ajouté les commentaires de documentation dans les fichiers Kotlin.

## Bibliographie

- Donnée et présentation du laboratoire 5, HEIG-VD.
- Kotlin Coroutines, [Dispatchers.IO](https://kotlinlang.org/api/kotlinx.coroutines/kotlinx-coroutines-core/kotlinx.coroutines/-dispatchers/-i-o.html).
- Documentation Android, [WorkManager](https://developer.android.com/develop/background-work/background-tasks/persistent).
