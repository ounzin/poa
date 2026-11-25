package fr.poa.assurauto;

import static org.junit.jupiter.api.Assertions.fail;

import java.lang.reflect.Constructor;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.lang.reflect.RecordComponent;
import java.lang.reflect.Type;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;

/**
 * Vérifie que les classes et les méthodes imposées par le cahier des charges existent,
 * avec exactement les noms, les types et l'ordre des paramètres attendus.
 *
 * Ce test n'utilise que la réflexion. Il compile donc même quand une classe manque,
 * et chaque test donne la liste complète des écarts d'une partie.
 */
class ConformiteTest {

  private static final String RACINE = "fr.poa.assurauto.";

  private static final Map<String, String> NOMS_COMPLETS = Map.ofEntries(
      Map.entry("String", "java.lang.String"),
      Map.entry("Integer", "java.lang.Integer"),
      Map.entry("LocalDate", "java.time.LocalDate"),
      Map.entry("List", "java.util.List"),
      Map.entry("Map", "java.util.Map"),
      Map.entry("Set", "java.util.Set"),
      Map.entry("Zone", RACINE + "socle.Zone"),
      Map.entry("Garantie", RACINE + "socle.Garantie"),
      Map.entry("Montant", RACINE + "socle.Montant"),
      Map.entry("Assure", RACINE + "socle.Assure"),
      Map.entry("Vehicule", RACINE + "socle.Vehicule"),
      Map.entry("Contrat", RACINE + "socle.Contrat"),
      Map.entry("Tarificateur", RACINE + "tarification.Tarificateur"),
      Map.entry("TypeSinistre", RACINE + "sinistres.TypeSinistre"),
      Map.entry("Sinistre", RACINE + "sinistres.Sinistre"),
      Map.entry("ServiceSinistres", RACINE + "sinistres.ServiceSinistres"),
      Map.entry("ServiceEcheance", RACINE + "echeance.ServiceEcheance"),
      Map.entry("ResultatImport", RACINE + "portefeuille.ResultatImport"),
      Map.entry("AvisEcheance", RACINE + "portefeuille.AvisEcheance"));

  private static final Pattern MOT = Pattern.compile("[A-Za-z]+");
  private static final Pattern PACKAGE = Pattern.compile("[a-z][a-z0-9_]*\\.");

  private final List<String> ecarts = new ArrayList<>();

  @Test
  void le_socle_est_conforme() {
    enumeration("socle.Zone", Set.of("RURALE", "URBAINE", "GRANDE_VILLE"), Set.of());
    enumeration("socle.Garantie", Set.of("RESPONSABILITE_CIVILE", "VOL", "BRIS_DE_GLACE", "TOUS_RISQUES"), Set.of("ASSISTANCE"));
    Class<?> montant = record("socle.Montant", "int centimes");
    if (montant != null) {
      constante(montant, "ZERO");
      methode(montant, "Montant plus(Montant)");
      methode(montant, "Montant pourcentage(int)");
    }
    record("socle.Assure", "String nom", "int anneesDePermis");
    record("socle.Vehicule", "String immatriculation", "Montant valeur");
    Class<?> contrat = record("socle.Contrat", "String numero", "Assure assure", "Vehicule vehicule", "Zone zone",
        "Set<Garantie> garanties", "int coefficient", "LocalDate dateEffet");
    if (contrat != null) {
      methode(contrat, "LocalDate dateEcheance()");
      methode(contrat, "boolean couvre(Garantie)");
      methode(contrat, "boolean estEnVigueurLe(LocalDate)");
    }
    verifier();
  }

  @Test
  void la_tarification_est_conforme() {
    Class<?> tarificateur = interfaceAvec("tarification.Tarificateur", "Montant primeAnnuelle(Contrat)");
    implementation("tarification.TarificateurStandard", tarificateur, "TarificateurStandard()");
    verifier();
  }

  @Test
  void les_sinistres_sont_conformes() {
    enumeration("sinistres.TypeSinistre", Set.of("ACCIDENT_RESPONSABLE", "ACCIDENT_NON_RESPONSABLE", "VOL", "BRIS_DE_GLACE"), Set.of());
    record("sinistres.Sinistre", "LocalDate date", "TypeSinistre type", "Montant dommages");
    Class<?> exception = classe("sinistres.SinistreHorsPeriodeException");
    if (exception != null && !RuntimeException.class.isAssignableFrom(exception)) {
      ecarts.add("SinistreHorsPeriodeException doit hériter de RuntimeException");
    }
    Class<?> service = interfaceAvec("sinistres.ServiceSinistres",
        "Montant indemnisation(Contrat, Sinistre)",
        "void declarer(Contrat, Sinistre)",
        "List<Sinistre> sinistresDeclares(String)",
        "int nombreSinistresResponsables(Contrat)");
    implementation("sinistres.ServiceSinistresStandard", service, "ServiceSinistresStandard()");
    verifier();
  }

  @Test
  void l_echeance_est_conforme() {
    Class<?> service = interfaceAvec("echeance.ServiceEcheance",
        "int nouveauCoefficient(int, int)",
        "Contrat renouveler(Contrat)",
        "Montant remboursement(Contrat, LocalDate)");
    implementation("echeance.ServiceEcheanceStandard", service, "ServiceEcheanceStandard(ServiceSinistres, Tarificateur)");
    verifier();
  }

  @Test
  void le_portefeuille_est_conforme() {
    record("portefeuille.ResultatImport", "List<Contrat> contrats", "List<Integer> lignesRejetees");
    record("portefeuille.AvisEcheance", "String numeroContrat", "String nomAssure", "LocalDate dateEcheance", "Montant nouvellePrime");
    Class<?> service = interfaceAvec("portefeuille.ServicePortefeuille",
        "ResultatImport importer(List<String>)",
        "Map<Zone, Integer> nombreParZone(List<Contrat>)",
        "Montant primeTotale(List<Contrat>)",
        "List<AvisEcheance> avisEcheance(List<Contrat>, LocalDate, LocalDate)");
    implementation("portefeuille.ServicePortefeuilleStandard", service, "ServicePortefeuilleStandard(Tarificateur, ServiceEcheance)");
    verifier();
  }

  // Les vérifications

  private Class<?> classe(String nom) {
    try {
      Class<?> classe = Class.forName(RACINE + nom);
      if (!Modifier.isPublic(classe.getModifiers())) {
        ecarts.add(simple(nom) + " doit être public");
      }
      return classe;
    } catch (ClassNotFoundException e) {
      ecarts.add("Classe introuvable : " + RACINE + nom);
      return null;
    }
  }

  private void enumeration(String nom, Set<String> constantes, Set<String> permises) {
    Class<?> classe = classe(nom);
    if (classe == null) {
      return;
    }
    if (!classe.isEnum()) {
      ecarts.add(simple(nom) + " doit être une énumération");
      return;
    }
    Set<String> trouvees = Arrays.stream(classe.getEnumConstants()).map(c -> ((Enum<?>) c).name()).collect(Collectors.toCollection(TreeSet::new));
    Set<String> manquantes = new TreeSet<>(constantes);
    manquantes.removeAll(trouvees);
    Set<String> enTrop = new TreeSet<>(trouvees);
    enTrop.removeAll(constantes);
    enTrop.removeAll(permises);
    if (!manquantes.isEmpty()) {
      ecarts.add(simple(nom) + " : constantes manquantes " + manquantes);
    }
    if (!enTrop.isEmpty()) {
      ecarts.add(simple(nom) + " : constantes inattendues " + enTrop);
    }
  }

  private Class<?> record(String nom, String... composants) {
    Class<?> classe = classe(nom);
    if (classe == null) {
      return null;
    }
    if (!classe.isRecord()) {
      ecarts.add(simple(nom) + " doit être un record");
      return classe;
    }
    List<String> attendus = Arrays.stream(composants).map(ConformiteTest::complet).toList();
    List<String> trouves = Arrays.stream(classe.getRecordComponents())
        .map(c -> c.getGenericType().getTypeName() + " " + c.getName()).toList();
    if (!attendus.equals(trouves)) {
      ecarts.add(simple(nom) + " : composants attendus (" + String.join(", ", composants) + "), trouvés ("
          + Arrays.stream(classe.getRecordComponents()).map(ConformiteTest::court).collect(Collectors.joining(", ")) + ")");
    }
    return classe;
  }

  private Class<?> interfaceAvec(String nom, String... methodes) {
    Class<?> classe = classe(nom);
    if (classe == null) {
      return null;
    }
    if (!classe.isInterface()) {
      ecarts.add(simple(nom) + " doit être une interface");
    }
    for (String methode : methodes) {
      methode(classe, methode);
    }
    return classe;
  }

  private void implementation(String nom, Class<?> interfaceImposee, String constructeur) {
    Class<?> classe = classe(nom);
    if (classe == null) {
      return;
    }
    if (interfaceImposee != null && !interfaceImposee.isAssignableFrom(classe)) {
      ecarts.add(simple(nom) + " doit implémenter " + interfaceImposee.getSimpleName());
    }
    String attendu = complet(constructeur.substring(constructeur.indexOf('(')));
    boolean trouve = false;
    for (Constructor<?> c : classe.getConstructors()) {
      trouve |= parametres(c.getGenericParameterTypes()).equals(attendu);
    }
    if (!trouve) {
      ecarts.add(simple(nom) + " : constructeur public attendu " + constructeur + ", trouvés "
          + Arrays.stream(classe.getConstructors()).map(c -> classe.getSimpleName() + court(parametres(c.getGenericParameterTypes()))).toList());
    }
  }

  /** La signature s'écrit comme dans le cahier des charges, par exemple « Montant plus(Montant) ». */
  private void methode(Class<?> classe, String signature) {
    int parenthese = signature.indexOf('(');
    int espace = signature.lastIndexOf(' ', parenthese);
    String retour = signature.substring(0, espace);
    String nom = signature.substring(espace + 1, parenthese);
    String parametresAttendus = complet(signature.substring(parenthese));
    List<Method> memeNom = Arrays.stream(classe.getMethods()).filter(m -> m.getName().equals(nom)).toList();
    for (Method m : memeNom) {
      if (parametres(m.getGenericParameterTypes()).equals(parametresAttendus)) {
        if (!m.getGenericReturnType().getTypeName().equals(complet(retour))) {
          ecarts.add(classe.getSimpleName() + "." + nom + " doit renvoyer " + retour + ", et non " + court(m.getGenericReturnType().getTypeName()));
        }
        return;
      }
    }
    ecarts.add(classe.getSimpleName() + " : méthode publique attendue " + signature
        + (memeNom.isEmpty() ? ", introuvable" : ", trouvée " + memeNom.stream()
            .map(m -> court(m.getGenericReturnType().getTypeName()) + " " + nom + court(parametres(m.getGenericParameterTypes())))
            .toList()));
  }

  private void constante(Class<?> classe, String nom) {
    try {
      Field champ = classe.getField(nom);
      int modificateurs = champ.getModifiers();
      if (!Modifier.isStatic(modificateurs) || !Modifier.isFinal(modificateurs) || champ.getType() != classe) {
        ecarts.add(classe.getSimpleName() + "." + nom + " doit être une constante public static final de type " + classe.getSimpleName());
      }
    } catch (NoSuchFieldException e) {
      ecarts.add(classe.getSimpleName() + " : constante publique " + nom + " introuvable");
    }
  }

  private void verifier() {
    if (!ecarts.isEmpty()) {
      fail(ecarts.size() + " écart(s) avec le cahier des charges :\n  - " + String.join("\n  - ", ecarts));
    }
  }

  // Les noms de types

  private static String simple(String nom) {
    return nom.substring(nom.lastIndexOf('.') + 1);
  }

  private static String parametres(Type[] types) {
    return Arrays.stream(types).map(Type::getTypeName).collect(Collectors.joining(", ", "(", ")"));
  }

  /** « List<Contrat> » devient « java.util.List<fr.poa.assurauto.socle.Contrat> ». */
  private static String complet(String court) {
    Matcher m = MOT.matcher(court);
    StringBuilder resultat = new StringBuilder();
    while (m.find()) {
      m.appendReplacement(resultat, Matcher.quoteReplacement(NOMS_COMPLETS.getOrDefault(m.group(), m.group())));
    }
    m.appendTail(resultat);
    return resultat.toString();
  }

  /** L'inverse, qui retire les noms de packages pour des messages lisibles. */
  private static String court(String complet) {
    return PACKAGE.matcher(complet).replaceAll("");
  }

  private static String court(RecordComponent composant) {
    return court(composant.getGenericType().getTypeName()) + " " + composant.getName();
  }
}
