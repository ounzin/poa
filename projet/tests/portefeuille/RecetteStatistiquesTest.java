package fr.poa.assurauto.portefeuille;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Map;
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

class RecetteStatistiquesTest {

  /** Les statistiques n'ont pas besoin de l'échéance, et cette doublure refuse d'être appelée. */
  private static final class EcheanceInutile implements ServiceEcheance {

    @Override
    public int nouveauCoefficient(int coefficient, int sinistresResponsables) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Contrat renouveler(Contrat contrat) {
      throw new UnsupportedOperationException();
    }

    @Override
    public Montant remboursement(Contrat contrat, LocalDate dateResiliation) {
      throw new UnsupportedOperationException();
    }
  }

  /** Une doublure du tarif, dont la prime vaut le coefficient du contrat multiplié par 1 000 centimes. */
  private static final Tarificateur TARIF_DU_COEFFICIENT = contrat -> new Montant(contrat.coefficient() * 1_000);

  private final ServicePortefeuille portefeuille = new ServicePortefeuilleStandard(TARIF_DU_COEFFICIENT, new EcheanceInutile());

  private static Contrat contrat(String numero, Zone zone, int coefficient) {
    return new Contrat(numero, new Assure("Alice Martin", 5), new Vehicule("AB-123-CD", new Montant(1_800_000)),
        zone, Set.of(Garantie.RESPONSABILITE_CIVILE), coefficient, LocalDate.of(2025, 3, 1));
  }

  private static final List<Contrat> CONTRATS = List.of(
      contrat("CT-0001", Zone.GRANDE_VILLE, 90),
      contrat("CT-0002", Zone.RURALE, 95),
      contrat("CT-0003", Zone.GRANDE_VILLE, 100));

  @Test
  void nombre_par_zone_compte_les_contrats_de_chaque_zone() {
    assertEquals(Map.of(Zone.RURALE, 1, Zone.URBAINE, 0, Zone.GRANDE_VILLE, 2), portefeuille.nombreParZone(CONTRATS));
  }

  @Test
  void les_trois_zones_sont_toujours_presentes() {
    assertEquals(Map.of(Zone.RURALE, 0, Zone.URBAINE, 0, Zone.GRANDE_VILLE, 0), portefeuille.nombreParZone(List.of()));
  }

  @Test
  void la_prime_totale_additionne_les_primes_du_tarif() {
    assertEquals(new Montant(285_000), portefeuille.primeTotale(CONTRATS));
  }
}
