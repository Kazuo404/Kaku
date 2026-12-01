# Theme contract (design ↔ build)

The build (`docs/build/build.mjs`) turns `docs/content/<lang>/*.md` into ONE WEBSITE PER PLUGIN of the
Kaku family (sites listed in `docs/content/sites.json`, titles in `nav.json`). The design owns ONLY these files:

- `docs/theme/page.html`  — the HTML shell of every page (placeholders below)
- covers (inserted as `{{content}}` of page.html with `{{pageClass}}` = `is-home`), chosen per site:
  `home.<site>.<lang>.html` if it exists, else the generic `home.site.<lang>.html`;
  the family cover is `home.hub.<lang>.html`. (Transition: while `home.chatalyst.<lang>.html`
  does not exist the build uses the old `home.<lang>.html` for Chatalyst; with no `home.hub.*`
  or `home.site.*` the build writes a bare fallback.)

## Output layout

| File | What | `{{root}}` |
|---|---|---|
| `docs/<site>/<lang>/index.html` | cover of a plugin | `../../` |
| `docs/<site>/<lang>/<slug>.html` | a page (each page lives in ONE site) | `../../` |
| `docs/<lang>/index.html` | family cover (Kaku, the mother brand) | `../` |
| `docs/<lang>/<slug>.html` | redirect (meta refresh + canonical) to the page in its site; keeps published links alive | — |
| `docs/theme/brands/<id>/<ID>_{icono,horizontal,negro,blanco}.svg` | copied by the build from `brand/<id>/` (generated; never edit) | — |
| `docs/search/<lang>.json` | ONE index per language for the whole family | — |

Sites: `kaku` (hub), `chatalyst`, `ichiba`, `matsuri`, `kanban`, `mado`, `hashi`. Links between pages
(`[x](slug)`) are resolved by the build to the target's site (`channels.html` inside the site,
`../../chatalyst/en/channels.html` across sites). Sidebar and pager only cover the current site.
- `docs/theme/theme.css`  — all styles
- `docs/theme/theme.js`   — all behaviour (no framework)
- optional `docs/theme/assets/*` (svg/png/webp, favicon, social card 1200×630)

## Placeholders in page.html (the build replaces them literally)

| Placeholder | Value |
|---|---|
| `{{lang}}` | `en` or `es` (use in `<html lang>`) |
| `{{title}}` | page title (plain text, already escaped) |
| `{{description}}` | one-sentence description (escaped) |
| `{{siteName}}` | `Kanban Docs` / `Docs de Kanban` (per site) |
| `{{root}}` | relative path to the docs root: `../../` in sites, `../` in the family cover — prefix EVERY asset url with it: `{{root}}theme/theme.css` |
| `{{site}}` | site id (`kaku`, `chatalyst`…); put it on `<html data-site="{{site}}">` |
| `{{siteStyle}}` | a ready `<style>:root{--brand:#…;--brand-deep:#…}</style>` — `--brand` = accent over black, `--brand-deep` = deep tone over white |
| `{{brandIcon}}` / `{{brandLockup}}` | URLs (root already included) of `theme/brands/<id>/<ID>_icono.svg` / `_horizontal.svg`. Black ink: invert in dark with `--logo-filter` |
| `{{storeLink}}` | the whole `<a class="button button-primary store-link">` of the store, or `""` when the site has no `buyUrl` |
| `{{buyUrl}}` | the site's `buyUrl` (may be empty — prefer `{{storeLink}}`) |
| `{{familySwitcher}}` | menu of the 7 plugins (see below) |
| `{{familyHome}}` | URL of the family cover in the current language (`{{root}}<lang>/`) |
| `{{siteHome}}` | URL of the current site's cover (`{{root}}<site>/<lang>/`; on the family cover = `familyHome`) |
| `{{canonical}}` | absolute canonical URL of this page |
| `{{altLang}}` / `{{altLangUrl}}` | the other language code and the URL of this same page in it |
| `{{hreflang}}` | ready-made `<link rel="alternate" hreflang=...>` tags |
| `{{nav}}` | sidebar HTML (structure below) |
| `{{crumb}}` | group name of the page (e.g. "Chat") — empty on home |
| `{{content}}` | page body HTML (structure below) |
| `{{toc}}` | "On this page" list HTML — may be empty |
| `{{pager}}` | previous/next HTML — may be empty |
| `{{pageClass}}` | `is-home` or `is-doc` (put on `<body>`) |
| `{{i18n}}` | a `<script>` that defines `window.WIKI = {lang, root, strings:{...}}` — include it before theme.js |
| `{{year}}` | current year |

Header must contain: brand (link to `{{root}}{{lang}}/`), search button (opens a Ctrl/⌘+K
dialog), EN/ES switch (link to `{{altLangUrl}}`), light/dark toggle, links to Discord
(`https://discord.gg/`… placeholder href `#discord`) and the store. Mobile: sidebar becomes a
drawer. Footer: small, © {{year}} DevKazuo.

## HTML the build generates (style these exact classes)

Sidebar `{{nav}}`:
```html
<nav class="wiki-nav" aria-label="...">
  <div class="nav-group">
    <p class="nav-group-title">Chat</p>
    <a class="nav-link" href="../en/channels.html">Channels</a>
    <a class="nav-link is-active" aria-current="page" href="...">Formats</a>
  </div>
</nav>
```

Body `{{content}}` on doc pages:
```html
<header class="doc-header">
  <p class="crumb">Chat</p>
  <h1>Channels</h1>
  <p class="lead">description</p>
</header>
<article class="prose">
  <h2 id="setup"><a class="anchor" href="#setup">#</a>Setup</h2>
  <p>… <code>inline</code> … <a href="channels.html">link</a></p>
  <div class="callout callout-note"><p class="callout-title">Note</p><p>…</p></div>
     (also callout-tip, callout-warning, callout-danger)
  <div class="code-block"><div class="code-head"><span class="code-lang">yaml</span>
     <button class="copy-btn" type="button">Copy</button></div>
     <pre><code class="language-yaml">…escaped…</code></pre></div>
  <div class="table-wrap"><table>…</table></div>
  <ul>, <ol>, <blockquote>, <hr>, <strong>, <em>
</article>
```
Generated reference pages (commands, permissions) additionally use:
```html
<input class="ref-filter" type="search" placeholder="Filter…">
<div class="table-wrap"><table class="ref-table">…<code class="perm">node</code>… <span class="badge badge-op">op</span> <span class="badge badge-true">everyone</span> <span class="badge badge-false">nobody</span></table></div>
```
(theme.js: typing in `.ref-filter` hides `.ref-table tbody tr` rows that don't match.)

`{{toc}}`:
```html
<ul class="toc"><li class="toc-h2"><a href="#setup">Setup</a></li><li class="toc-h3">…</li></ul>
```
`{{pager}}`:
```html
<nav class="pager"><a class="pager-prev" href="…"><span>Previous</span><strong>Title</strong></a>
<a class="pager-next" href="…"><span>Next</span><strong>Title</strong></a></nav>
```

## Cover placeholders

Replaced in the `home.*` files (and `{{root}}`, `{{lang}}`, `{{site}}`, `{{siteName}}`, `{{brandIcon}}`,
`{{brandLockup}}`, `{{storeLink}}`, `{{buyUrl}}`, `{{siteStyle}}` too):

- `{{tagline}}`, `{{kanji}}` — of the site (escaped).
- Site cover: `{{pageCards}}` =
  `<div class="page-cards"><section class="card-group"><h2 class="card-group-title">Group</h2><div class="card-grid"><a class="page-card" href="slug.html"><strong class="page-card-title">Title</strong><span class="page-card-desc">description</span></a>…</div></section>…</div>`
- Family cover: `{{siteCards}}` =
  `<div class="site-cards"><a class="site-card" style="--card-brand:#accent;--card-deep:#deep" href="{{root}}<site>/<lang>/"><img class="site-card-icon" src="…icono.svg" alt=""><strong class="site-card-name">Kanban</strong><span class="site-card-kanji" lang="ja">看板</span><span class="site-card-tagline">…</span></a>…</div>`
- The family cover sidebar `{{nav}}` lists the 7 sites (`wiki-nav` with one `nav-group`).

## `{{familySwitcher}}`

```html
<details class="family-switcher">
  <summary class="family-current"><img class="family-icon" src="…icono.svg" alt=""><span class="family-name">Kanban</span><span class="family-kanji" lang="ja">看板</span><span class="sr-only"> — Kaku family</span></summary>
  <ul class="family-menu" aria-label="Kaku family">
    <li><a class="family-item is-current" aria-current="true" style="--item-brand:#accent" href="{{root}}kanban/en/"><img class="family-icon" …><span class="family-name">Kanban</span><span class="family-kanji" lang="ja">看板</span></a></li>
    … one <li> per plugin, linking to each cover in the current language …
  </ul>
</details>
```

## Search

The build writes ONE index per language for the whole family, `{{root}}search/<lang>.json`:
`[{ "url": "kanban/en/nametags.html", "site": "kanban", "siteName": "Kanban Docs", "title": "...", "group": "Chat", "description": "...", "headings": ["..."], "text": "first ~1500 chars of plain text" }]`
(`url` is relative to the docs ROOT — i.e. `{{root}}` + url, from any page; `window.WIKI.root` has the root and `window.WIKI.site` the current site). theme.js loads it lazily when the dialog opens,
ranks title > headings > description > text, keyboard navigation (↑ ↓ Enter Esc).

## Other behaviour for theme.js

Theme toggle persisted in localStorage (wrapped in try/catch; default = system preference),
copy buttons, scroll-spy on `.toc`, mobile drawer, syntax highlighting (highlight.js from
cdnjs is fine, or none). Everything must work with JavaScript disabled except search.

## Strings

`window.WIKI.strings` provides: search, searchPlaceholder, noResults, copy, copied, onThisPage,
previous, next, menu, close, themeLight, themeDark. Don't hardcode UI text in theme.js.

## Constraints

External resources only from cdnjs.cloudflare.com, cdn.jsdelivr.net and Google Fonts.
Accessible (contrast AA, focus rings, skip link, aria labels), responsive down to 360px, no
horizontal scroll, works when opened from GitHub Pages under a sub-path (hence `{{root}}`).
