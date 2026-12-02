# La cafétéria du campus

## Le contexte

À la cafétéria du campus, tout se fait encore au papier et à la calculatrice. Les remises se calculent de tête, et deux caissiers n'annoncent pas toujours le même prix pour la même commande. On découvre qu'il ne reste plus de lasagnes une fois la commande encaissée. La formule du midi est accordée à 14 h 10 par l'un, refusée à 13 h 55 par l'autre. Le soir, personne ne sait dire ce qui s'est le plus vendu.

La direction commande un logiciel. Elle prévient que ses règles vont changer, et exige que chacune soit vérifiée par un test, pour qu'un changement ne casse rien en silence.

Voici les règles actuelles.

- Les prix sont au centime près. Une remise s'arrondit au centime inférieur.
- La cafétéria vend des plats, des boissons et des desserts. Chaque article a un nom et un prix, et un plat est végétarien ou non.
- Une commande porte un numéro et contient au moins un article, éventuellement plusieurs fois le même. Une fois passée, elle ne change plus.
- Une commande n'est acceptée que si le stock contient tous ses articles.
- Entre 11 h 30 et 14 h, une commande qui contient au moins un plat, un dessert et une boisson coûte 15 % de moins. 11 h 30 fait partie de la formule, 14 h n'en fait plus partie.
- Le soir, la direction veut la recette, la commande la plus chère, le nombre d'articles vendus dans chaque catégorie et les articles les plus vendus.

La carte compte aujourd'hui cinq articles.

| Nom | Sorte | Prix | Végétarien |
| --- | ----- | ---- | ---------- |
| Curry de légumes | plat | 6,00 € | oui |
| Lasagnes | plat | 6,50 € | non |
| Café | boisson | 1,20 € | |
| Jus d'orange | boisson | 2,50 € | |
| Tarte aux pommes | dessert | 3,00 € | |

## Mise en place

Le logiciel est un projet Maven indépendant, en Java 25. Placez ce `pom.xml` à la racine d'un dossier vide. Le code va dans `src/main/java/fr/cafeteria`, et les tests dans `src/test/java/fr/cafeteria`.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<project xmlns="http://maven.apache.org/POM/4.0.0"
         xmlns:xsi="http://www.w3.org/2001/XMLSchema-instance"
         xsi:schemaLocation="http://maven.apache.org/POM/4.0.0 https://maven.apache.org/xsd/maven-4.0.0.xsd">
    <modelVersion>4.0.0</modelVersion>

    <groupId>fr.cafeteria</groupId>
    <artifactId>cafeteria</artifactId>
    <version>1.0-SNAPSHOT</version>

    <properties>
        <maven.compiler.release>25</maven.compiler.release>
        <project.build.sourceEncoding>UTF-8</project.build.sourceEncoding>
    </properties>

    <dependencies>
        <dependency>
            <groupId>org.junit.jupiter</groupId>
            <artifactId>junit-jupiter</artifactId>
            <version>6.1.3</version>
            <scope>test</scope>
        </dependency>
    </dependencies>

    <build>
        <plugins>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-compiler-plugin</artifactId>
                <version>3.15.0</version>
            </plugin>
            <plugin>
                <groupId>org.apache.maven.plugins</groupId>
                <artifactId>maven-surefire-plugin</artifactId>
                <version>3.5.6</version>
            </plugin>
        </plugins>
    </build>
</project>
```

Les tests se lancent avec `mvn test`. Pour utiliser `./mvnw test` à la place, copiez dans le dossier le Maven Wrapper d'un autre projet, c'est-à-dire `mvnw`, `mvnw.cmd` et le dossier `.mvn`.

## Consignes

1. Écrivez le type `Prix`. Il refuse les montants négatifs, additionne deux prix et applique une remise en pourcentage. Pourquoi ni un `double`, ni un simple `int` ? Pour tester l'arrondi, pourquoi 4,50 € avec 10 % de remise est-il un mauvais exemple ?

2. Écrivez les articles de la carte, de sorte que le compilateur sache qu'il n'en existe que trois sortes. Un article sans nom ou sans prix est refusé, et cette règle n'est écrite qu'une fois. Rangez la carte dans une classe de test, pour la réutiliser dans tous les tests suivants.

3. Écrivez la classe `Commande`, qui donne son total. Deux commandes de même numéro sont la même commande, y compris dans un `HashSet`. Quel test prouve que modifier la liste qui a servi à créer une commande ne la change pas ? Pourquoi `Commande` n'est-elle pas un record, comme `Prix` ?

4. Le stock devra compter les articles d'une commande, et le bilan les ventes de la journée. Écrivez un seul `Compteur`, qui compte des éléments de n'importe quel type sans perdre ce type. Il dit combien de fois il a vu un élément et quels sont les `n` plus fréquents, le premier vu passant devant à égalité. Testez-le avec des chaînes de caractères. Pourquoi est-ce suffisant ? Que donnerait-il avec une classe qui ne redéfinit pas `equals` ?

5. Écrivez le `Stock`. Si un seul article manque, la commande est refusée en entier, et le refus dit quel article manque, combien il en fallait et combien il en reste. Pourquoi est-il faux de retirer les articles un par un en vérifiant au fur et à mesure ? Écrivez le test qui le prouve.

6. Le chef range son menu végétarien, le curry et un gratin de courge à 5,80 €, dans une `List<Plat>`. Il veut en faire une commande, et compter ses plats avec un `Compteur<Article>`. Pourquoi Java refuse-t-il ? S'il acceptait, que pourrait faire la commande à la liste du chef ? Corrigez sans changer le type de cette liste.

7. Écrivez le `Bilan` de la journée, sans boucle. Que doit répondre une journée sans commande ? Un test compare les ventes par catégorie avec `Map.of("plat", 2, ...)` et échoue, alors que les nombres sont justes. Pourquoi ?

8. Écrivez la `Caisse`, qui calcule ce que le client doit payer. Demain, elle devra appliquer d'autres remises, pour les étudiants boursiers par exemple, sans être modifiée. Ses tests doivent pouvoir se placer à n'importe quelle heure de la journée. Testez les deux côtés de chaque borne. Qui doit connaître l'heure, la caisse ou la formule ?

9. La direction annonce deux changements. La cafétéria vend désormais des snacks, qui ont un nom et un prix, forment leur propre catégorie au bilan et peuvent remplacer le dessert dans la formule. La formule passe aussi à 20 %, et commence à 11 h. Commencez par les tests. Quels endroits le compilateur vous signale-t-il, et lesquels seuls les tests révèlent-ils ? Quel test échoue alors qu'il n'aurait jamais dû dépendre du taux ?

## Pour aller plus loin

La carte doit maintenant être lue dans un fichier texte, à raison d'un article par ligne. Les champs sont séparés par des points-virgules. Un plat a quatre champs, le dernier valant `oui` ou `non` selon qu'il est végétarien, et les autres articles en ont trois.

```
plat;Curry de légumes;600;oui
plat;Lasagnes;650;non
boisson;Café;120
snack;Chips;150
dessert;Tarte aux pommes;300
```

Écrivez la lecture de la carte. Une ligne vide est ignorée, une ligne invalide est écartée avec son numéro et la raison, et la lecture continue. Testez-la sans créer de fichier. Quand une nouvelle sorte d'article apparaîtra, qu'est-ce qui signalera que la lecture doit changer ?
