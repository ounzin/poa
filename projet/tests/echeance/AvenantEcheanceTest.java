package fr.poa.assurauto.echeance;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.sinistres.ServiceSinistres;
import fr.poa.assurauto.sinistres.Sinistre;
import fr.poa.assurauto.socle.Assure;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Garantie;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Vehicule;
import fr.poa.assurauto.socle.Zone;

class AvenantEcheanceTest {

  /** Une doublure des sinistres, sans aucun sinistre déclaré. */
  private static final class AucunSinistre implements ServiceSinistres {

    @Override
    public Montant indemnisation(Contrat contrat, Sinistre sinistre) {
      throw new UnsupportedOperationException();
    }

    @Override
    public void declarer(Contrat contrat, Sinistre sinistre) {
      throw new UnsupportedOperationException();
    }

    @Override
    public List<Sinistre> sinistresDeclares(String numeroContrat) {
      return List.of();
    }

    @Override
    public int nombreSinistresResponsables(Contrat contrat) {
      return 0;
    }
  }

  private static final Contrat CONTRAT = new Contrat("CT-0001", new Assure("Alice Martin", 2),
      new Vehicule("AB-123-CD", new Montant(1_800_000)), Zone.GRANDE_VILLE,
      Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL, Garantie.BRIS_DE_GLACE), 90, LocalDate.of(2025, 3, 1));

  private static Montant remboursement(int primeEnCentimes, LocalDate dateResiliation) {
    ServiceEcheance service = new ServiceEcheanceStandard(new AucunSinistre(), contrat -> new Montant(primeEnCentimes));
    return service.remboursement(CONTRAT, dateResiliation);
  }

  @Test
  void la_resiliation_retient_15_euros_de_frais() {
    assertEquals(new Montant(40_795), remboursement(85_293, LocalDate.of(2025, 9, 1)));
    assertEquals(new Montant(45_495), remboursement(94_770, LocalDate.of(2025, 9, 1)));
  }

  @Test
  void le_remboursement_ne_descend_pas_sous_zero() {
    assertEquals(Montant.ZERO, remboursement(2_000, LocalDate.of(2026, 2, 1)));
  }
}
