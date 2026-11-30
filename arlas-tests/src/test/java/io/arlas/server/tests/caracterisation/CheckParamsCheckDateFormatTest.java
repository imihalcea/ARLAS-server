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

import io.arlas.commons.exceptions.InvalidParameterException;
import io.arlas.commons.exceptions.NotAllowedException;
import io.arlas.server.core.utils.CheckParams;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de caractérisation de {@link CheckParams#checkDateFormat}. Ils figent le comportement observé.
 */
public class CheckParamsCheckDateFormatTest {

    @Test
    public void format_absent_ou_vide_est_accepte() {
        assertDoesNotThrow(() -> CheckParams.checkDateFormat(null));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat(""));
    }

    @Test
    public void formats_clients_valides() {
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("YYYY-MM-dd"));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("xxxx-'W'ww"));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("dd/MM/yyyy"));
    }

    @Test
    public void double_barre_est_refusee() {
        NotAllowedException e = assertThrows(NotAllowedException.class, () -> CheckParams.checkDateFormat("a||b"));
        assertEquals("'||' are not allowed for date formats", e.getMessage());
        assertThrows(NotAllowedException.class, () -> CheckParams.checkDateFormat("yyyy||"));
    }

    @Test
    public void motif_inconnu_est_refuse() {
        InvalidParameterException e = assertThrows(InvalidParameterException.class, () -> CheckParams.checkDateFormat("Q"));
        assertEquals("Invalid date format 'Q'. Reason : Illegal pattern component: Q", e.getMessage());
        assertThrows(InvalidParameterException.class, () -> CheckParams.checkDateFormat("abc"));
    }

    @Test
    public void noms_de_formats_elasticsearch_sont_refuses() {
        // Comportement actuel : checkDateFormat n'accepte que la syntaxe Joda, pas les noms Elasticsearch,
        // alors que TimestampType les connaît.
        assertThrows(InvalidParameterException.class, () -> CheckParams.checkDateFormat("epoch_millis"));
        assertThrows(InvalidParameterException.class, () -> CheckParams.checkDateFormat("strict_date"));
    }

    @Test
    public void apostrophe_seule_leve_une_exception_non_metier() {
        // Comportement actuel : UnsupportedOperationException (non interceptée) au lieu d'une InvalidParameterException.
        assertThrows(UnsupportedOperationException.class, () -> CheckParams.checkDateFormat("'"));
    }

    @Test
    public void formats_douteux_acceptes() {
        // Comportement actuel : un littéral non fermé est accepté.
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("yyyy-MM-dd'T"));
        // Comportement actuel : un format fait d'espaces uniquement est accepté (littéral).
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("  "));
        // Comportement actuel : minutes (mm) à la place des mois et jour de l'année (DD) sont acceptés.
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("YYYY-mm-DD"));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("y y"));
    }
}
