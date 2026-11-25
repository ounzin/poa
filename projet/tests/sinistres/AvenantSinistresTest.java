package fr.poa.assurauto.sinistres;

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

class AvenantSinistresTest {

  private static final Contrat TOUT_COMPRIS = new Contrat("CT-0001", new Assure("Alice Martin", 2),
      new Vehicule("AB-123-CD", new Montant(1_800_000)), Zone.GRANDE_VILLE,
      Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL, Garantie.BRIS_DE_GLACE, Garantie.TOUS_RISQUES), 90,
      LocalDate.of(2025, 3, 1));

  private final ServiceSinistres service = new ServiceSinistresStandard();

  private Montant indemnisation(LocalDate date, TypeSinistre type, int dommagesEnCentimes) {
    return service.indemnisation(TOUT_COMPRIS, new Sinistre(date, type, new Montant(dommagesEnCentimes)));
  }

  private Montant accident(int dommagesEnCentimes) {
    return indemnisation(LocalDate.of(2025, 6, 10), TypeSinistre.ACCIDENT_RESPONSABLE, dommagesEnCentimes);
  }

  @Test
  void la_franchise_d_un_accident_responsable_vaut_10_pour_cent_des_dommages() {
    assertEquals(new Montant(540_000), accident(600_000));
  }

  @Test
  void la_franchise_ne_depasse_pas_1000_euros() {
    assertEquals(new Montant(1_100_000), accident(1_200_000));
  }

  @Test
  void la_franchise_se_calcule_sur_les_dommages_plafonnes() {
    assertEquals(new Montant(1_700_000), accident(2_500_000));
  }

  @Test
  void un_vol_des_30_premiers_jours_n_est_pas_indemnise() {
    assertEquals(Montant.ZERO, indemnisation(LocalDate.of(2025, 3, 1), TypeSinistre.VOL, 300_000));
    assertEquals(Montant.ZERO, indemnisation(LocalDate.of(2025, 3, 30), TypeSinistre.VOL, 300_000));
    assertEquals(new Montant(275_000), indemnisation(LocalDate.of(2025, 3, 31), TypeSinistre.VOL, 300_000));
  }
}
