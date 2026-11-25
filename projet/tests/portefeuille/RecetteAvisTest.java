package fr.poa.assurauto.portefeuille;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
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

class RecetteAvisTest {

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

  /** Une doublure du tarif, dont la prime vaut le coefficient du contrat multiplié par 1 000 centimes. */
  private static final Tarificateur TARIF_DU_COEFFICIENT = contrat -> new Montant(contrat.coefficient() * 1_000);

  private final ServicePortefeuille portefeuille = new ServicePortefeuilleStandard(TARIF_DU_COEFFICIENT, new EcheanceAuCoefficient50());

  private static Contrat contrat(String numero, String nom, LocalDate dateEffet) {
    return new Contrat(numero, new Assure(nom, 5), new Vehicule("AB-123-CD", new Montant(1_800_000)),
        Zone.URBAINE, Set.of(Garantie.RESPONSABILITE_CIVILE), 100, dateEffet);
  }

  private static final Contrat ALICE = contrat("CT-0001", "Alice Martin", LocalDate.of(2025, 3, 1));
  private static final Contrat BRUNO = contrat("CT-0002", "Bruno Petit", LocalDate.of(2025, 4, 15));
  private static final Contrat EMMA = contrat("CT-0005", "Emma Roux", LocalDate.of(2025, 7, 1));
  private static final List<Contrat> CONTRATS = List.of(ALICE, BRUNO, EMMA);

  @Test
  void un_avis_pour_chaque_echeance_de_la_periode() {
    List<AvisEcheance> avis = portefeuille.avisEcheance(CONTRATS, LocalDate.of(2026, 3, 1), LocalDate.of(2026, 4, 30));
    assertEquals(List.of(
        new AvisEcheance("CT-0001", "Alice Martin", LocalDate.of(2026, 3, 1), new Montant(50_000)),
        new AvisEcheance("CT-0002", "Bruno Petit", LocalDate.of(2026, 4, 15), new Montant(50_000))), avis);
  }

  @Test
  void la_nouvelle_prime_est_celle_du_contrat_renouvele() {
    List<AvisEcheance> avis = portefeuille.avisEcheance(List.of(ALICE), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31));
    assertEquals(new Montant(50_000), avis.get(0).nouvellePrime());
  }

  @Test
  void les_deux_bornes_de_la_periode_sont_comprises() {
    List<AvisEcheance> avis = portefeuille.avisEcheance(CONTRATS, LocalDate.of(2026, 4, 15), LocalDate.of(2026, 7, 1));
    assertEquals(List.of("CT-0002", "CT-0005"), avis.stream().map(AvisEcheance::numeroContrat).toList());
  }

  @Test
  void aucune_echeance_dans_la_periode_ne_donne_aucun_avis() {
    assertTrue(portefeuille.avisEcheance(CONTRATS, LocalDate.of(2026, 8, 1), LocalDate.of(2026, 12, 31)).isEmpty());
    assertTrue(portefeuille.avisEcheance(List.of(), LocalDate.of(2026, 1, 1), LocalDate.of(2026, 12, 31)).isEmpty());
  }

  @Test
  void une_periode_a_l_envers_est_refusee() {
    assertThrows(IllegalArgumentException.class,
        () -> portefeuille.avisEcheance(CONTRATS, LocalDate.of(2026, 4, 30), LocalDate.of(2026, 3, 1)));
  }
}
