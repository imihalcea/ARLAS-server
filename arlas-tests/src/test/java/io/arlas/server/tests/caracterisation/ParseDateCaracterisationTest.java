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

import io.arlas.commons.exceptions.ArlasException;
import io.arlas.commons.exceptions.InvalidParameterException;
import io.arlas.server.core.utils.ParamsParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de caractérisation de ParamsParser.parseDate : ils figent le comportement actuel,
 * y compris ce qui contredit le commentaire de la méthode. Aucune correction ici.
 */
public class ParseDateCaracterisationTest {

    // 2026-01-05T00:00:00Z
    private static final String LUNDI_5_JANVIER_2026 = "1767571200000";

    @Test
    public void dateAuFormatConvertieEnMillisecondes() throws ArlasException {
        assertEquals(LUNDI_5_JANVIER_2026, ParamsParser.parseDate("2026-01-05", "yyyy-MM-dd"));
    }

    @Test
    public void nowRenduTelQuel() throws ArlasException {
        assertEquals("now", ParamsParser.parseDate("now", "yyyy-MM-dd"));
    }

    // Comportement actuel, contraire au commentaire de parseDate (« now followed by a date operation »).
    @Test
    public void nowMoinsUnJourRejeteAvecUnFormat() {
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("now-1d", "yyyy-MM-dd"));
    }

    @Test
    public void operationDeDateConserveeApresLesDeuxBarres() throws ArlasException {
        assertEquals(LUNDI_5_JANVIER_2026 + "||+1d", ParamsParser.parseDate("2026-01-05||+1d", "yyyy-MM-dd"));
    }

    @Test
    public void troisPartiesSepareesParDeuxBarresRejetees() {
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("2026-01-05||+1d||+1d", "yyyy-MM-dd"));
    }

    // Comportement actuel, contraire au commentaire de parseDate (« a timestamp in millisecond OR a date in a custom format »).
    @Test
    public void horodatageEnMillisecondesRejeteAvecUnFormat() {
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate(LUNDI_5_JANVIER_2026, "yyyy-MM-dd"));
    }

    @Test
    public void sansFormatValeurRendueTelleQuelle() throws ArlasException {
        assertEquals("now-1d", ParamsParser.parseDate("now-1d", null));
        assertEquals("05/01/2026", ParamsParser.parseDate("05/01/2026", ""));
    }

    @Test
    public void sansConversionValeurRendueTelleQuelle() throws ArlasException {
        assertEquals("2026-01-05", ParamsParser.parseDate("2026-01-05", "yyyy-MM-dd", false));
    }

    // Format client : YYYY est l'année de l'ère pour Joda-Time (en java.time, l'année de semaine).
    @Test
    public void formatClientAnneeEnMajuscules() throws ArlasException {
        // 2024-12-30T00:00:00Z
        assertEquals("1735516800000", ParamsParser.parseDate("2024-12-30", "YYYY-MM-dd"));
    }

    // Format client : x est l'année de semaine pour Joda-Time (en java.time, le décalage horaire).
    @Test
    public void formatClientSemaineIso() throws ArlasException {
        // 2026-W01 commence le lundi 29 décembre 2025, 2025-12-29T00:00:00Z
        assertEquals("1766966400000", ParamsParser.parseDate("2026-W01", "xxxx-'W'ww"));
    }
}
