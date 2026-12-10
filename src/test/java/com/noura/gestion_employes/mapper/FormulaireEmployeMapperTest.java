package com.noura.gestion_employes.mapper;

import com.noura.gestion_employes.model.Enfant;
import com.noura.gestion_employes.model.Experience;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FormulaireEmployeMapperTest {

    @Test
    void versEnfants_ignoreLesLignesVidesEtConvertitLesValeurs() {
        List<Enfant> enfants = FormulaireEmployeMapper.versEnfants(
                List.of("Sami", "", "Lina"),
                List.of("2015-03-10", "", ""),
                List.of("Primaire", "", "Collège"),
                List.of("1", "", "2"),
                List.of("", "", ""),
                List.of("true", "false", "false"),
                List.of("false", "false", "true"),
                List.of("false", "false", "false"));

        assertEquals(2, enfants.size());
        Enfant sami = enfants.get(0);
        assertEquals("Sami", sami.getNomEnf());
        assertEquals(LocalDate.of(2015, 3, 10), sami.getDatNais());
        assertEquals(1, sami.getRang());
        assertTrue(sami.getEnducap());
        assertFalse(sami.getPriseCharge());

        Enfant lina = enfants.get(1);
        assertNull(lina.getDatNais());
        assertTrue(lina.getPriseCharge());
    }

    @Test
    void versEnfants_listeNulle_retourneListeVide() {
        assertTrue(FormulaireEmployeMapper.versEnfants(null, null, null, null, null, null, null, null).isEmpty());
    }

    @Test
    void versExperiences_ignoreLesPostesVides() {
        List<Experience> experiences = FormulaireEmployeMapper.versExperiences(
                List.of("Technicien", " "),
                List.of("Tunis", ""),
                List.of("2019-01-01", ""),
                List.of("2021-06-30", ""));

        assertEquals(1, experiences.size());
        assertEquals("Technicien", experiences.get(0).getPoste());
        assertEquals(LocalDate.of(2021, 6, 30), experiences.get(0).getDateFin());
    }
}
