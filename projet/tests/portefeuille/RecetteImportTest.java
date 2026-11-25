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

class RecetteImportTest {

  /** L'import n'a besoin ni du tarif ni de l'échéance, et cette doublure refuse d'être appelée. */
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

  private static final String EN_TETE = "numero;nom;anneesDePermis;immatriculation;valeur;zone;garanties;coefficient;dateEffet";
  private static final String ALICE = "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE;90;2025-03-01";
  private static final String BRUNO = "CT-0002;Bruno Petit;1;EF-456-GH;9000;RURALE;RESPONSABILITE_CIVILE,VOL;95;2025-04-15";

  private final ServicePortefeuille portefeuille = new ServicePortefeuilleStandard(
      contrat -> { throw new UnsupportedOperationException(); }, new EcheanceInutile());

  private ResultatImport importer(String... lignes) {
    return portefeuille.importer(List.of(lignes));
  }

  private static List<String> numeros(ResultatImport resultat) {
    return resultat.contrats().stream().map(Contrat::numero).toList();
  }

  @Test
  void l_exemple_du_cahier_des_charges() {
    ResultatImport resultat = importer(EN_TETE, ALICE, BRUNO,
        "CT-0003;Chloé Diaz;10;IJ-789-KL;25000;URBAINE;VOL;100;2025-05-01",
        "",
        "CT-0004;David Morel;5;MN-012-OP;12000;BANLIEUE;RESPONSABILITE_CIVILE;100;2025-06-01",
        "CT-0005;Emma Roux;10;QR-345-ST;25000;URBAINE;RESPONSABILITE_CIVILE,VOL,BRIS_DE_GLACE,TOUS_RISQUES;100;2025-07-01");
    assertEquals(List.of("CT-0001", "CT-0002", "CT-0005"), numeros(resultat));
    assertEquals(List.of(4, 6), resultat.lignesRejetees());
  }

  @Test
  void une_ligne_devient_le_contrat_qu_elle_decrit() {
    Contrat attendu = new Contrat("CT-0001", new Assure("Alice Martin", 2), new Vehicule("AB-123-CD", new Montant(1_800_000)),
        Zone.GRANDE_VILLE, Set.of(Garantie.RESPONSABILITE_CIVILE, Garantie.VOL, Garantie.BRIS_DE_GLACE), 90, LocalDate.of(2025, 3, 1));
    assertEquals(List.of(attendu), importer(EN_TETE, ALICE).contrats());
  }

  @Test
  void l_en_tete_seul_ne_donne_aucun_contrat() {
    ResultatImport resultat = importer(EN_TETE);
    assertTrue(resultat.contrats().isEmpty());
    assertTrue(resultat.lignesRejetees().isEmpty());
  }

  @Test
  void une_ligne_sans_neuf_champs_est_rejetee() {
    ResultatImport resultat = importer(EN_TETE,
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE;90",
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE;90;2025-03-01;carte",
        BRUNO);
    assertEquals(List.of("CT-0002"), numeros(resultat));
    assertEquals(List.of(2, 3), resultat.lignesRejetees());
  }

  @Test
  void un_nombre_illisible_rejette_la_ligne() {
    ResultatImport resultat = importer(EN_TETE,
        "CT-0001;Alice Martin;deux;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE;90;2025-03-01",
        "CT-0001;Alice Martin;2;AB-123-CD;18 000;GRANDE_VILLE;RESPONSABILITE_CIVILE;90;2025-03-01",
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE;0,90;2025-03-01",
        BRUNO);
    assertEquals(List.of("CT-0002"), numeros(resultat));
    assertEquals(List.of(2, 3, 4), resultat.lignesRejetees());
  }

  @Test
  void une_date_une_zone_ou_une_garantie_illisible_rejette_la_ligne() {
    ResultatImport resultat = importer(EN_TETE,
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE;90;2025-02-30",
        "CT-0001;Alice Martin;2;AB-123-CD;18000;grande ville;RESPONSABILITE_CIVILE;90;2025-03-01",
        "CT-0001;Alice Martin;2;AB-123-CD;18000;GRANDE_VILLE;RESPONSABILITE_CIVILE,PANNE;90;2025-03-01",
        BRUNO);
    assertEquals(List.of("CT-0002"), numeros(resultat));
    assertEquals(List.of(2, 3, 4), resultat.lignesRejetees());
  }
}
