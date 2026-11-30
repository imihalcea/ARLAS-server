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
import io.arlas.server.core.utils.ParamsParser;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests de caractérisation de {@link ParamsParser#parseDate}. Ils figent le comportement observé.
 */
public class ParamsParserParseDateTest {

    private static final String FORMAT = "YYYY-MM-dd";
    private static final String WEEK_FORMAT = "xxxx-'W'ww";

    @Test
    public void now_est_renvoye_tel_quel() throws Exception {
        assertEquals("now", ParamsParser.parseDate("now", FORMAT));
        assertEquals("now", ParamsParser.parseDate("now", WEEK_FORMAT));
        assertEquals("now", ParamsParser.parseDate("now", FORMAT, false));
    }

    @Test
    public void now_moins_un_jour_est_rejete_avec_un_format() {
        // Comportement actuel : la documentation de la méthode indique que "now" suivi d'une opération
        // (+1h, /M, -2y) est accepté, mais seule la valeur exacte "now" est exemptée du parsing.
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> ParamsParser.parseDate("now-1d", FORMAT));
        assertTrue(e.getMessage().startsWith("now-1d doesn't match the date format 'YYYY-MM-dd'. Reason : "));
    }

    @Test
    public void now_moins_un_jour_passe_sans_conversion_en_millisecondes() throws Exception {
        // Comportement actuel : sans conversion, le parsing est sauté et la valeur est renvoyée telle quelle.
        assertEquals("now-1d", ParamsParser.parseDate("now-1d", FORMAT, false));
    }

    @Test
    public void now_avec_double_barre_est_rejete_avec_un_format() {
        // Comportement actuel : "now||+1d" n'est pas exempté non plus, "now" est alors parsé avec le format client.
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("now||+1d", FORMAT));
    }

    @Test
    public void date_client_convertie_en_millisecondes() throws Exception {
        assertEquals("1735516800000", ParamsParser.parseDate("2024-12-30", FORMAT));
    }

    @Test
    public void date_client_sans_conversion_est_inchangee() throws Exception {
        assertEquals("2024-12-30", ParamsParser.parseDate("2024-12-30", FORMAT, false));
    }

    @Test
    public void date_suivie_d_une_operation_conserve_l_operation() throws Exception {
        assertEquals("1735516800000||+1d", ParamsParser.parseDate("2024-12-30||+1d", FORMAT));
    }

    @Test
    public void date_suivie_d_une_operation_sans_conversion_duplique_l_operation() throws Exception {
        // Comportement actuel : avec convertToMillis=false, l'opération est ajoutée une seconde fois
        // à la valeur d'origine qui la contient déjà. Ressemble à un bug.
        assertEquals("2024-12-30||+1d||+1d", ParamsParser.parseDate("2024-12-30||+1d", FORMAT, false));
        assertEquals("2026-W01||/d||/d", ParamsParser.parseDate("2026-W01||/d", WEEK_FORMAT, false));
    }

    @Test
    public void plus_d_une_operation_est_rejete() {
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> ParamsParser.parseDate("2024-12-30||+1d||+1d", FORMAT));
        assertEquals("Invalid date math expression", e.getMessage());
    }

    @Test
    public void operation_vide_est_rejetee() {
        // Comportement actuel : "2024-12-30||" donne un seul élément après split, mais contient "||",
        // l'erreur est donc levée avec le message sur l'expression de calcul de date.
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> ParamsParser.parseDate("2024-12-30||", FORMAT));
        assertEquals("Invalid date math expression", e.getMessage());
    }

    @Test
    public void horodatage_en_millisecondes_est_rejete_avec_un_format() {
        // Comportement actuel : la documentation de la méthode indique qu'un horodatage en millisecondes
        // est accepté, mais il est parsé avec le format client et rejeté.
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> ParamsParser.parseDate("1735516800000", FORMAT));
        assertTrue(e.getMessage().startsWith("1735516800000 doesn't match the date format 'YYYY-MM-dd'. Reason : "));
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("1735516800000||+1d", FORMAT));
    }

    @Test
    public void horodatage_en_millisecondes_sans_conversion_est_inchange() throws Exception {
        assertEquals("1735516800000", ParamsParser.parseDate("1735516800000", FORMAT, false));
        // Comportement actuel : même duplication de l'opération que pour une date.
        assertEquals("1735516800000||+1d||+1d", ParamsParser.parseDate("1735516800000||+1d", FORMAT, false));
    }

    @Test
    public void format_ordinaire_est_une_syntaxe_joda_et_non_un_nom_elasticsearch() {
        // Comportement actuel : un nom de format Elasticsearch comme epoch_millis est interprété comme un motif Joda.
        InvalidParameterException e = assertThrows(InvalidParameterException.class,
                () -> ParamsParser.parseDate("1735516800000", "epoch_millis"));
        assertTrue(e.getMessage().contains("Illegal pattern component: p"));
    }

    @Test
    public void semaine_iso_du_2026_W01() throws Exception {
        // lundi 2025-12-29 00:00:00 UTC
        assertEquals("1766966400000", ParamsParser.parseDate("2026-W01", WEEK_FORMAT));
        assertEquals("1766966400000||/d", ParamsParser.parseDate("2026-W01||/d", WEEK_FORMAT));
    }

    @Test
    public void format_absent_renvoie_la_valeur_sans_controle() throws Exception {
        assertEquals("2024-12-30", ParamsParser.parseDate("2024-12-30", ""));
        assertEquals("foo", ParamsParser.parseDate("foo", ""));
        assertEquals("foo", ParamsParser.parseDate("foo", null));
        assertNull(ParamsParser.parseDate(null, null));
    }

    @Test
    public void valeur_nulle_avec_format_leve_une_NullPointerException() {
        // Comportement actuel : exception non métier (pas une ArlasException) pour une valeur nulle.
        assertThrows(NullPointerException.class, () -> ParamsParser.parseDate(null, FORMAT));
    }

    @Test
    public void valeur_non_conforme_est_rejetee() {
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("foo", FORMAT));
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("2024-12-30 ", FORMAT));
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("2024-12-30T10:00:00Z", FORMAT));
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("2024-12-30", "YYYY-MM-dd'T'HH"));
    }

    @Test
    public void format_contenant_double_barre_est_rejete_au_parsing() {
        assertThrows(InvalidParameterException.class, () -> ParamsParser.parseDate("2024-12-30", "dd||MM"));
    }
}
