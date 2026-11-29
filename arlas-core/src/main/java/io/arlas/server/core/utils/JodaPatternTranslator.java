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

package io.arlas.server.core.utils;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeFormatterBuilder;
import java.time.format.ResolverStyle;
import java.time.format.SignStyle;
import java.time.format.TextStyle;
import java.time.temporal.ChronoField;
import java.time.temporal.IsoFields;
import java.time.temporal.TemporalField;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Traduit un motif de date à la syntaxe Joda-Time (paramètre public `dateformat`) en
 * DateTimeFormatter java.time de même sens : Y reste l'année de l'ère, x l'année de semaine ISO,
 * w la semaine ISO. Les champs absents prennent les valeurs par défaut de Joda-Time
 * (1970-01-01T00:00:00Z, lundi pour un motif de semaine). Une lettre que Joda-Time ne connaît pas,
 * ou que java.time ne sait pas rendre (C, siècle de l'ère), lève IllegalArgumentException.
 * Limite connue : un motif qui mêle les champs de semaine (x, w) aux champs du calendrier
 * (y, M, d) est refusé, alors que Joda-Time le lit.
 */
public final class JodaPatternTranslator {

    private static final String JODA_LETTERS = "GCYxweEyDMdaKhHkmsSzZ";

    private JodaPatternTranslator() {
    }

    /** Lit `value` selon le motif Joda-Time `pattern`, en UTC sauf décalage lu, et rend des millisecondes. */
    public static long parseMillis(String pattern, String value) {
        try {
            return Instant.from(toFormatter(pattern).parse(value)).toEpochMilli();
        } catch (ArithmeticException e) {
            throw new IllegalArgumentException("Date out of range: " + value, e);
        }
    }

    public static DateTimeFormatter toFormatter(String pattern) {
        List<String> tokens = tokenize(pattern);
        DateTimeFormatterBuilder builder = new DateTimeFormatterBuilder().parseCaseInsensitive();
        boolean weekBased = false, hasWeekYear = false, hasWeek = false, hasYear = false, hasEra = false, hasYearOfEra = false;
        boolean hasMonth = false, hasDay = false, hasDayOfYear = false, hasDayOfWeek = false;
        boolean hasHour = false, hasHalfDay = false, hasHalfDayHour = false;
        boolean hasMinute = false, hasSecond = false, hasFraction = false;

        for (int i = 0; i < tokens.size(); i++) {
            String token = tokens.get(i);
            char c = token.charAt(0);
            int len = token.length();
            boolean nextIsNumeric = i + 1 < tokens.size() && isNumeric(tokens.get(i + 1));
            if (c == '\'') {
                builder.appendLiteral(token.substring(1));
                continue;
            }
            if (!isAsciiLetter(c)) {
                builder.appendLiteral(token);
                continue;
            }
            if (JODA_LETTERS.indexOf(c) < 0) {
                throw new IllegalArgumentException("Illegal pattern component: " + token);
            }
            switch (c) {
                case 'G':
                    builder.appendText(ChronoField.ERA, TextStyle.SHORT);
                    hasEra = true;
                    break;
                case 'C':
                    throw new IllegalArgumentException("Pattern component without java.time equivalent: " + token);
                case 'Y':
                    appendYear(builder, ChronoField.YEAR_OF_ERA, len, nextIsNumeric);
                    hasYearOfEra = true;
                    break;
                case 'y':
                    appendYear(builder, ChronoField.YEAR, len, nextIsNumeric);
                    hasYear = true;
                    break;
                case 'x':
                    appendYear(builder, IsoFields.WEEK_BASED_YEAR, len, nextIsNumeric);
                    weekBased = true;
                    hasWeekYear = true;
                    break;
                case 'w':
                    appendNumber(builder, IsoFields.WEEK_OF_WEEK_BASED_YEAR, len, 2, nextIsNumeric);
                    weekBased = true;
                    hasWeek = true;
                    break;
                case 'e':
                    appendNumber(builder, ChronoField.DAY_OF_WEEK, len, 1, nextIsNumeric);
                    hasDayOfWeek = true;
                    break;
                case 'E':
                    builder.appendText(ChronoField.DAY_OF_WEEK, len >= 4 ? TextStyle.FULL : TextStyle.SHORT);
                    hasDayOfWeek = true;
                    break;
                case 'D':
                    appendNumber(builder, ChronoField.DAY_OF_YEAR, len, 3, nextIsNumeric);
                    hasDayOfYear = true;
                    break;
                case 'M':
                    if (len >= 3) {
                        builder.appendText(ChronoField.MONTH_OF_YEAR, len >= 4 ? TextStyle.FULL : TextStyle.SHORT);
                    } else {
                        appendNumber(builder, ChronoField.MONTH_OF_YEAR, len, 2, nextIsNumeric);
                    }
                    hasMonth = true;
                    break;
                case 'd':
                    appendNumber(builder, ChronoField.DAY_OF_MONTH, len, 2, nextIsNumeric);
                    hasDay = true;
                    break;
                case 'a':
                    builder.appendText(ChronoField.AMPM_OF_DAY, TextStyle.SHORT);
                    hasHalfDay = true;
                    break;
                case 'K':
                    appendNumber(builder, ChronoField.HOUR_OF_AMPM, len, 2, nextIsNumeric);
                    hasHalfDayHour = true;
                    break;
                case 'h':
                    appendNumber(builder, ChronoField.CLOCK_HOUR_OF_AMPM, len, 2, nextIsNumeric);
                    hasHalfDayHour = true;
                    break;
                case 'H':
                    appendNumber(builder, ChronoField.HOUR_OF_DAY, len, 2, nextIsNumeric);
                    hasHour = true;
                    break;
                case 'k':
                    appendNumber(builder, ChronoField.CLOCK_HOUR_OF_DAY, len, 2, nextIsNumeric);
                    hasHour = true;
                    break;
                case 'm':
                    appendNumber(builder, ChronoField.MINUTE_OF_HOUR, len, 2, nextIsNumeric);
                    hasMinute = true;
                    break;
                case 's':
                    appendNumber(builder, ChronoField.SECOND_OF_MINUTE, len, 2, nextIsNumeric);
                    hasSecond = true;
                    break;
                case 'S':
                    builder.appendFraction(ChronoField.NANO_OF_SECOND, nextIsNumeric ? len : 1, Math.min(len, 9), false);
                    hasFraction = true;
                    break;
                case 'z':
                    builder.appendZoneText(len >= 4 ? TextStyle.FULL : TextStyle.SHORT);
                    break;
                case 'Z':
                    if (len == 1) {
                        builder.appendOffset("+HHMM", "Z");
                    } else if (len == 2) {
                        builder.appendOffset("+HH:MM", "Z");
                    } else {
                        builder.appendZoneId();
                    }
                    break;
                default:
                    throw new IllegalArgumentException("Illegal pattern component: " + token);
            }
        }

        // Valeurs par défaut de Joda-Time pour les champs absents du motif.
        if (weekBased) {
            if (hasWeekYear && !hasWeek) {
                builder.parseDefaulting(IsoFields.WEEK_OF_WEEK_BASED_YEAR, 1);
            }
            if (!hasDayOfWeek) {
                builder.parseDefaulting(ChronoField.DAY_OF_WEEK, 1);
            }
        } else if (!hasDayOfYear) {
            if (!hasYear && !hasYearOfEra) {
                builder.parseDefaulting(ChronoField.YEAR, 1970);
            }
            if (!hasMonth) {
                builder.parseDefaulting(ChronoField.MONTH_OF_YEAR, 1);
            }
            if (!hasDay) {
                builder.parseDefaulting(ChronoField.DAY_OF_MONTH, 1);
            }
        } else if (!hasYear && !hasYearOfEra) {
            builder.parseDefaulting(ChronoField.YEAR, 1970);
        }
        if (hasYearOfEra && !hasEra) {
            builder.parseDefaulting(ChronoField.ERA, 1);
        }
        if (hasHalfDayHour && !hasHalfDay) {
            builder.parseDefaulting(ChronoField.AMPM_OF_DAY, 0);
        }
        if (!hasHour && !hasHalfDayHour) {
            builder.parseDefaulting(ChronoField.HOUR_OF_DAY, 0);
        }
        if (!hasMinute) {
            builder.parseDefaulting(ChronoField.MINUTE_OF_HOUR, 0);
        }
        if (!hasSecond) {
            builder.parseDefaulting(ChronoField.SECOND_OF_MINUTE, 0);
        }
        if (!hasFraction) {
            builder.parseDefaulting(ChronoField.NANO_OF_SECOND, 0);
        }
        return builder.toFormatter(Locale.getDefault()).withResolverStyle(ResolverStyle.STRICT).withZone(ZoneOffset.UTC);
    }

    private static void appendYear(DateTimeFormatterBuilder builder, TemporalField field, int len, boolean nextIsNumeric) {
        if (len == 2) {
            // Joda-Time : année à deux chiffres lue dans une fenêtre de cent ans, de l'année courante
            // moins 80 à l'année courante plus 19 (pivot à l'année courante moins 30).
            builder.appendValueReduced(field, 2, 2, LocalDate.now().minusYears(80));
        } else if (nextIsNumeric) {
            builder.appendValue(field, len);
        } else {
            builder.appendValue(field, 1, 9, SignStyle.NORMAL);
        }
    }

    private static void appendNumber(DateTimeFormatterBuilder builder, TemporalField field, int len, int max, boolean nextIsNumeric) {
        if (nextIsNumeric) {
            builder.appendValue(field, len);
        } else {
            builder.appendValue(field, 1, Math.max(len, max), SignStyle.NOT_NEGATIVE);
        }
    }

    private static boolean isAsciiLetter(char c) {
        return (c >= 'A' && c <= 'Z') || (c >= 'a' && c <= 'z');
    }

    private static boolean isNumeric(String token) {
        char c = token.charAt(0);
        if ("YyxwDdKhHkmseS".indexOf(c) >= 0) {
            return true;
        }
        return c == 'M' && token.length() < 3;
    }

    /** Découpe le motif en lettres répétées, littéraux entre apostrophes (préfixés par ') et autres caractères. */
    private static List<String> tokenize(String pattern) {
        List<String> tokens = new ArrayList<>();
        int i = 0;
        while (i < pattern.length()) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                StringBuilder literal = new StringBuilder("'");
                i++;
                if (i < pattern.length() && pattern.charAt(i) == '\'') {
                    tokens.add("''");
                    i++;
                    continue;
                }
                while (i < pattern.length()) {
                    char d = pattern.charAt(i);
                    if (d == '\'') {
                        if (i + 1 < pattern.length() && pattern.charAt(i + 1) == '\'') {
                            literal.append('\'');
                            i += 2;
                            continue;
                        }
                        i++;
                        break;
                    }
                    literal.append(d);
                    i++;
                }
                tokens.add(literal.toString());
            } else if (isAsciiLetter(c)) {
                int j = i;
                while (j < pattern.length() && pattern.charAt(j) == c) {
                    j++;
                }
                tokens.add(pattern.substring(i, j));
                i = j;
            } else {
                tokens.add(String.valueOf(c));
                i++;
            }
        }
        return tokens;
    }
}
