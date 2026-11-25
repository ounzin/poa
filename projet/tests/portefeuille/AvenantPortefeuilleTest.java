package fr.poa.assurauto.portefeuille;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.echeance.ServiceEcheance;
import fr.poa.assurauto.socle.Assure;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Garantie;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Vehicule;
import fr.poa.assurauto.socle.Zone;
import fr.poa.assurauto.tarification.Tarificateur;

class AvenantPortefeuilleTest {

  /** Une doublure de l'échéance, dont le contrat renouvelé a toujours un coefficient de 50. */
  private static final class EcheanceAuCoefficient50 implements ServiceEcheance {

    @Override
    public int nouveauCoefficient(int coefficient, int sinistresResponsables) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Contrat renouveler(Contrat contrat) {
      Assure assure = new Assure(contrat.assure().nom(), contrat.assure().anneesDePermis() + 1);
      return new Contrat(contrat.numero(), assure, contrat.vehicule(), contrat.zone(), contrat.garanties(), 50,
          contrat.dateEcheance());
    }

    @Override
    public Montant remboursement(Contrat contrat, LocalDate dateResiliation) {
      throw new UnsupportedOperationException();
    }
  }

  private static final Tarificateur TARIF_DU_COEFFICIENT = contrat -> new Montant(contrat.coefficient() * 1_000);

  private final ServicePortefeuille portefeuille = new ServicePortefeuilleStandard(TARIF_DU_COEFFICIENT, new EcheanceAuCoefficient50());

  private static final String EN_TETE = "numero;nom;anneesDePermis;immatriculation;valeur;zone;garanties;coefficient;dateEffet";

  private static List<String> numeros(ResultatImport resultat) {
    return resultat.contrats().stream().map(Contrat::numero).toList();
  }

  private static Contrat contrat(String numero, LocalDate dateEffet) {
    return new Contrat(numero, new Assure("Alice Martin", 5), new Vehicule("AB-123-CD", new Montant(1_800_000)),
        Zone.URBAINE, Set.of(Garantie.RESPONSABILITE_CIVILE), 100, dateEffet);
  }

  @Test
  void l_import_lit_la_garantie_assistance() {
    ResultatImport resultat = portefeuille.importer(List.of(EN_TETE,
        "CT-0006;Farid Benali;5;UV-678-WX;12000;URBAINE;RESPONSABILITE_CIVILE,ASSISTANCE;100;2025-03-20"));
    assertEquals(List.of("CT-0006"), numeros(resultat));
    assertTrue(resultat.contrats().get(0).couvre(Garantie.valueOf("ASSISTANCE")));
  }

  @Test
  void l_exemple_de_l_avenant() {
    ResultatImport resultat = portefeuille.importer(List.of(EN_TETE,
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE;90;2025-03-01",
        "CT-0002;Bruno Petit;1;EF-456-GH;9000;RURALE;RESPONSABILITE_CIVILE,VOL;95;2025-04-15",
        "CT-0003;Chloé Diaz;10;IJ-789-KL;25000;URBAINE;VOL;100;2025-05-01",
        "",
        "CT-0004;David Morel;5;MN-012-OP;12000;BANLIEUE;RESPONSABILITE_CIVILE;100;2025-06-01",
        "CT-0005;Emma Roux;10;QR-345-ST;25000;URBAINE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE,TOUS_RISQUES;100;2025-07-01",
        "CT-0006;Farid Benali;5;UV-678-WX;12000;URBAINE;RESPONSABILITE_CIVILE,ASSISTANCE;100;2025-03-20",
        "CT-0002;Gabriel Leroy;8;YZ-901-AB;15000;RURALE;RESPONSABILITE_CIVILE;100;2025-09-01"));
    assertEquals(List.of("CT-0001", "CT-0002", "CT-0005", "CT-0006"), numeros(resultat));
    assertEquals(List.of(4, 6, 9), resultat.lignesRejetees());
  }

  @Test
  void les_avis_sont_tries_par_date_d_echeance() {
    List<Contrat> contrats = List.of(contrat("CT-0001", LocalDate.of(2025, 7, 1)),
        contrat("CT-0002", LocalDate.of(2025, 4, 15)), contrat("CT-0005", LocalDate.of(2025, 3, 1)));
    List<AvisEcheance> avis = portefeuille.avisEcheance(contrats, LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    assertEquals(List.of("CT-0005", "CT-0002", "CT-0001"), avis.stream().map(AvisEcheance::numeroContrat).toList());
  }
}
