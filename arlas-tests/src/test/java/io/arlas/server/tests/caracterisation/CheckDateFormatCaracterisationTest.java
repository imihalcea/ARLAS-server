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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * Tests de caractérisation de CheckParams.checkDateFormat : formats acceptés et rejetés aujourd'hui,
 * avec les lettres de motif de Joda-Time.
 */
public class CheckDateFormatCaracterisationTest {

    @Test
    public void formatAbsentAccepte() {
        assertDoesNotThrow(() -> CheckParams.checkDateFormat(null));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat(""));
    }

    @Test
    public void formatUsuelAccepte() {
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("yyyy-MM-dd'T'HH:mm:ss"));
    }

    @Test
    public void deuxBarresInterditesDansUnFormat() {
        assertThrows(NotAllowedException.class, () -> CheckParams.checkDateFormat("yyyy||MM"));
    }

    @Test
    public void lettreInconnueDeJodaRejetee() {
        assertThrows(InvalidParameterException.class, () -> CheckParams.checkDateFormat("yyyy-MM-dd q"));
    }

    @Test
    public void formatsClientsAcceptes() {
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("YYYY-MM-dd"));
        assertDoesNotThrow(() -> CheckParams.checkDateFormat("xxxx-'W'ww"));
    }
}
