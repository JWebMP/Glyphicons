import test from 'node:test';
import assert from 'node:assert/strict';

const { openFixture, assertCleanLoad, closeBrowser } = await import(process.env.JWEBMP_BROWSER_HARNESS);
const dir = process.env.PLUGIN_DIR;
const FONT = 'Glyphicons Halflings';

test.after(closeBrowser);

/**
 * Runs in the page: draws each icon's ::before character on a canvas with the icon font and with a plain fallback. A glyph
 * the icon font lacks draws what the fallback draws; a real glyph draws something else, and something visible.
 */
const GLYPH_PROBE = () => {
  const SIZE = 48;
  const paint = (ch, family) => {
    const c = document.createElement('canvas'); c.width = SIZE * 2; c.height = SIZE * 2;
    const x = c.getContext('2d', { willReadFrequently: true });
    x.font = `${SIZE}px ${family}`; x.textBaseline = 'alphabetic'; x.fillStyle = '#000'; x.fillText(ch, 4, SIZE * 1.2);
    const d = x.getImageData(0, 0, c.width, c.height).data;
    let ink = 0, h = 7; for (let i = 3; i < d.length; i += 4) { if (d[i] > 8) ink++; h = (h * 31 + d[i]) >>> 0; }
    return { ink, key: String(h) };
  };
  return (els) => els.map((el) => {
    const cs = getComputedStyle(el), before = getComputedStyle(el, '::before');
    const raw = before.content;
    const ch = raw && raw !== 'none' && raw !== 'normal' ? raw.replace(/^["']|["']$/g, '') : '';
    const family = cs.fontFamily;
    const rect = el.getBoundingClientRect();
    const real = ch ? paint(ch, family) : { ink: 0, key: '' };
    const fallback = ch ? paint(ch, 'serif') : { ink: 0, key: '' };
    return { name: el.getAttribute('data-icon'), cls: el.className, ch, len: [...ch].length, code: ch ? ch.codePointAt(0).toString(16) : '', family, width: rect.width, height: rect.height,
      ink: real.ink, differsFromFallback: real.key !== fallback.key };
  });
};

test('every Glyphicons constant renders a glyph from the loaded Glyphicons Halflings font', async () => {
  const f = await openFixture(dir, 'glyphicons-all', { jwScript: false });
  try {
    assertCleanLoad(f);
    await f.page.evaluate((fam) => document.fonts.load(`48px "${fam}"`), FONT);
    const fontLoaded = await f.page.evaluate((fam) => document.fonts.check(`48px "${fam}"`) && [...document.fonts].some((x) => x.family.replace(/["']/g, '') === fam && x.status === 'loaded'), FONT);
    assert.ok(fontLoaded, 'the Glyphicons Halflings font face did not load');
    assert.ok(f.site.requests.some((r) => /glyphicons-halflings-regular\.(woff2|woff|ttf|eot|svg)$/.test(r.path) && r.status === 200), 'no font file was served: ' + JSON.stringify(f.site.requests.map((r) => r.path)));
    const results = await f.page.evaluate(`(${GLYPH_PROBE.toString()})()(Array.from(document.querySelectorAll('#all > span')))`);
    assert.ok(results.length >= 250, 'expected every constant on the page, got ' + results.length);
    const bad = results.filter((r) => r.len !== 1 || r.width <= 0 || r.ink === 0 || !r.differsFromFallback || !/Glyphicons Halflings/i.test(r.family))
      .map((r) => `${r.name} (${r.cls}) content=${r.code} width=${r.width} ink=${r.ink} differs=${r.differsFromFallback} family=${r.family}`);
    assert.deepEqual(bad.slice(0, 40), [], `${bad.length} of ${results.length} icons have no visible glyph:\n` + bad.slice(0, 40).join('\n'));
    const distinct = new Set(results.map((r) => r.code)).size;
    assert.ok(distinct >= 240, 'suspiciously few distinct glyphs: ' + distinct);
  } finally { await f.close(); }
});

test('size, colour, accessibility attributes, missing icon and re-selection render as the plugin emitted them', async () => {
  const f = await openFixture(dir, 'glyphicons-variants', { jwScript: false });
  try {
    assertCleanLoad(f);
    await f.page.evaluate((fam) => document.fonts.load(`48px "${fam}"`), FONT);
    const by = (name) => f.page.locator(`[data-case="${name}"]`);
    const small = await by('plain').evaluate((e) => e.getBoundingClientRect().width);
    const big = await by('big').evaluate((e) => e.getBoundingClientRect().width);
    assert.ok(small > 0 && big > small * 2, `64px icon (${big}) must be much wider than the default (${small})`);
    assert.equal(await by('red').evaluate((e) => getComputedStyle(e).color), 'rgb(255, 0, 0)');
    // a glyphicon is a CSS glyph with no text: without role/label it is not exposed at all; role=img + aria-label names it
    assert.equal(await by('decorative').getAttribute('aria-hidden'), 'true');
    const labelled = f.page.getByRole('img', { name: 'Search' });
    assert.equal(await labelled.count(), 1);
    const tree = await f.page.locator('body').ariaSnapshot();
    assert.equal((tree.match(/Search/g) ?? []).length, 1, 'only the labelled icon may be named:\n' + tree);
    // no icon: a bare span draws nothing and takes no space (the plugin must not emit a broken glyph class)
    const none = await by('none').evaluate((e) => ({ cls: e.className, w: e.getBoundingClientRect().width, content: getComputedStyle(e, '::before').content }));
    assert.equal(none.cls, '');
    assert.equal(none.w, 0);
    assert.ok(['none', 'normal'].includes(none.content), none.content);
    assert.equal(await by('swapped').evaluate((e) => e.className), 'glyphicon glyphicon-heart');
  } finally { await f.close(); }
});

test('without the font file the glyphs cannot be drawn and the break is detectable (regression guard)', async () => {
  const f = await openFixture(dir, 'glyphicons-all', {
    jwScript: false,
    extraRoutes: Object.fromEntries(['woff2', 'woff', 'ttf', 'eot', 'svg'].map((ext) => [`/node_modules/glyphicons-only-bootstrap/fonts/glyphicons-halflings-regular.${ext}`, (req, res) => { res.writeHead(404); res.end('gone'); return true; }])),
  });
  try {
    assert.ok(f.failedRequests.some((x) => /glyphicons-halflings-regular/.test(x)), 'the missing font must be reported: ' + JSON.stringify(f.failedRequests));
    const results = await f.page.evaluate(`(${GLYPH_PROBE.toString()})()(Array.from(document.querySelectorAll('#all > span')).slice(0, 40))`);
    const drawn = results.filter((r) => r.differsFromFallback && r.ink > 0);
    assert.equal(drawn.length, 0, drawn.length + ' icons still differ from the fallback without the font');
  } finally { await f.close(); }
});
