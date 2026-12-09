package com.jwebmp.plugins.glyphicons;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgScript;
import com.jwebmp.core.base.angular.client.annotations.angularconfig.NgStyleSheet;
import com.jwebmp.core.base.angular.client.annotations.typescript.TsDependency;
import com.jwebmp.core.services.IPageConfigurator;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.UncheckedIOException;

import static org.junit.jupiter.api.Assertions.*;

class GlyphiconsPageConfiguratorTest {

    @Test
    void declaresTheGlyphiconsOnlyBootstrapNpmPackage() {
        TsDependency dependency = GlyphiconsPageConfigurator.class.getAnnotation(TsDependency.class);
        assertNotNull(dependency);
        assertEquals("glyphicons-only-bootstrap", dependency.value());
        assertEquals("^1.0.1", dependency.version());
    }

    @Test
    void contributesTheStylesheetThatShipsInThePackageAndNoScripts() {
        NgStyleSheet css = GlyphiconsPageConfigurator.class.getAnnotation(NgStyleSheet.class);
        assertNotNull(css);
        assertEquals("node_modules/glyphicons-only-bootstrap/css/bootstrap.min.css", css.value());
        // the font files are resolved relative to the css, so no separate script or font reference may be needed
        assertEquals(0, GlyphiconsPageConfigurator.class.getAnnotationsByType(NgScript.class).length);
    }

    @Test
    void isDiscoveredThroughTheServiceLoader() {
        var descriptor = GlyphiconsPageConfigurator.class.getModule().getDescriptor();
        assertNotNull(descriptor, "the plugin must run as a named JPMS module");
        assertEquals("com.jwebmp.plugins.glyphicons", descriptor.name());
        boolean provided = descriptor.provides().stream()
                .filter(p -> p.service().equals(IPageConfigurator.class.getName()))
                .anyMatch(p -> p.providers().contains(GlyphiconsPageConfigurator.class.getName()));
        assertTrue(provided, "module-info must provide GlyphiconsPageConfigurator as an IPageConfigurator");
        try (var in = GlyphiconsPageConfigurator.class.getResourceAsStream(
                "/META-INF/services/" + IPageConfigurator.class.getName())) {
            assertNotNull(in);
            assertEquals(GlyphiconsPageConfigurator.class.getName(), new String(in.readAllBytes()).trim());
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    @Test
    void leavesThePageItIsGivenUntouched() {
        GlyphiconsPageConfigurator configurator = new GlyphiconsPageConfigurator();
        Page<?> page = new Page<>();
        String before = page.toString(true);

        assertSame(page, configurator.configure(page));
        assertTrue(configurator.enabled());
        assertEquals(before, page.toString(true), "the stylesheet is delivered by the Angular build, not injected into the page");
    }
}
