package com.jwebmp.plugins.glyphicons;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.base.html.DivSimple;
import com.jwebmp.testing.BrowserFixture;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Writes the pages the headless-browser specs in {@code src/test/browser} drive in Chrome (run them with
 * {@code node ../../testlib/browser/run.mjs .} after this test). The head links the stylesheet the configurator declares
 * with {@code @NgStyleSheet} and the npm dependency is the configurator's {@code @TsDependency} package.
 */
class GlyphiconsBrowserFixtureTest {

    static String page(Page<?> page) {
        StringBuilder head = new StringBuilder();
        for (NgStyleSheet sheet : GlyphiconsPageConfigurator.class.getAnnotationsByType(NgStyleSheet.class)) {
            assertTrue(sheet.value().startsWith("node_modules/"), sheet.value());
            head.append("<link rel=\"stylesheet\" href=\"/").append(sheet.value()).append("\">\n");
        }
        return page.toString(true).replace("</head>", head + "</head>");
    }

    static Map<String, String> declaredDependencies() {
        Map<String, String> deps = new TreeMap<>();
        for (TsDependency d : GlyphiconsPageConfigurator.class.getAnnotationsByType(TsDependency.class)) {
            deps.put(d.value(), d.version());
        }
        assertFalse(deps.isEmpty(), "the configurator declares no npm package");
        return deps;
    }

    private static Page<?> newPage() {
        Page<?> page = new Page<>();
        page.getOptions().setDynamicRender(false);
        return page;
    }

    @Test
    @DisplayName("Every Glyphicons constant on one page")
    void everyConstant() {
        Page<?> page = newPage();
        DivSimple<?> all = new DivSimple<>();
        all.setID("all");
        for (Glyphicons constant : Glyphicons.values()) {
            Glyphicon<?> icon = new Glyphicon<>(constant);
            icon.addAttribute("data-icon", constant.name());
            all.add(icon);
        }
        page.getBody().add(all);
        BrowserFixture.write("glyphicons-all", page(page), declaredDependencies());
    }

    @Test
    @DisplayName("Variants: size, colour, accessibility attributes, missing icon and re-selection")
    void variants() {
        Page<?> page = newPage();
        DivSimple<?> div = new DivSimple<>();
        div.setID("variants");

        Glyphicon<?> plain = new Glyphicon<>(Glyphicons.star);
        plain.addAttribute("data-case", "plain");
        Glyphicon<?> big = new Glyphicon<>(Glyphicons.star);
        big.addAttribute("data-case", "big");
        big.addStyle("font-size", "64px");
        Glyphicon<?> red = new Glyphicon<>(Glyphicons.heart);
        red.addAttribute("data-case", "red");
        red.addStyle("color", "rgb(255, 0, 0)");
        Glyphicon<?> decorative = new Glyphicon<>(Glyphicons.search);
        decorative.addAttribute("data-case", "decorative");
        decorative.addAttribute("aria-hidden", "true");
        Glyphicon<?> labelled = new Glyphicon<>(Glyphicons.search);
        labelled.addAttribute("data-case", "labelled");
        labelled.addAttribute("role", "img");
        labelled.addAttribute("aria-label", "Search");
        Glyphicon<?> unlabelled = new Glyphicon<>(Glyphicons.search);
        unlabelled.addAttribute("data-case", "unlabelled");
        Glyphicon<?> none = new Glyphicon<>(null);
        none.addAttribute("data-case", "none");
        Glyphicon<?> swapped = new Glyphicon<>(Glyphicons.star);
        swapped.addAttribute("data-case", "swapped");
        swapped.setIcon(Glyphicons.heart);

        for (Glyphicon<?> i : List.of(plain, big, red, decorative, labelled, unlabelled, none, swapped)) {
            div.add(i);
        }
        page.getBody().add(div);
        BrowserFixture.write("glyphicons-variants", page(page), declaredDependencies());
    }
}
