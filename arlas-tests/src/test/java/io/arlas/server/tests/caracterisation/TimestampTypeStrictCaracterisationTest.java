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
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;

/**
 * Tests de caractérisation des variantes strict_* de TimestampType : chacune reprend le formateur
 * de sa variante non stricte. Pour Elasticsearch, strict_ impose 4, 2 et 2 chiffres ; pas ici.
 */
public class TimestampTypeStrictCaracterisationTest {

    @Test
    public void chaqueVarianteStricteReprendLeFormateurNonStrict() {
        List<TimestampType> stricts = Arrays.stream(TimestampType.values())
                .filter(t -> t.name().startsWith("strict_"))
                .collect(Collectors.toList());
        assertEquals(33, stricts.size());
        for (TimestampType strict : stricts) {
            TimestampType nonStrict = TimestampType.valueOf(strict.name().substring("strict_".length()));
            assertSame(nonStrict.dateTimeFormatter, strict.dateTimeFormatter, strict.name());
        }
    }

    // Comportement actuel : strict_date accepte un mois et un jour à un chiffre.
    @Test
    public void strictDateAccepteMoisEtJourAUnChiffre() {
        assertEquals(1767571200000L,
                TimestampType.strict_date.dateTimeFormatter.withZoneUTC().parseDateTime("2026-1-5").getMillis());
    }

    // Comportement actuel : une année à deux chiffres est lue comme l'an 26.
    @Test
    public void strictDateLitUneAnneeADeuxChiffresCommeLAn26() {
        assertEquals(26,
                TimestampType.strict_date.dateTimeFormatter.withZoneUTC().parseDateTime("26-01-05").getYear());
    }
}
