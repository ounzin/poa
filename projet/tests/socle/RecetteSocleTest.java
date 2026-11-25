package fr.poa.assurauto.socle;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.Set;

import org.junit.jupiter.api.Test;

class RecetteSocleTest {

  private static final Assure ALICE = new Assure("Alice Martin", 2);
  private static final Vehicule CLIO = new Vehicule("AB-123-CD", new Montant(1_800_000));
  private static final LocalDate PREMIER_MARS = LocalDate.of(2025, 3, 1);

  private static Contrat contrat(Set<Garantie> garanties, int coefficient) {
    return new Contrat("CT-0001", ALICE, CLIO, Zone.GRANDE_VILLE, garanties, coefficient, PREMIER_MARS);
  }

  private static Contrat contrat() {
    return contrat(Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL), 90);
  }

  @Test
  void un_montant_negatif_est_refuse() {
    assertThrows(IllegalArgumentException.class, () -> new Montant(-1));
    assertEquals(0, Montant.ZERO.centimes());
  }

  @Test
  void plus_additionne_deux_montants() {
    assertEquals(new Montant(42_500), new Montant(15_000).plus(new Montant(27_500)));
    assertThrows(NullPointerException.class, () -> Montant.ZERO.plus(null));
  }

  @Test
  void pourcentage_garde_le_centime_inferieur() {
    assertEquals(new Montant(699), new Montant(999).pourcentage(70));
    assertEquals(new Montant(94_770), new Montant(105_300).pourcentage(90));
    assertEquals(new Montant(150), new Montant(100).pourcentage(150));
    assertEquals(Montant.ZERO, new Montant(99).pourcentage(1));
  }

  @Test
  void un_assure_invalide_est_refuse() {
    assertThrows(IllegalArgumentException.class, () -> new Assure(" ", 2));
    assertThrows(IllegalArgumentException.class, () -> new Assure("Alice Martin", -1));
    assertThrows(NullPointerException.class, () -> new Assure(null, 2));
    assertEquals(0, new Assure("Alice Martin", 0).anneesDePermis());
  }

  @Test
  void un_vehicule_invalide_est_refuse() {
    assertThrows(IllegalArgumentException.class, () -> new Vehicule(" ", new Montant(1_800_000)));
    assertThrows(IllegalArgumentException.class, () -> new Vehicule("AB-123-CD", Montant.ZERO));
    assertThrows(NullPointerException.class, () -> new Vehicule("AB-123-CD", null));
  }

  @Test
  void la_responsabilite_civile_est_obligatoire() {
    assertThrows(IllegalArgumentException.class, () -> contrat(Set.of(Garantie.VOL), 90));
    assertThrows(IllegalArgumentException.class, () -> contrat(Set.of(), 90));
  }

  @Test
  void le_coefficient_reste_entre_50_et_350() {
    assertThrows(IllegalArgumentException.class, () -> contrat(Set.of(Garantie.RESPONSABILITE_CIVILE), 49));
    assertThrows(IllegalArgumentException.class, () -> contrat(Set.of(Garantie.RESPONSABILITE_CIVILE), 351));
    assertEquals(50, contrat(Set.of(Garantie.RESPONSABILITE_CIVILE), 50).coefficient());
    assertEquals(350, contrat(Set.of(Garantie.RESPONSABILITE_CIVILE), 350).coefficient());
  }

  @Test
  void l_echeance_tombe_un_an_apres_la_date_d_effet() {
    assertEquals(LocalDate.of(2026, 3, 1), contrat().dateEcheance());
  }

  @Test
  void couvre_dit_si_le_contrat_comprend_la_garantie() {
    assertTrue(contrat().couvre(Garantie.VOL));
    assertFalse(contrat().couvre(Garantie.TOUS_RISQUES));
  }

  @Test
  void la_periode_va_de_la_date_d_effet_a_la_veille_de_l_echeance() {
    Contrat contrat = contrat();
    assertTrue(contrat.estEnVigueurLe(LocalDate.of(2025, 3, 1)));
    assertTrue(contrat.estEnVigueurLe(LocalDate.of(2026, 2, 28)));
    assertFalse(contrat.estEnVigueurLe(LocalDate.of(2026, 3, 1)));
    assertFalse(contrat.estEnVigueurLe(LocalDate.of(2025, 2, 28)));
  }
}
