package fr.poa.assurauto;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.echeance.ServiceEcheance;
import fr.poa.assurauto.echeance.ServiceEcheanceStandard;
import fr.poa.assurauto.portefeuille.AvisEcheance;
import fr.poa.assurauto.portefeuille.ResultatImport;
import fr.poa.assurauto.portefeuille.ServicePortefeuille;
import fr.poa.assurauto.portefeuille.ServicePortefeuilleStandard;
import fr.poa.assurauto.sinistres.ServiceSinistres;
import fr.poa.assurauto.sinistres.ServiceSinistresStandard;
import fr.poa.assurauto.sinistres.Sinistre;
import fr.poa.assurauto.sinistres.TypeSinistre;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Zone;
import fr.poa.assurauto.tarification.Tarificateur;
import fr.poa.assurauto.tarification.TarificateurStandard;

/** Les exemples de l'avenant, avec les quatre parties assemblées comme dans le programme principal. */
class AssemblageTest {

  private static final List<String> FICHIER = List.of(
      "numero;nom;anneesDePermis;immatriculation;valeur;zone;garanties;coefficient;dateEffet",
      "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE;90;2025-03-01",
      "CT-0002;Bruno Petit;1;EF-456-GH;9000;RURALE;RESPONSABILITE_CIVILE,VOL;95;2025-04-15",
      "CT-0003;Chloé Diaz;10;IJ-789-KL;25000;URBAINE;VOL;100;2025-05-01",
      "",
      "CT-0004;David Morel;5;MN-012-OP;12000;BANLIEUE;RESPONSABILITE_CIVILE;100;2025-06-01",
      "CT-0005;Emma Roux;10;QR-345-ST;25000;URBAINE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE,TOUS_RISQUES;100;2025-07-01",
      "CT-0006;Farid Benali;5;UV-678-WX;12000;URBAINE;RESPONSABILITE_CIVILE,ASSISTANCE;100;2025-03-20",
      "CT-0002;Gabriel Leroy;8;YZ-901-AB;15000;RURALE;RESPONSABILITE_CIVILE;100;2025-09-01");

  private final Tarificateur tarificateur = new TarificateurStandard();
  private final ServiceSinistres sinistres = new ServiceSinistresStandard();
  private final ServiceEcheance echeance = new ServiceEcheanceStandard(sinistres, tarificateur);
  private final ServicePortefeuille portefeuille = new ServicePortefeuilleStandard(tarificateur, echeance);

  private final ResultatImport resultat = portefeuille.importer(FICHIER);

  private Contrat contrat(String numero) {
    return resultat.contrats().stream().filter(contrat -> contrat.numero().equals(numero)).findFirst().orElseThrow();
  }

  @Test
  void l_import_garde_quatre_contrats() {
    assertEquals(List.of("CT-0001", "CT-0002", "CT-0005", "CT-0006"), resultat.contrats().stream().map(Contrat::numero).toList());
    assertEquals(List.of(4, 6, 9), resultat.lignesRejetees());
  }

  @Test
  void les_primes_des_contrats_importes() {
    assertEquals(new Montant(85_293), tarificateur.primeAnnuelle(contrat("CT-0001")));
    assertEquals(new Montant(47_238), tarificateur.primeAnnuelle(contrat("CT-0002")));
    assertEquals(new Montant(122_400), tarificateur.primeAnnuelle(contrat("CT-0005")));
    assertEquals(new Montant(34_000), tarificateur.primeAnnuelle(contrat("CT-0006")));
  }

  @Test
  void les_statistiques_du_portefeuille() {
    assertEquals(Map.of(Zone.RURALE, 1, Zone.URBAINE, 2, Zone.GRANDE_VILLE, 1), portefeuille.nombreParZone(resultat.contrats()));
    assertEquals(new Montant(288_931), portefeuille.primeTotale(resultat.contrats()));
    assertEquals(new Montant(254_931), portefeuille.primeTotale(List.of(contrat("CT-0001"), contrat("CT-0002"), contrat("CT-0005"))));
  }

  @Test
  void les_avis_d_echeance_de_mars_et_avril() {
    assertEquals(List.of(
        new AvisEcheance("CT-0001", "Alice Martin", LocalDate.of(2026, 3, 1), new Montant(53_703)),
        new AvisEcheance("CT-0006", "Farid Benali", LocalDate.of(2026, 3, 20), new Montant(32_300)),
        new AvisEcheance("CT-0002", "Bruno Petit", LocalDate.of(2026, 4, 15), new Montant(44_752))),
        portefeuille.avisEcheance(resultat.contrats(), LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30)));
  }

  @Test
  void un_accident_responsable_change_le_renouvellement() {
    Contrat alice = contrat("CT-0001");
    sinistres.declarer(alice, new Sinistre(LocalDate.of(2025, 6, 10), TypeSinistre.ACCIDENT_RESPONSABLE, new Montant(240_000)));
    Contrat renouvele = echeance.renouveler(alice);
    assertEquals(112, renouvele.coefficient());
    assertEquals(new Montant(70_761), tarificateur.primeAnnuelle(renouvele));
  }

  @Test
  void la_resiliation_du_premier_septembre() {
    assertEquals(new Montant(40_795), echeance.remboursement(contrat("CT-0001"), LocalDate.of(2025, 9, 1)));
  }
}
