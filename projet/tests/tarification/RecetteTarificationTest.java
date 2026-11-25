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

class RecetteTarificationTest {

  private final Tarificateur tarificateur = new TarificateurStandard();

  private static Contrat contrat(int valeurEnCentimes, Set<Garantie> garanties, Zone zone, int anneesDePermis, int coefficient) {
    return new Contrat("CT-0001", new Assure("Alice Martin", anneesDePermis),
        new Vehicule("AB-123-CD", new Montant(valeurEnCentimes)), zone, garanties, coefficient, LocalDate.of(2025, 3, 1));
  }

  private Montant prime(int valeurEnCentimes, Set<Garantie> garanties, Zone zone, int anneesDePermis, int coefficient) {
    return tarificateur.primeAnnuelle(contrat(valeurEnCentimes, garanties, zone, anneesDePermis, coefficient));
  }

  private static final Set<Garantie> RC = Set.of(Garantie.RESPONSABILITE_CIVILE);

  @Test
  void la_responsabilite_civile_seule_coute_300_euros() {
    assertEquals(new Montant(30_000), prime(1_800_000, RC, Zone.URBAINE, 10, 100));
  }

  @Test
  void le_vol_coute_1_pour_cent_de_la_valeur() {
    assertEquals(new Montant(48_000), prime(1_800_000, Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL), Zone.URBAINE, 10, 100));
  }

  @Test
  void le_tous_risques_coute_3_pour_cent_de_la_valeur() {
    assertEquals(new Montant(105_000), prime(2_500_000, Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.TOUS_RISQUES), Zone.URBAINE, 10, 100));
  }

  @Test
  void le_bris_de_glace_coute_60_euros() {
    assertEquals(new Montant(36_000), prime(1_800_000, Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.BRIS_DE_GLACE), Zone.URBAINE, 10, 100));
  }

  @Test
  void la_zone_change_la_prime() {
    assertEquals(new Montant(25_500), prime(1_800_000, RC, Zone.RURALE, 10, 100));
    assertEquals(new Montant(39_000), prime(1_800_000, RC, Zone.GRANDE_VILLE, 10, 100));
  }

  @Test
  void moins_de_3_ans_de_permis_coutent_50_pour_cent_de_plus() {
    assertEquals(new Montant(45_000), prime(1_800_000, RC, Zone.URBAINE, 0, 100));
    assertEquals(new Montant(45_000), prime(1_800_000, RC, Zone.URBAINE, 2, 100));
    assertEquals(new Montant(30_000), prime(1_800_000, RC, Zone.URBAINE, 3, 100));
  }

  @Test
  void l_exemple_du_contrat_rural_du_cahier_des_charges() {
    assertEquals(new Montant(47_238), prime(900_000, Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL), Zone.RURALE, 1, 95));
  }
}
