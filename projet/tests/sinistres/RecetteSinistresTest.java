package fr.poa.assurauto.sinistres;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.time.LocalDate;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;

import fr.poa.assurauto.socle.Assure;
import fr.poa.assurauto.socle.Contrat;
import fr.poa.assurauto.socle.Garantie;
import fr.poa.assurauto.socle.Montant;
import fr.poa.assurauto.socle.Vehicule;
import fr.poa.assurauto.socle.Zone;

class RecetteSinistresTest {

  private static final LocalDate PREMIER_MARS = LocalDate.of(2025, 3, 1);
  private static final LocalDate DIX_JUIN = LocalDate.of(2025, 6, 10);

  private final ServiceSinistres service = new ServiceSinistresStandard();

  private static Contrat contrat(String numero, Set<Garantie> garanties, LocalDate dateEffet) {
    return new Contrat(numero, new Assure("Alice Martin", 2), new Vehicule("AB-123-CD", new Montant(1_800_000)),
        Zone.GRANDE_VILLE, garanties, 90, dateEffet);
  }

  private static final Contrat TOUT_COMPRIS = contrat("CT-0001",
      Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL, Garantie.BRIS_DE_GLACE, Garantie.TOUS_RISQUES), PREMIER_MARS);
  private static final Contrat RC_SEULE = contrat("CT-0002", Set.of(Garantie.RESPONSABILITE_CIVILE), PREMIER_MARS);

  private static Sinistre sinistre(LocalDate date, TypeSinistre type, int dommagesEnCentimes) {
    return new Sinistre(date, type, new Montant(dommagesEnCentimes));
  }

  private Montant indemnisation(Contrat contrat, TypeSinistre type, int dommagesEnCentimes) {
    return service.indemnisation(contrat, sinistre(DIX_JUIN, type, dommagesEnCentimes));
  }

  @Test
  void un_petit_accident_responsable_a_une_franchise_de_300_euros() {
    assertEquals(new Montant(210_000), indemnisation(TOUT_COMPRIS, TypeSinistre.ACCIDENT_RESPONSABLE, 240_000));
    assertEquals(new Montant(270_000), indemnisation(TOUT_COMPRIS, TypeSinistre.ACCIDENT_RESPONSABLE, 300_000));
  }

  @Test
  void un_accident_responsable_demande_le_tous_risques() {
    assertEquals(Montant.ZERO, indemnisation(RC_SEULE, TypeSinistre.ACCIDENT_RESPONSABLE, 240_000));
  }

  @Test
  void un_accident_non_responsable_est_rembourse_sans_franchise_ni_garantie() {
    assertEquals(new Montant(500_000), indemnisation(RC_SEULE, TypeSinistre.ACCIDENT_NON_RESPONSABLE, 500_000));
  }

  @Test
  void les_dommages_sont_plafonnes_a_la_valeur_du_vehicule() {
    assertEquals(new Montant(1_800_000), indemnisation(RC_SEULE, TypeSinistre.ACCIDENT_NON_RESPONSABLE, 2_500_000));
    assertEquals(new Montant(1_775_000), indemnisation(TOUT_COMPRIS, TypeSinistre.VOL, 2_500_000));
  }

  @Test
  void un_vol_est_rembourse_apres_une_franchise_de_250_euros() {
    assertEquals(new Montant(275_000), indemnisation(TOUT_COMPRIS, TypeSinistre.VOL, 300_000));
    assertEquals(Montant.ZERO, indemnisation(RC_SEULE, TypeSinistre.VOL, 300_000));
  }

  @Test
  void un_bris_de_glace_est_rembourse_apres_une_franchise_de_50_euros() {
    assertEquals(new Montant(25_000), indemnisation(TOUT_COMPRIS, TypeSinistre.BRIS_DE_GLACE, 30_000));
    assertEquals(Montant.ZERO, indemnisation(RC_SEULE, TypeSinistre.BRIS_DE_GLACE, 30_000));
  }

  @Test
  void les_sinistres_declares_restent_dans_l_ordre() {
    Sinistre vol = sinistre(DIX_JUIN, TypeSinistre.VOL, 300_000);
    Sinistre bris = sinistre(LocalDate.of(2025, 4, 2), TypeSinistre.BRIS_DE_GLACE, 30_000);
    service.declarer(TOUT_COMPRIS, vol);
    service.declarer(TOUT_COMPRIS, bris);
    assertEquals(List.of(vol, bris), service.sinistresDeclares("CT-0001"));
    assertTrue(service.sinistresDeclares("CT-0002").isEmpty());
  }

  @Test
  void un_sinistre_hors_periode_est_refuse_et_n_est_pas_enregistre() {
    assertThrows(SinistreHorsPeriodeException.class,
        () -> service.declarer(TOUT_COMPRIS, sinistre(LocalDate.of(2025, 2, 28), TypeSinistre.VOL, 300_000)));
    assertThrows(SinistreHorsPeriodeException.class,
        () -> service.declarer(TOUT_COMPRIS, sinistre(LocalDate.of(2026, 3, 1), TypeSinistre.VOL, 300_000)));
    assertTrue(service.sinistresDeclares("CT-0001").isEmpty());
  }

  @Test
  void seuls_les_accidents_responsables_sont_comptes() {
    service.declarer(TOUT_COMPRIS, sinistre(DIX_JUIN, TypeSinistre.ACCIDENT_RESPONSABLE, 240_000));
    service.declarer(TOUT_COMPRIS, sinistre(DIX_JUIN, TypeSinistre.ACCIDENT_NON_RESPONSABLE, 240_000));
    service.declarer(TOUT_COMPRIS, sinistre(DIX_JUIN, TypeSinistre.VOL, 300_000));
    service.declarer(TOUT_COMPRIS, sinistre(LocalDate.of(2025, 9, 1), TypeSinistre.ACCIDENT_RESPONSABLE, 100_000));
    assertEquals(2, service.nombreSinistresResponsables(TOUT_COMPRIS));
    assertEquals(0, service.nombreSinistresResponsables(RC_SEULE));
  }
}
