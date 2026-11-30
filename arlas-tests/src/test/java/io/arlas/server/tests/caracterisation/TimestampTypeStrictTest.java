/*
 * Licensed to Gisaïa under one or more contributor
 * license agreements. See the NOTICE.txt file distributed with
 * this work for additional information regarding copyright
 * ownership. Gisaïa licenses this file to you under
 * the Apache License, Version 2.0 (the "License"); you may
 * not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *    http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing,
 * software distributed under the License is distributed on an
 * "AS IS" BASIS, WITHOUT WARRANTIES OR CONDITIONS OF ANY
 * KIND, either express or implied.  See the License for the
 * specific language governing permissions and limitations
 * under the License.
 */

package io.arlas.server.tests.caracterisation;

import io.arlas.server.core.model.response.TimestampType;
import io.arlas.server.core.utils.TimestampTypeMapper;
import org.joda.time.format.DateTimeFormatter;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de caractérisation des variantes strict_* de {@link TimestampType}. Ils figent le comportement observé.
 */
public class TimestampTypeStrictTest {

    private static final long LE_2026_01_05 = 1767571200000L;

    private static long parse(TimestampType type, String value) {
        return type.dateTimeFormatter.withZoneUTC().parseDateTime(value).getMillis();
    }

    @Test
    public void chaque_variante_strict_partage_le_formateur_de_sa_variante_souple() {
        // Comportement actuel : strict_x n'est pas plus strict que x, c'est le même formateur Joda.
        for (TimestampType strict : TimestampType.values()) {
            if (strict.name().startsWith("strict_")) {
                TimestampType souple = TimestampType.valueOf(strict.name().substring("strict_".length()));
                assertSame(souple.dateTimeFormatter, strict.dateTimeFormatter, strict.name());
            }
        }
    }

    @Test
    public void strict_date_accepte_2026_1_5() {
        // Comportement actuel : en strict_date d'Elasticsearch, "2026-1-5" est refusé (deux chiffres requis).
        // Ici le mois et le jour sur un chiffre sont acceptés.
        assertEquals(LE_2026_01_05, parse(TimestampType.strict_date, "2026-1-5"));
        assertEquals(LE_2026_01_05, parse(TimestampType.strict_date, "2026-01-05"));
    }

    @Test
    public void strict_date_via_le_mapper_accepte_2026_1_5() throws Exception {
        assertEquals(LE_2026_01_05, TimestampTypeMapper.getTimestamp("2026-1-5", "strict_date"));
    }

    @Test
    public void strict_date_accepte_une_annee_sur_un_a_cinq_chiffres_et_un_signe() {
        // Comportement actuel : années tronquées ou allongées acceptées, en strict.
        assertEquals(-61346332800000L, parse(TimestampType.strict_date, "026-01-05"));
        assertEquals(-61346332800000L, parse(TimestampType.strict_date, "26-01-05"));
        assertEquals(317337091200000L, parse(TimestampType.strict_date, "12026-01-05"));
        assertEquals(LE_2026_01_05, parse(TimestampType.strict_date, "+2026-01-05"));
    }

    @Test
    public void strict_date_refuse_les_valeurs_hors_format_ou_hors_calendrier() {
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "2026-01-05T10:00:00"));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "20260105"));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, ""));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "2026-01-05 "));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "2026-01-05extra"));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "2026-13-01"));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_date, "2026-02-30"));
    }

    @Test
    public void strict_basic_week_date_refuse_une_date_calendaire() {
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_basic_week_date, "2026-01-05"));
        assertThrows(IllegalArgumentException.class, () -> parse(TimestampType.strict_basic_week_date, "20260105"));
    }

    @Test
    public void strict_basic_week_date_utilise_le_format_semaine_de_base() {
        // lundi de la semaine 2 de 2026 : 2026-01-05
        assertEquals(LE_2026_01_05, parse(TimestampType.strict_basic_week_date, "2026W021"));
    }

    @Test
    public void strict_date_optional_time_accepte_une_heure_et_une_date_compacte_ambigue() {
        assertEquals(LE_2026_01_05, parse(TimestampType.strict_date_optional_time, "2026-1-5"));
        assertEquals(1767607200000L, parse(TimestampType.strict_date_optional_time, "2026-01-05T10:00:00"));
        // Comportement actuel : "20260105" est lu comme l'année 20260105.
        assertEquals(639284993827200000L, parse(TimestampType.strict_date_optional_time, "20260105"));
    }

    @Test
    public void strict_date_optional_time_ne_sait_pas_formater() {
        // Comportement actuel : le formateur de date_optional_time est un parseur seul.
        assertThrows(UnsupportedOperationException.class,
                () -> TimestampType.strict_date_optional_time.dateTimeFormatter.withZoneUTC().print(0));
    }

    @Test
    public void strict_date_sait_formater() {
        DateTimeFormatter f = TimestampType.strict_date.dateTimeFormatter.withZoneUTC();
        assertEquals("1970-01-01", f.print(0));
    }

    @Test
    public void recherche_par_nom_est_sensible_a_la_casse_et_renvoie_UNKNOWN() {
        assertEquals(TimestampType.strict_date, TimestampType.getElasticsearchPatternName("strict_date"));
        assertEquals(TimestampType.UNKNOWN, TimestampType.getElasticsearchPatternName("STRICT_DATE"));
        assertEquals(TimestampType.UNKNOWN, TimestampType.getElasticsearchPatternName("nope"));
        assertEquals(TimestampType.UNKNOWN, TimestampType.getElasticsearchPatternName(null));
    }
}
