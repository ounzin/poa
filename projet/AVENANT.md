# Avenant n° 1 au cahier des charges AssurAuto

Quand une règle change, un assureur ne réécrit pas ses conditions générales. Il envoie à ses assurés un avenant, qui dit seulement ce qui change. Ce document joue ce rôle pour votre projet. Il complète le [cahier des charges](cahier-des-charges.md), et l'emporte sur lui quand les deux diffèrent. Tout ce qu'il ne mentionne pas reste inchangé.

Les nouvelles règles s'appliquent à tous les contrats, quelle que soit leur date d'effet.

Les interfaces, les records et les constructeurs imposés ne changent pas, et mes tests appelleront toujours les mêmes méthodes. Ils vérifieront en revanche les nouvelles règles. Seule l'énumération `Garantie` gagne une valeur.

## Le socle — une nouvelle garantie

L'assureur propose désormais une garantie d'assistance, qui couvre le dépannage et le remorquage du véhicule. Elle s'ajoute à la fin de l'énumération.

```java
package fr.poa.assurauto.socle;

public enum Garantie {
    RESPONSABILITE_CIVILE, VOL, BRIS_DE_GLACE, TOUS_RISQUES, ASSISTANCE
}
```

Un contrat peut maintenant comprendre jusqu'à cinq garanties, et la responsabilité civile reste obligatoire.

## Partie 1 — La tarification

L'assistance coûte 40 € par an.

| Garantie              | Prix par an                  |
| --------------------- | ---------------------------- |
| Responsabilité civile | 300 €                        |
| Vol                   | 1 % de la valeur du véhicule |
| Bris de glace         | 60 €                         |
| Tous risques          | 3 % de la valeur du véhicule |
| Assistance            | 40 €                         |

Un contrat qui comprend au moins trois garanties bénéficie d'une remise de 10 % sur le prix de ses garanties. La prime se calcule donc maintenant en cinq étapes, dans cet ordre, en gardant le centime inférieur à chaque étape.

1. On additionne le prix de chaque garantie du contrat.
2. À partir de trois garanties, on garde 90 % de ce montant.
3. On applique la zone.
4. On applique le supplément jeune conducteur.
5. On applique le coefficient de bonus-malus.

Reprenons la voiture de 18 000 € du cahier des charges, assurée en grande ville pour la responsabilité civile, le vol et le bris de glace, avec 2 ans de permis et un coefficient de 90. Les garanties coûtent toujours 540 €. Comme il y en a trois, la remise les ramène à 486 €. La grande ville porte la prime à 631,80 €, le jeune conducteur à 947,70 €, et le coefficient la ramène à 852,93 €.

| Véhicule | Garanties                                   | Zone         | Permis | Coefficient | Prime      |
| -------- | ------------------------------------------- | ------------ | ------ | ----------- | ---------- |
| 18 000 € | RC, vol, bris de glace                      | grande ville | 2 ans  | 90          | 852,93 €   |
| 9 000 €  | RC, vol                                     | rurale       | 1 an   | 95          | 472,38 €   |
| 25 000 € | RC, vol, bris de glace, tous risques        | urbaine      | 10 ans | 100         | 1 224,00 € |
| 12 000 € | RC, assistance                              | urbaine      | 5 ans  | 100         | 340,00 €   |
| 12 000 € | RC, vol, assistance                         | urbaine      | 5 ans  | 100         | 414,00 €   |

Le deuxième contrat n'a que deux garanties, et sa prime ne change pas.

## Partie 2 — Les sinistres

La franchise d'un accident responsable n'est plus fixe. Elle vaut 10 % des dommages retenus, c'est-à-dire des dommages une fois plafonnés à la valeur du véhicule, en gardant le centime inférieur. Elle vaut au moins 300 € et au plus 1 000 €. Les autres franchises ne changent pas.

| Type de sinistre         | Garantie nécessaire | Franchise                                          |
| ------------------------ | ------------------- | -------------------------------------------------- |
| Accident responsable     | Tous risques        | 10 % des dommages retenus, entre 300 € et 1 000 € |
| Accident non responsable | Aucune              | Aucune                                             |
| Vol                      | Vol                 | 250 €                                              |
| Bris de glace            | Bris de glace       | 50 €                                               |

Pour une voiture de 18 000 € assurée tous risques, un accident responsable de 2 400 € est toujours remboursé 2 100 €, car 10 % des dommages donnent 240 €, et la franchise ne descend pas sous 300 €. Un accident responsable de 6 000 € est remboursé 5 400 €, avec une franchise de 600 €. Un accident responsable de 25 000 € est remboursé 17 000 €. Les dommages sont d'abord plafonnés à 18 000 €, et la franchise, qui vaudrait 1 800 €, est ramenée à 1 000 €.

Un vol bénéficie maintenant d'un délai de carence. Un vol survenu moins de 30 jours après la date d'effet du contrat n'est pas indemnisé. Prenons le contrat de la voiture de 18 000 € de la partie 1, qui comprend la garantie vol et commence le 1er mars 2025. Un vol de 3 000 € survenu le 30 mars 2025 n'est pas remboursé. Le même vol, survenu le 31 mars 2025, est remboursé 2 750 €.

Le délai de carence ne touche que l'indemnisation. Un tel vol se déclare normalement avec `declarer`.

L'assistance est rendue par un dépanneur, et ne donne lieu à aucune indemnisation. Elle n'ajoute aucun type de sinistre.

## Partie 3 — Le bonus-malus et l'échéance

Une résiliation retient désormais 15 € de frais de dossier. On les retire du remboursement calculé au prorata, et le remboursement ne descend jamais sous zéro. Une résiliation le jour de l'échéance rapporte donc 0 €.

Le contrat de la partie 1 coûte maintenant 852,93 €. S'il est résilié le 1er septembre 2025, il reste 181 jours sur 365, ce qui donne 422,95 €. Une fois les frais retirés, l'assuré récupère 407,95 €.

Le calcul du coefficient et les règles du renouvellement ne changent pas. La prime du contrat renouvelé suit simplement le nouveau tarif. Le renouvellement du même contrat, avec un accident responsable le 10 juin 2025, coûte ainsi 707,61 € au lieu de 786,24 €. Si vos tests remplacent le tarificateur par une doublure, comme `TarificateurFixe`, ce changement ne les concerne pas.

## Partie 4 — Le portefeuille

`importer` lit la garantie `ASSISTANCE` comme les autres.

Une ligne dont le numéro de contrat a déjà été importé plus haut dans le fichier est rejetée, comme une ligne invalide. Seuls les contrats déjà importés comptent. Si la première ligne qui porte un numéro a été rejetée, une ligne suivante avec ce numéro peut donc être importée.

Voici l'exemple du cahier des charges, complété par deux lignes.

```
numero;nom;anneesDePermis;immatriculation;valeur;zone;garanties;coefficient;dateEffet
CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE;90;2025-03-01
CT-0002;Bruno Petit;1;EF-456-GH;9000;RURALE;RESPONSABILITE_CIVILE,VOL;95;2025-04-15
CT-0003;Chloé Diaz;10;IJ-789-KL;25000;URBAINE;VOL;100;2025-05-01

CT-0004;David Morel;5;MN-012-OP;12000;BANLIEUE;RESPONSABILITE_CIVILE;100;2025-06-01
CT-0005;Emma Roux;10;QR-345-ST;25000;URBAINE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE,TOUS_RISQUES;100;2025-07-01
CT-0006;Farid Benali;5;UV-678-WX;12000;URBAINE;RESPONSABILITE_CIVILE,ASSISTANCE;100;2025-03-20
CT-0002;Gabriel Leroy;8;YZ-901-AB;15000;RURALE;RESPONSABILITE_CIVILE;100;2025-09-01
```

L'import renvoie les contrats CT-0001, CT-0002, CT-0005 et CT-0006, et les lignes rejetées 4, 6 et 9. La ligne 9 est valide, mais le numéro CT-0002 a déjà été importé à la ligne 3.

Avec ces quatre contrats, `nombreParZone` compte un contrat en zone rurale, deux en zone urbaine et un en grande ville. `primeTotale` donne 2 889,31 €. Pour les trois contrats de l'exemple d'origine, elle donne 2 549,31 €.

Les avis d'échéance ne suivent plus l'ordre de la liste reçue. Ils sont triés par date d'échéance, puis par numéro de contrat quand deux contrats ont la même échéance. Pour les quatre contrats, sans sinistre déclaré, la période du 1er mars au 30 avril 2026 donne trois avis, dans cet ordre.

| Contrat | Assuré       | Échéance       | Nouvelle prime |
| ------- | ------------ | -------------- | -------------- |
| CT-0001 | Alice Martin | 1er mars 2026  | 537,03 €       |
| CT-0006 | Farid Benali | 20 mars 2026   | 323,00 €       |
| CT-0002 | Bruno Petit  | 15 avril 2026  | 447,52 €       |

## Ce que vous rendez

- Votre code applique les nouvelles règles. Les classes `Avenant…Test` des tests fournis les vérifient, partie par partie. Elles se copient comme les autres, selon la section « Tester sa partie » du cahier des charges.
- Les commits qui prennent en compte l'avenant ont un message qui commence par `Avenant :`, par exemple `Avenant : remise à partir de trois garanties`.

L'avenant vaut 3 points, notés pour le groupe. Mes tests vérifient les nouvelles règles, et je regarde dans le code et dans l'historique où chaque changement a dû être fait. Une règle bien isolée se change en un seul endroit.

Si une règle vous paraît ambiguë, posez-moi la question par mail.
