package fr.poa.assurauto.tarification;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.socle.Assure;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Garantie;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Vehicule;
import fr.poa.assurauto.socle.Zone;

class AvenantTarificationTest {

  // Garantie.valueOf plutôt que Garantie.ASSISTANCE, pour que ces tests échouent sans empêcher la compilation quand l'avenant manque.
  private static final Garantie RC = Garantie.RESPONSABILITE_CIVILE;

  private static Garantie assistance() {
    return Garantie.valueOf("ASSISTANCE");
  }

  private final Tarificateur tarificateur = new TarificateurStandard();

  private Montant prime(int valeurEnCentimes, Set<Garantie> garanties, Zone zone, int anneesDePermis, int coefficient) {
    return tarificateur.primeAnnuelle(new Contrat("CT-0001", new Assure("Alice Martin", anneesDePermis),
        new Vehicule("AB-123-CD", new Montant(valeurEnCentimes)), zone, garanties, coefficient, LocalDate.of(2025, 3, 1)));
  }

  @Test
  void l_assistance_coute_40_euros() {
    assertEquals(new Montant(34_000), prime(1_200_000, Set.of(RC, assistance()), Zone.URBAINE, 5, 100));
  }

  @Test
  void trois_garanties_donnent_une_remise_de_10_pour_cent() {
    assertEquals(new Montant(85_293), prime(1_800_000, Set.of(RC, Garantie.VOL, Garantie.BRIS_DE_GLACE), Zone.GRANDE_VILLE, 2, 90));
    assertEquals(new Montant(41_400), prime(1_200_000, Set.of(RC, Garantie.VOL, assistance()), Zone.URBAINE, 5, 100));
  }
}
