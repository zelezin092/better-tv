<h1 align="center">better-tv</h1>

<p align="center"><b>Un bel écran d'accueil, la météo et un assistant vocal pour votre clé Android TV.</b><br>
Sans root, avec un installateur qui pose des questions simples.</p>

<p align="center"><a href="README.md">English</a> · <b>Français</b> · <a href="README.pt.md">Português</a> · <a href="README.es.md">Español</a></p>

<p align="center">
<a href="#appareils-compatibles">Appareils compatibles</a> ·
<a href="#installer">Installer</a> ·
<a href="#fonctions">Fonctions</a> ·
<a href="#questions-courantes">Questions</a> ·
<a href="#confidentialité">Confidentialité</a> ·
<a href="#limites">Limites</a> ·
<a href="CHANGELOG.md">Nouveautés (en anglais)</a> ·
<a href="https://github.com/zelezin092/better-tv/releases">Téléchargements</a>
</p>

![better-tv sur la TV : l'écran d'accueil, une question à l'assistant et les fenêtres sur Paris, New York et Tokyo](images/demo.webp)

> [!IMPORTANT]
> **Ce projet est « vibecodé ».** L'assistant, l'installateur, cette page et les modifications des deux autres applications ont été écrits par
> une intelligence artificielle, Claude Code.
>
> - Il a été testé sur **un seul appareil** : un Xiaomi TV Stick 4K, 1re génération, avec Android 11.
> - Les trois applications ont été ouvertes et vérifiées sur cette TV. L'**installateur** pour Windows y a aussi été exécuté, mais seulement
>   par-dessus les applications déjà présentes. La première installation sur une TV vierge, Mac, Linux et Fire TV n'ont été testés qu'avec
>   des appareils simulés.
> - Il peut contenir des erreurs. **Utilisez-le à vos risques.**
> - Cela ne vous plaît pas ? Le fichier **`UNDO`** retire les applications et rétablit l'écran et l'assistant d'avant.

## Appareils compatibles

| Appareil | Est-ce que ça marche ? | À quoi s'attendre |
|---|---|---|
| **Xiaomi TV Stick 4K, 1re génération** (Android 11) | ✅ Testé | Tout |
| Autres appareils avec **Android TV ou Google TV, Android 9 ou plus récent**. Exemples : Mi TV Stick, Chromecast avec Google TV, onn, Realme, TCL | 🟡 Devrait marcher, non testé | Tout, mais certains appareils Google TV ne permettent pas de changer l'écran d'accueil. Sur Android 9, l'assistant s'ouvre depuis la liste des applications, pas avec le bouton du micro |
| Android TV avec **Android 8** | 🟡 Devrait marcher en partie, non testé | Écran d'accueil et météo seulement, sans assistant |
| **Fire TV avec Fire OS 7 ou 8** | 🟡 Devrait marcher en partie, non testé | Écran d'accueil, météo et assistant avec des questions **écrites**. Voir [les limites du Fire TV](#fire-tv) |
| Boîtiers avec un Android ordinaire, sans Android TV | 🟡 Peut-être, en partie | L'installateur demande avant de continuer |
| Fire TV avec **Fire OS 6 ou plus ancien** | ❌ Non | Son Android est trop ancien |
| Fire TV avec **Vega OS** : Fire TV Stick 4K Select (2025) et Fire TV Stick HD (2026) | ❌ Non | Il n'exécute pas les applications Android. La version de son logiciel commence par 1 |
| Roku, Apple TV, TV Samsung (Tizen) et LG (webOS) | ❌ Non | Ils n'utilisent pas Android |

**Pour voir la version :** sur la TV, ouvrez **Paramètres → Système → À propos**. Sur certains appareils, c'est **Paramètres → Préférences relatives à
l'appareil → À propos**. Sur un Fire TV, c'est **Paramètres → Ma Fire TV → À propos**.

Vous l'avez essayé sur un autre appareil ? [Dites-nous si ça a marché](https://github.com/zelezin092/better-tv/issues/new/choose). Cela aide beaucoup.

## Installer

Il faut environ 15 minutes. Pas besoin de savoir programmer ni d'utiliser un câble. Il vous faut :

- un **PC**. Les étapes montrent Windows ; sur Mac et Linux, seule [la façon de l'ouvrir](#mac-et-linux) change ;
- la **télécommande** de la TV ;
- le PC et la TV **sur le même Wi-Fi**.

L'installateur parle français quand l'ordinateur est en français. Les images sont des dessins, en anglais, avec des numéros d'exemple. Sur votre TV, les noms peuvent être un
peu différents.

### 1. Téléchargez-le sur le PC

En haut de [la page du projet](https://github.com/zelezin092/better-tv), cliquez sur le bouton vert **Code**, puis sur **Download ZIP**.
Les anciennes versions sont sur [la page des téléchargements](https://github.com/zelezin092/better-tv/releases).

![Page du projet : cliquer d'abord sur Code, puis sur Download ZIP](images/install/1-download.jpg)

### 2. Extrayez-le et ouvrez INSTALL

1. Faites un clic droit sur le fichier téléchargé et choisissez **Extraire tout**.
2. Ouvrez le dossier qui apparaît. S'il contient un autre dossier du même nom, ouvrez-le aussi.
3. Double-cliquez sur **INSTALL**.

![Clic droit sur le ZIP pour l'extraire et double-clic sur INSTALL](images/install/2-extract.jpg)

Windows peut afficher un avertissement bleu, car le fichier vient d'internet. Si vous faites confiance au projet, cliquez sur **Informations
complémentaires**, puis sur **Exécuter quand même**.

![Avertissement de Windows : ouvrir les informations complémentaires, puis exécuter quand même](images/install/2-windows-warning.jpg)

### 3. Répondez aux deux premières questions

Une fenêtre noire avec du texte s'ouvre. C'est normal. Pour répondre, tapez **O** (oui) ou **N** (non) et appuyez sur **Entrée**.

1. **Le télécharger maintenant ?** C'est un programme gratuit de Google, d'environ 8 Mo, qui permet au PC de parler à la TV. Tapez
   **O**. La question n'apparaît que la première fois.
2. **L'appareil est-il un Fire TV d'Amazon ?** Tapez **O** si c'est le cas. Pour tout autre appareil, tapez **N**.

![Fenêtre de l'installateur qui demande si l'appareil est un Fire TV](images/install/3-is-it-fire-tv.jpg)

À partir d'ici, suivez seulement le chemin de votre appareil :

| Chemin | Pour qui |
|---|---|
| **A** | Android TV ou Google TV avec l'option **Débogage sans fil** |
| **B** | Android TV ou Google TV avec seulement le **Débogage USB** |
| **C** | Fire TV |

Vous hésitez entre A et B ? Vous le saurez à l'étape suivante.

### 4. Sur la TV, activez le débogage

Le « débogage » est l'autorisation qui permet au PC d'installer des applications sur la TV. Il est caché au départ. À la fin, l'installateur propose
de le désactiver.

#### Chemins A et B : Android TV et Google TV

1. Ouvrez **Paramètres → Système → À propos**.
2. Descendez jusqu'à **Build de l'OS Android TV** (ou **Build**, ou **Numéro de build**) et appuyez sur OK **7 fois de suite**.

![Écran À propos de la TV : appuyer sept fois sur OK sur le build du système](images/install/4-developer-mode.jpg)

3. Appuyez une fois sur **Retour** et ouvrez **Options pour les développeurs**.
4. Parcourez la liste et regardez quelle option votre TV possède. Sur le PC, tapez **1** pour le débogage sans fil ou **2** pour le débogage USB. Si les
   deux sont là, choisissez **1**.

![Options pour les développeurs : avec le débogage sans fil taper 1, avec seulement le débogage USB taper 2](images/install/4-which-option.jpg)

#### Chemin C : Fire TV

1. Ouvrez **Paramètres → Ma Fire TV → À propos**.
2. Regardez la **version du logiciel**. Si elle indique **Vega OS** ou commence par **1**, arrêtez-vous ici : ce modèle n'exécute pas les applications
   Android.
3. Sur le premier élément de la liste, le nom de l'appareil, appuyez **7 fois** sur le bouton central.
4. Appuyez sur **Retour**, ouvrez **Options pour les développeurs** et activez le **Débogage ADB**.

![Fire TV : appuyer sept fois sur le nom de l'appareil et activer le débogage ADB](images/install/4-fire-tv.jpg)

### 5. Connectez le PC à la TV

#### Chemin A : vous avez tapé 1

1. Sur la TV, ouvrez **Débogage sans fil** et activez l'interrupteur.
2. Choisissez **Associer l'appareil avec un code d'association** et laissez cet écran ouvert.

![Écran du débogage sans fil : activer l'interrupteur et ouvrir le code d'association](images/install/5-wireless-debugging.jpg)

3. Sur le PC, tapez l'**adresse IP et le port**, avec les deux-points. Tapez ensuite le **code à 6 chiffres**.

![Taper sur le PC l'adresse et le code affichés sur la TV](images/install/5-code.jpg)

Si le PC demande **une autre adresse**, appuyez une fois sur Retour sur la TV et tapez celle de l'écran **Débogage sans fil**. Sa fin est différente de
la première.

#### Chemin B : vous avez tapé 2

1. Sur la TV, activez le **Débogage USB**. Aucun câble n'est nécessaire.
2. Trouvez l'adresse IP de la TV dans **Paramètres → Réseau et Internet → (votre Wi-Fi)** et tapez-la sur le PC.
3. Regardez la TV : cochez **Toujours autoriser** et choisissez **Autoriser**.

![Taper l'adresse IP sur le PC et choisir Autoriser sur la TV](images/install/5-permission.jpg)

#### Chemin C : Fire TV

1. Trouvez l'adresse IP dans **Paramètres → Ma Fire TV → À propos → Réseau** et tapez-la sur le PC.
2. Regardez la TV : cochez **Toujours autoriser** et choisissez **OK**.

![Fire TV : adresse IP de l'écran Réseau, tapée sur le PC, et autorisation sur la TV](images/install/5-fire-tv.jpg)

### 6. Répondez aux questions

Vérifiez que le nom affiché est bien celui de votre appareil. L'installateur ajoute les applications et demande avant d'activer chaque chose.

#### Chemins A et B : Android TV et Google TV

![Questions de l'installateur : confirmer la TV, activer les boutons et changer l'assistant](images/install/6-questions.jpg)

Si la TV demande quel écran d'accueil utiliser, choisissez **Home** (**Accueil** sur une TV en français), puis **Toujours**.

Certaines questions dépendent de la version d'Android : celle sur le changement d'assistant n'apparaît qu'à partir d'Android 10.

#### Chemin C : Fire TV

L'installateur demande un essai : ouvrez une application sur la TV et appuyez sur le bouton **Accueil** (la petite maison). L'écran d'Amazon apparaît
d'abord, et le nouveau essaie de s'ouvrir juste après. Sur le PC, répondez s'il est apparu.

![Fire TV : appuyer sur le bouton Accueil et répondre si le nouvel écran est apparu](images/install/6-fire-tv.jpg)

Il n'est pas apparu ? Tapez **N**. Ouvrez le nouvel écran depuis la liste des applications, où il s'appelle **Accueil**. Le reste fonctionne.

### 7. Ajoutez la clé de l'assistant (facultatif)

**Android 8 ?** Cette étape n'apparaît pas, car l'assistant n'y fonctionne pas. Passez à l'étape 8.

La clé est un mot de passe qui permet à l'assistant d'utiliser l'intelligence artificielle d'une entreprise. **En cas de doute, choisissez 1, Gemini, de
Google : c'est gratuit.** Voir [les autres entreprises](#autres-entreprises-dia).

1. Tapez le numéro de l'entreprise. L'installateur ouvre son site. Pour Gemini, c'est <https://aistudio.google.com/apikey>. Connectez-vous avec votre
   compte.
2. Cliquez sur **Create API key** (créer une clé API) et copiez la clé. **N'ajoutez pas de carte et n'activez pas la facturation.**
3. Revenez à la fenêtre de l'installateur, faites un clic droit dedans pour coller (sur Mac et Linux, collez comme d'habitude) et appuyez sur
   **Entrée**.

![Créer la clé sur le site de Google et la coller dans la fenêtre de l'installateur](images/install/7-key.jpg)

Pas maintenant ? Tapez **N**. Le volume, l'ouverture d'applications, les minuteurs et les notes fonctionnent sans clé. Pour l'ajouter plus tard, ouvrez
`CHANGE-KEY`.

### 8. Fermez la porte et profitez

L'installateur propose de désactiver le débogage. Répondez **O** : il ne servait qu'à installer.

![L'installateur désactive le débogage et indique que c'est terminé](images/install/8-close.jpg)

Appuyez sur le bouton **Accueil** de la télécommande. Votre TV devrait ressembler un peu à ceci, dans la langue de votre TV :

![Écran d'accueil terminé, avec l'horloge, la météo et les applications](images/home.jpg)

Maintenant :

- Ouvrez l'application **Météo** et vérifiez la ville. Elle est déduite de votre adresse internet et peut être une ville voisine : **Changer de ville**
  la corrige.
- **Vous avez changé d'assistant ?** Appuyez sur le bouton du micro, donnez l'autorisation et dites « monte le son ».
- **Android 9, ou vous ne l'avez pas changé ?** Ouvrez l'application **Agente** depuis la liste et demandez la même chose.
- **Fire TV ?** Ouvrez l'application **Agente**, choisissez **Écrire** et demandez « ouvre YouTube ».
- Il manque une application sur le nouvel écran ? Appuyez sur le bouton aux petits carrés, en haut, et ajoutez-la. C'est courant sur Fire TV et sur les
  boîtiers.
- Pour changer la langue ou l'apparence, ouvrez **Paramètres du lanceur**, en haut de l'écran. Le « lanceur » est le nom technique de l'écran d'accueil.

Si quelque chose échoue en cours de route, ouvrez de nouveau `INSTALL`. Recommencer ne pose aucun problème.

### Les quatre fichiers

| Fichier | À quoi il sert |
|---|---|
| `INSTALL` | Met tout sur la TV |
| `CHANGE-KEY` | Ajoute ou change la clé de l'assistant, ou change d'entreprise |
| `PHOTOS` | Envoie vos propres images sur la TV, pour le fond d'écran et l'écran de veille, ou les en retire |
| `UNDO` | Retire tout et rétablit l'écran et l'assistant d'avant |

L'installateur parle anglais, français, portugais ou espagnol, selon la langue de l'ordinateur. Sur Mac et Linux, les fichiers se terminent par `.sh`.

**Nouvelle version ?** Téléchargez à nouveau le projet, copiez le sous-dossier `data` de l'ancien dossier dans le nouveau et ouvrez `INSTALL`. Les
réglages, les notes et la clé restent sur la TV. L'écran d'accueil vous prévient quand une nouvelle version existe.

Gardez le dossier du projet sur le PC. Le sous-dossier `data`, créé par l'installateur, se souvient de l'état de votre TV avant l'installation.
N'envoyez ce sous-dossier à personne.

### Ce que l'installateur fait sur la TV

- Il installe les applications : écran d'accueil, météo et assistant. Il **ne supprime et ne désactive rien** de ce qui s'y trouve déjà.
- Il associe le nouvel écran au bouton **Accueil**, si la TV le permet. Sur un Fire TV, il demande avant.
- Il demande avant d'activer les boutons de la télécommande, de changer l'assistant et de désactiver le débogage.
- Il télécharge sur le PC un programme de Google (`platform-tools`), si vous l'acceptez. Ce programme reste uniquement dans le dossier du projet.

### Mac et Linux

Les questions et les étapes sur la TV sont les mêmes. Seule la façon d'ouvrir les fichiers change :

1. Téléchargez le ZIP et extrayez-le.
2. Ouvrez le **Terminal**, tapez `cd ` avec une espace à la fin, faites glisser le dossier du projet dans la fenêtre et appuyez sur **Entrée**.
3. Tapez ceci et appuyez sur **Entrée** :

```sh
bash INSTALL.sh
```

Pour envoyer des photos, utilisez `bash PHOTOS.sh`. Pour changer la clé, utilisez `bash CHANGE-KEY.sh` ; pour annuler, `bash UNDO.sh`. Si vous avez déjà l'`adb` de Google, il est utilisé. Sinon,
l'installateur propose de le télécharger. Sur un ordinateur Linux à processeur ARM, installez d'abord le paquet `adb` de votre système.

## Fonctions

### Écran d'accueil

- Panneau sous l'horloge : météo, marée, agenda, jours fériés, taux de change, actualités et notes. Les actualités peuvent porter sur **votre ville** ; les jours fériés et la monnaie sont ceux de votre pays.
- Vous choisissez ce que fait chaque bouton de la télécommande. Marche/arrêt, volume, flèches et OK ne changent pas.
- Écran de veille avec 18 scènes. Sept sont des fenêtres sur une ville : **Recife, São Paulo, New York, Toronto, Paris, Londres et Tokyo**. Elles suivent
  l'heure de votre TV, la lune et la pluie dehors. L'horloge a quatre styles : Classique, Superposé, À aiguilles et À volets.
- Feux d'artifice avec les flèches de la télécommande et compte à rebours du Nouvel An.
- Un aquarium dont les poissons viennent quand OK lâche de la nourriture, et un jeu du serpent avec les flèches.
- Vos propres images en fond d'écran et dans l'écran de veille. Ouvrez `PHOTOS` sur l'ordinateur ; choisissez ensuite **Mes photos** dans **Paramètres du lanceur → Fond d'écran**. Il y a de la
  place pour 200.

![Fenêtres sur Paris, New York et Tokyo](images/city-windows.jpg)

| | |
|---|---|
| ![Écran de veille Fenêtre sur Recife, de jour](images/window-on-recife.jpg) | ![Feux d'artifice avec les mots Happy 2027](images/new-year.jpg) |
| ![Réglages de la ligne sous l'horloge](images/clock-panel.jpg) | ![Réglages de l'écran de veille](images/screensaver.jpg) |

### Assistant

Sur la TV, l'application s'appelle **Agente**, dans toutes les langues. Parlez avec le bouton du micro. Sur un Fire TV, et sur les appareils où le micro
n'est pas utilisable, le bouton **Parler** devient **Écrire** et vous tapez votre question.

| Demandez | Ce qui se passe | Clé nécessaire ? |
|---|---|---|
| « monte le son », « ouvre YouTube » | Fait tout de suite, sans IA | Non |
| « préviens-moi dans 12 minutes », « éteins la TV dans 30 minutes » | Un minuteur par-dessus n'importe quelle application | Non |
| « quelle heure est-il », « quel temps fait-il », « combien font 12 fois 8 » | Réponse immédiate, sans IA. La météo vient de l'application Météo | Non |
| « note acheter du café » | Une note sur l'écran d'accueil | Non |
| « écran de veille Tokyo », « fond d'écran suivant » | L'aspect de la TV change aussitôt, sans IA | Non |
| « chaîne surprise » | Une recherche surprise sur YouTube | Non |
| « quiz sur le football » | Un jeu de questions pour deux équipes | Oui |
| « raconte-moi une histoire sur un voilier » | Une histoire racontée dans le noir | Oui |
| toute autre question | Une réponse de l'IA choisie, avec une recherche d'actualités si nécessaire | Oui |

| | |
|---|---|
| ![Jeu de questions pour deux équipes](images/quiz.jpg) | ![Liste des entreprises d'IA dans les paramètres de l'assistant](images/ai-company.jpg) |

### Autres entreprises d'IA

L'assistant est prêt pour Gemini et accepte les clés d'autres entreprises. Ouvrez `CHANGE-KEY`, choisissez l'entreprise et collez sa clé. Les clés sont
conservées côte à côte : pour passer de l'une à l'autre, ouvrez l'application **Agente**, puis **Paramètres → Entreprise de l'IA**.

| Entreprise | Coût | Où créer la clé |
|---|---|---|
| **Gemini, de Google** (recommandé) | Gratuit, avec des limites | <https://aistudio.google.com/apikey> |
| NVIDIA | Gratuit, avec des limites | <https://build.nvidia.com/settings/api-keys> |
| Groq | Gratuit, avec des limites | <https://console.groq.com/keys> |
| OpenRouter | Seuls les modèles gratuits apparaissent sur la TV | <https://openrouter.ai/settings/keys> |
| Cerebras | Payant ; offre un peu de crédit au départ | <https://cloud.cerebras.ai> |
| Mistral | Payant | <https://console.mistral.ai/api-keys> |
| OpenAI | Payant | <https://platform.openai.com/api-keys> |
| DeepSeek | Payant | <https://platform.deepseek.com/api_keys> |
| xAI | Payant | <https://console.x.ai> |

Vérifié en décembre 2026 ; les prix et les limites changent, consultez donc chaque site. **Seul Gemini a vraiment été utilisé.** Les autres ont réussi
des tests avec des réponses simulées, sans vraie clé.

### Météo

La météo actuelle, celle des prochains jours et la marée dans les villes côtières. Aucun compte n'est nécessaire.

La ville est trouvée toute seule la première fois, et **Changer de ville → Trouver ma ville** la recherche de nouveau. La même ville sert aux actualités
locales de l'écran d'accueil (**Paramètres du lanceur → Ligne sous l'horloge → Thème des actualités → Ma ville**) et à l'assistant : la question « quelles
sont les actualités de ma ville ? » fonctionne donc.

### 12 langues

Dans **Paramètres du lanceur → Langue**, un seul choix change l'écran d'accueil, la météo et l'assistant, qui écoute et parle alors dans cette langue :
portugais, anglais, espagnol, arabe, chinois simplifié, coréen, japonais, français, allemand, italien, russe et turc. **Comme la TV** suit la langue de
l'appareil. En arabe, les écrans vont de droite à gauche.

## Questions courantes

<details><summary><b>Où sont les « Options pour les développeurs » ?</b></summary>

Elles sont cachées au départ. Sur la TV, ouvrez **Paramètres → Système → À propos** (sur certains appareils, **Préférences relatives à l'appareil → À
propos**), descendez jusqu'à **Build de l'OS Android TV** et appuyez **7 fois** sur OK. Appuyez ensuite sur Retour : l'option apparaît dans la liste. Sur
un Fire TV, appuyez 7 fois sur le nom de l'appareil, dans **Ma Fire TV → À propos**.

</details>

<details><summary><b>« La TV n'a pas répondu » ou « ne ressemble pas à une TV »</b></summary>

Vérifiez le Wi-Fi, l'adresse et que le débogage est toujours activé. Si elle ne répond jamais, l'appareil n'accepte peut-être pas l'installation par
le réseau : fermez la fenêtre, rien n'a été modifié. L'installateur refuse aussi les appareils qui déclarent avoir un téléphone, pour ne jamais
toucher à un téléphone par erreur. Certains boîtiers sont dans ce cas et ne peuvent pas être utilisés.

</details>

<details><summary><b>Qu'est-ce que l'« adresse IP » ?</b></summary>

C'est le numéro de votre TV dans votre Wi-Fi, comme `192.168.1.50`. Avec le **Débogage sans fil**, il est affiché sur l'écran même de la TV, avec une fin
après les deux-points, comme `192.168.1.50:37123`. Tapez-le en entier, et utilisez le numéro de **votre** TV.

</details>

<details><summary><b>Le code n'a pas marché</b></summary>

Le code et la fin de l'adresse changent à chaque ouverture de l'écran. Laissez l'écran ouvert pendant que vous tapez. Si vous l'avez fermé, rouvrez-le et
utilisez les nouveaux numéros. Vérifiez aussi que le PC n'est pas sur le réseau invité et n'utilise pas de VPN.

</details>

<details><summary><b>Le bouton Accueil ouvre toujours l'ancien écran</b></summary>

Certains appareils Google TV n'acceptent que leur propre écran. L'installateur vous prévient quand cela arrive. Le nouvel écran reste dans la liste des
applications, où il s'appelle **Accueil**, et l'assistant et la météo fonctionnent normalement. Pour le Fire TV, voir [les limites](#fire-tv).

</details>

<details><summary><b>Qu'est-ce que la « clé » ? Est-ce payant ?</b></summary>

C'est un mot de passe qui donne à l'assistant l'accès à une intelligence artificielle. Celle de Gemini, de Google, est gratuite : n'ajoutez pas de carte et
n'activez pas la facturation. [D'autres entreprises](#autres-entreprises-dia) fonctionnent aussi, certaines payantes. N'envoyez la clé à personne. Quand
vous la collez, il est normal de ne voir que `***`.

</details>

<details><summary><b>La météo affiche la mauvaise ville</b></summary>

La ville est déduite de votre adresse internet, et certains fournisseurs répondent depuis une autre ville. Ouvrez l'application **Météo** sur la TV,
choisissez **Changer de ville** et tapez la vôtre. Les actualités et l'assistant suivent.

</details>

<details><summary><b>Je veux changer la clé ou tout annuler, et la TV ne se connecte pas</b></summary>

À la fin de l'installation, le débogage est désactivé, par sécurité. `CHANGE-KEY` et `UNDO` montrent comment le réactiver. Ce sont les étapes 4 et 5 de
cette page.

</details>

<details><summary><b>Comment revenir à l'état d'avant ?</b></summary>

Ouvrez `UNDO` sur le PC et suivez les questions. Il retire les trois applications, avec leur clé, leurs notes et leurs réglages, et rétablit l'écran et
l'assistant d'avant. Vos autres applications ne changent pas.

</details>

## Confidentialité

- **Clé d'IA :** elle est chiffrée sur le PC pour votre TV et conservée uniquement sur celle-ci. Ce dépôt ne contient aucune clé.
- **Écran d'accueil :** il n'a pas accès à internet. Pour les minuteurs et les boutons, il utilise l'Accessibilité de la TV, qui lui montre les touches de
  la télécommande et l'application ouverte. Cela reste sur la TV.
- **Questions :** celles qui ont besoin de l'IA vont à l'entreprise choisie, et chacune a ses propres règles. Avec le quota gratuit de Gemini, Google peut
  utiliser le contenu pour améliorer ses produits, et des personnes peuvent le lire. Ne dites pas d'informations personnelles.
- **Recherches de l'assistant :** les mots recherchés vont à Google Actualités et à Bing. Dans les questions avec « près de moi » ou « ma ville », le nom de la
  ville y va aussi.
- **Voix :** la parole est transformée en texte par le service vocal fourni avec la TV.
- **Agenda :** lu uniquement sur la TV et jamais envoyé à l'IA. Il est désactivé au départ.
- **Vos photos :** elles vont de votre ordinateur à votre TV et nulle part ailleurs. La TV garde une copie de chacune à la taille de son écran, sans les
  données sur le lieu et la date de la prise de vue. Les autres applis de la TV ne peuvent pas les lire.
- **Notes :** elles restent sur la TV. Elles vont à l'entreprise d'IA si vous posez à l'IA une question à leur sujet, ou si vous dites une durée dans la
  note, comme « dans 10 minutes », car c'est alors l'IA qui lance le minuteur. Un « rappelle-moi » avec un nombre, ou dit d'une façon que la TV ne
  connaît pas, va aussi à l'IA.
- **Météo et marée :** la ville choisie va à Open-Meteo.
- **Jours fériés et monnaie :** si vous activez ces lignes, les lettres de votre pays vont à [Nager.Date](https://date.nager.at/) et celles de sa monnaie à
  [AwesomeAPI](https://docs.awesomeapi.com.br/) ou [Exchange Rate API](https://www.exchangerate-api.com). Les jours fériés du Brésil sont déjà dans l'application.
- **Recherche de votre ville :** seulement quand aucune ville n'a encore été choisie, ou à votre demande, la TV contacte
  [GeoJS](https://www.geojs.io/), qui déduit la ville de votre adresse internet. Pas de GPS ni d'adresse postale.
- **Nouvelles versions :** une fois par jour, la TV télécharge depuis cette page, sur GitHub, un petit fichier avec les numéros des dernières versions.
  Rien sur vous n'est envoyé. Cela se désactive dans l'application **Agente**, avec **Paramètres → Signaler les nouvelles versions**.
- **Votre ville dans les actualités et l'assistant :** son nom va à Google Actualités si vous choisissez le thème **Ma ville**, et à l'entreprise d'IA
  avec vos questions. Ce second envoi se désactive dans l'application **Agente**, avec **Paramètres → Utiliser ma ville**.

Vous avez trouvé un problème de sécurité ? Voir [SECURITY.md](SECURITY.md) (en anglais).

## Limites

- Testé sur un seul appareil, avec Android 11. Pour Android 8 et 13, Fire OS 7 et 8, Mac et Linux, l'installateur n'a été essayé qu'avec un appareil simulé.
- Les traductions ont été faites par une IA et n'ont pas été relues par des personnes parlant chaque langue. L'installateur et ce guide existent en
  anglais, français, portugais et espagnol.
- La voix dans chaque langue dépend des voix présentes sur la TV.
- L'installateur pour Mac et Linux réussit les mêmes essais que celui de Windows, mais n'a pas encore servi avec une vraie TV.
- Les photos d'iPhone au format HEIC n'ont pas encore été essayées sur une vraie TV, et demandent Android 9 ou plus récent. JPG et PNG conviennent à toutes.
- Les fenêtres sur les villes sont des dessins, pas des photos, et montrent l'heure de votre TV, pas celle de la ville.
- Seuls les jours fériés de tout le pays apparaissent, pas ceux d'une région ou d'une ville. Quelques pays, comme l'Inde, manquent dans la liste utilisée.
- Sur d'autres modèles, les boutons de la télécommande peuvent se comporter autrement.
- Les questions du quiz sont écrites par une IA et peuvent contenir des erreurs.
- La marée est une estimation. Ne l'utilisez pas pour naviguer.
- Si la TV redémarre ou perd l'alimentation, « éteins dans X minutes » est annulé : l'horloge peut revenir déréglée.
- L'écran d'accueil dépasse la limite de 640 Ko du projet d'origine.

### Fire TV

- Le bouton Accueil ouvre toujours l'écran d'Amazon. Le nouvel écran essaie d'apparaître juste après, grâce à l'Accessibilité.
- Les témoignages sur des programmes semblables se contredisent. Sur certains modèles, cela peut ne pas marcher. Dans ce cas, ouvrez **Accueil** depuis la
  liste des applications.
- Une mise à jour d'Amazon peut désactiver cela. Si cela arrive, ouvrez de nouveau `INSTALL`.
- Le micro de la télécommande appartient à Alexa, et son bouton ne peut pas être changé. Dans l'application **Agente**, choisissez **Écrire** et tapez
  votre question.

## Pour les programmeurs

| Dossier | Contenu |
|---|---|
| [`launcher/`](launcher/) | L'écran d'accueil, version 4.9.0, modifié à partir de [Clean Your TV](https://github.com/Gathin23/cleanyourtv) |
| [`assistant/`](assistant/) | L'assistant, version 4.9.1 |
| [`weather/`](weather/) | Météo et marée, version 1.7.0, modifiée à partir de l'extension Weather de Clean Your TV |
| [`apks/`](apks/) | Les trois applications déjà compilées, utilisées par l'installateur |
| [`tools/`](tools/) | Ce que lancent les fichiers `INSTALL`, `CHANGE-KEY` et `UNDO` |
| [`tests/`](tests/) | Les essais de l'installateur, avec une fausse TV. GitHub les lance à chaque changement |
| [`languages/`](languages/) | Les traductions des applications, un fichier par langue |
| [`theme/`](theme/) | Les fonds d'écran et la disposition visibles sur les photos |

Les APK du dossier `apks/` proviennent de ce code. Pour compiler les vôtres, avec JDK 17 (`JAVA_HOME`) et Android SDK 34 (`ANDROID_HOME`) :

```powershell
powershell -ExecutionPolicy Bypass -File tools\build.ps1
```

Compilez les trois sur le même PC : le minuteur et l'agenda n'acceptent que des applications ayant la même signature. Pour la même raison, si vous avez
déjà celles fournies ici, lancez `UNDO` avant d'installer les vôtres.

Vous voulez aider, même sans programmer ? Voir [CONTRIBUTING.md](CONTRIBUTING.md) (en anglais).

## Crédits et licence

Code sous [licence MIT](LICENSE).

- Lanceur et fonds d'écran (thème `scenes`) : [Clean Your TV](https://github.com/Gathin23/cleanyourtv), par Gathin et ses contributeurs.
- Météo : l'extension Weather, par [@Sumyabazar1](https://github.com/Sumyabazar1). Données : [Open-Meteo](https://open-meteo.com/) (CC BY 4.0).
- Police Outfit : SIL Open Font License 1.1 ([texte](launcher/FONT-LICENSE-OFL.txt)).
- Icônes Fluent Emoji : [licence](launcher/ICONS-LICENSE-FLUENT-EMOJI.txt).

Fait avec Claude Code. Netflix, YouTube, Gemini, NVIDIA, Fire TV et les autres marques appartiennent à leurs propriétaires. Ce projet n'est pas lié à eux.
