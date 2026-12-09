package com.jwebmp.plugins.glyphicons;

import com.jwebmp.core.Page;
import com.jwebmp.core.base.html.DivSimple;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class GlyphiconTest {

    private static String html(Glyphicon<?> icon) {
        Page<?> page = new Page<>();
        page.getOptions().setDynamicRender(false);
        page.getBody().add(new DivSimple<>().add(icon));
        return page.toString(true);
    }

    @Test
    void everyIconMapsToTheBootstrap3ClassPair() {
        Set<String> seen = new HashSet<>();
        for (Glyphicons icon : Glyphicons.values()) {
            String css = icon.toString();
            // exactly "glyphicon glyphicon-<name>", no stray whitespace and no underscores left over from the enum name
            assertTrue(css.matches("glyphicon glyphicon-[a-z0-9]+(-[a-z0-9]+)*"), "bad class for " + icon.name() + ": '" + css + "'");
            assertTrue(seen.add(css), "duplicate class " + css);
        }
        assertTrue(seen.size() > 250, "the catalogue should contain the 250+ Bootstrap 3 glyphicons, found " + seen.size());
    }

    @Test
    void underscoresBecomeDashes() {
        assertEquals("glyphicon glyphicon-star-empty", Glyphicons.star_empty.toString());
        assertEquals("glyphicon glyphicon-zoom-in", Glyphicons.zoom_in.toString());
        assertEquals("glyphicon glyphicon-star", Glyphicons.star.toString());
    }

    @Test
    void rendersASpanCarryingTheIconClasses() {
        String html = html(new Glyphicon<>(Glyphicons.heart));

        assertTrue(html.contains("<span class=\"glyphicon glyphicon-heart\""), html);
    }

    @Test
    void setIconReplacesWhatIsRenderedAndChains() {
        Glyphicon<?> icon = new Glyphicon<>(Glyphicons.heart);
        assertSame(icon, icon.setIcon(Glyphicons.trash));

        String html = html(icon);

        assertEquals(Glyphicons.trash, icon.getIcon());
        assertEquals("glyphicon glyphicon-trash", icon.getClassName());
        assertTrue(html.contains("glyphicon glyphicon-trash"), html);
        assertFalse(html.contains("glyphicon-heart"), html);
    }

    @Test
    void anIconWithoutASelectionRendersWithoutGlyphiconClasses() {
        Glyphicon<?> icon = new Glyphicon<>(null);

        String html = html(icon);

        assertNull(icon.getClassName());
        assertTrue(html.contains("<span"), html);
        assertFalse(html.contains("glyphicon"), html);
    }
}
