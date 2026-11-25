package fr.poa.assurauto.echeance;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.sinistres.ServiceSinistres;
import fr.poa.assurauto.sinistres.Sinistre;
import fr.poa.assurauto.sinistres.TypeSinistre;
import fr.poa.assurauto.socle.Assure;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Garantie;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Vehicule;
import fr.poa.assurauto.socle.Zone;
import fr.poa.assurauto.tarification.Tarificateur;

class RecetteEcheanceTest {

  /** Une doublure des sinistres, qui connaît d'avance les sinistres déclarés. */
  private static final class SinistresConnus implements ServiceSinistres {

    private final List<Sinistre> sinistres;

    SinistresConnus(Sinistre... sinistres) {
      this.sinistres = List.of(sinistres);
    }

    @Override
    public Montant indemnisation(Contrat contrat, Sinistre sinistre) {
      throw new UnsupportedOperationException("indemnisation n'est pas utile à l'échéance");
    }

    @Override
    public void declarer(Contrat contrat, Sinistre sinistre) {
      throw new UnsupportedOperationException("declarer n'est pas utile à l'échéance");
    }

    @Override
    public List<Sinistre> sinistresDeclares(String numeroContrat) {
      return sinistres;
    }

    @Override
    public int nombreSinistresResponsables(Contrat contrat) {
      return (int) sinistres.stream()
          .filter(sinistre -> sinistre.type() == TypeSinistre.ACCIDENT_RESPONSABLE)
          .filter(sinistre -> contrat.estEnVigueurLe(sinistre.date()))
          .count();
    }
  }

  private static final Tarificateur PRIME_FIXE = contrat -> new Montant(94_770);
  private static final Vehicule CLIO = new Vehicule("AB-123-CD", new Montant(1_800_000));
  private static final Set<Garantie> GARANTIES = Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL, Garantie.BRIS_DE_GLACE);
  private static final Contrat CONTRAT = new Contrat("CT-0001", new Assure("Alice Martin", 2), CLIO,
      Zone.GRANDE_VILLE, GARANTIES, 90, LocalDate.of(2025, 3, 1));

  private static Sinistre sinistre(int annee, int mois, int jour, TypeSinistre type) {
    return new Sinistre(LocalDate.of(annee, mois, jour), type, new Montant(240_000));
  }

  private static ServiceEcheance service(Sinistre... sinistres) {
    return new ServiceEcheanceStandard(new SinistresConnus(sinistres), PRIME_FIXE);
  }

  @Test
  void sans_sinistre_responsable_le_coefficient_baisse_de_5_pour_cent() {
    assertEquals(95, service().nouveauCoefficient(100, 0));
    assertEquals(332, service().nouveauCoefficient(350, 0));
  }

  @Test
  void chaque_sinistre_responsable_augmente_le_coefficient_de_25_pour_cent() {
    assertEquals(112, service().nouveauCoefficient(90, 1));
    assertEquals(156, service().nouveauCoefficient(100, 2));
    assertEquals(195, service().nouveauCoefficient(100, 3));
  }

  @Test
  void le_coefficient_reste_entre_50_et_350() {
    assertEquals(50, service().nouveauCoefficient(52, 0));
    assertEquals(50, service().nouveauCoefficient(50, 0));
    assertEquals(350, service().nouveauCoefficient(300, 1));
    assertEquals(350, service().nouveauCoefficient(100, 10));
  }

  @Test
  void renouveler_garde_le_numero_le_vehicule_la_zone_et_les_garanties() {
    Contrat renouvele = service().renouveler(CONTRAT);
    assertEquals("CT-0001", renouvele.numero());
    assertEquals(CLIO, renouvele.vehicule());
    assertEquals(Zone.GRANDE_VILLE, renouvele.zone());
    assertEquals(GARANTIES, renouvele.garanties());
  }

  @Test
  void renouveler_ajoute_un_an_de_permis_et_commence_a_l_echeance() {
    Contrat renouvele = service().renouveler(CONTRAT);
    assertEquals(new Assure("Alice Martin", 3), renouvele.assure());
    assertEquals(LocalDate.of(2026, 3, 1), renouvele.dateEffet());
  }

  @Test
  void renouveler_tient_compte_des_sinistres_responsables_de_l_annee() {
    Contrat renouvele = service(sinistre(2025, 6, 10, TypeSinistre.ACCIDENT_RESPONSABLE)).renouveler(CONTRAT);
    assertEquals(112, renouvele.coefficient());
  }

  @Test
  void resilier_le_jour_de_l_echeance_ne_rembourse_rien() {
    assertEquals(Montant.ZERO, service().remboursement(CONTRAT, LocalDate.of(2026, 3, 1)));
  }

  @Test
  void une_resiliation_hors_de_la_periode_est_refusee() {
    assertThrows(IllegalArgumentException.class, () -> service().remboursement(CONTRAT, LocalDate.of(2025, 2, 28)));
    assertThrows(IllegalArgumentException.class, () -> service().remboursement(CONTRAT, LocalDate.of(2026, 3, 2)));
  }
}
