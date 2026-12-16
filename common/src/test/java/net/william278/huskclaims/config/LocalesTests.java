/*
 * This file is part of HuskClaims, licensed under the Apache License 2.0.
 *
 *  Copyright (c) William278 <will27528@gmail.com>
 *  Copyright (c) contributors
 *
 *  Licensed under the Apache License, Version 2.0 (the "License");
 *  you may not use this file except in compliance with the License.
 *  You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 *  Unless required by applicable law or agreed to in writing, software
 *  distributed under the License is distributed on an "AS IS" BASIS,
 *  WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 *  See the License for the specific language governing permissions and
 *  limitations under the License.
 */

package net.william278.huskclaims.config;

import de.exlll.configlib.YamlConfigurations;
import de.themoep.minedown.adventure.MineDown;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.jetbrains.annotations.NotNull;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;

@DisplayName("Locales Tests")
public class LocalesTests {

    private Locales englishLocales;

    @BeforeEach
    @DisplayName("Test Loading English Locales")
    @Test
    public void testLoadEnglishLocales() {
        try (InputStream locales = LocalesTests.class.getClassLoader().getResourceAsStream("locales/en-gb.yml")) {
            assertNotNull(locales, "en-gb.yml is missing from the locales folder");
            englishLocales = YamlConfigurations.read(locales, Locales.class);
        } catch (Throwable e) {
            fail("Failed to load en-gb.yml", e);
        }
    }

    @ParameterizedTest(name = "{1} Locales")
    @DisplayName("Test All Locale Keys Present")
    @MethodSource("provideLocaleFiles")
    public void testAllLocaleKeysPresent(@NotNull File file, @SuppressWarnings("unused") @NotNull String keyName) {
        final Set<String> fileKeys = YamlConfigurations.load(file.toPath(), Locales.class).locales.keySet();
        englishLocales.locales.keySet().forEach(key -> assertTrue(
                fileKeys.contains(key), "Locale key " + key + " is missing from " + file.getName()
        ));
    }

    @Test
    @DisplayName("Test Merging Bundle Locales With Server Overrides")
    public void testMergeLocalesWithOverrides() {
        try (InputStream bundle = LocalesTests.class.getClassLoader().getResourceAsStream("locales/pt-br.yml")) {
            assertNotNull(bundle, "pt-br.yml is missing from the locales folder");
            final Locales defaults = YamlConfigurations.read(bundle, Locales.class);

            final Locales overrides = YamlConfigurations.read(
                    new ByteArrayInputStream("""
                            locales:
                              error_no_permission: custom permission message
                            """.getBytes(StandardCharsets.UTF_8)),
                    Locales.class
            );

            final Locales merged = Locales.merge(defaults, overrides);

            assertEquals("custom permission message", merged.getRawLocale("error_no_permission").orElseThrow());
            assertTrue(merged.getRawLocale("transfer_all_claims").isPresent(),
                    "Missing bundle keys should be inherited from defaults");
            assertTrue(merged.getRawLocale("transfer_all_claims_confirm").isPresent(),
                    "Missing bundle keys should be inherited from defaults");
        } catch (Throwable e) {
            fail("Failed to test locale merge", e);
        }
    }

    @Test
    @DisplayName("Test MineDown click events with Adventure 5")
    public void testMineDownClickEventWithAdventure5() {
        assertTrue(ClickEvent.Action.NAMES.keys().contains("run_command"));
        assertNotNull(ClickEvent.Action.NAMES.value("run_command"));
        assertNotNull(Component.text("Run").clickEvent(ClickEvent.runCommand("/huskclaims")).clickEvent());
        assertHasClickAction(
                new MineDown("[Run](run_command=/huskclaims)").toComponent(),
                "run_command"
        );
        // /terreno help uses command_list_row + pagination buttons with suggest/run click events
        assertHasClickAction(
                new MineDown("[/terreno listar](#00fb9a italic show_text=&7Listar terrenos suggest_command=/terreno listar)").toComponent(),
                "suggest_command"
        );
        assertHasClickAction(
                new MineDown("[▶](white show_text=&7Proxima pagina run_command=/terreno help 2)").toComponent(),
                "run_command"
        );
    }

    private static void assertHasClickAction(@NotNull Component component, @NotNull String actionName) {
        assertTrue(hasClickAction(component, actionName),
                "Expected click action " + actionName + " in " + component);
    }

    private static boolean hasClickAction(@NotNull Component component, @NotNull String actionName) {
        if (component.clickEvent() != null
                && actionName.equals(component.clickEvent().action().toString().toLowerCase())
                && component.clickEvent().payload() != null) {
            return true;
        }
        return component.children().stream().anyMatch(child -> hasClickAction(child, actionName));
    }

    @NotNull
    private static Stream<Arguments> provideLocaleFiles() {
        final URL url = LocalesTests.class.getClassLoader().getResource("locales");
        assertNotNull(url, "locales folder is missing");

        return Stream.of(Objects.requireNonNull(new File(url.getPath()).listFiles(
                file -> file.getName().endsWith("yml") && !file.getName().equals("en-gb.yml")
        ))).map(file -> Arguments.of(file, file.getName().replace(".yml", "")));
    }

}
