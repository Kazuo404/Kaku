<!-- kaku:header -->
<p align="center">
  <a href="https://kazuo404.github.io/Chatalyst-source/en/index.html"><img src=".github/assets/banner.svg" alt="Kaku — The free core every plugin of the family runs on" width="100%"></a>
</p>

<p align="center">
  <img src="https://img.shields.io/badge/Paper%20%7C%20Purpur%20%7C%20Folia-1.21.1%2B-F5F5F5?style=flat-square&labelColor=0A0A0A" alt="Paper | Purpur | Folia: 1.21.1+">
  <img src="https://img.shields.io/badge/Java-21-F5F5F5?style=flat-square&labelColor=0A0A0A" alt="Java: 21">
  <img src="https://img.shields.io/badge/Kaku-core-F5F5F5?style=flat-square&labelColor=0A0A0A" alt="Kaku: core">
  <img src="https://img.shields.io/badge/License-free%20core-F5F5F5?style=flat-square&labelColor=0A0A0A" alt="License: free core">
  <a href="https://kazuo404.github.io/Chatalyst-source/en/index.html"><img src="https://img.shields.io/badge/Docs-English%20%7C%20Espa%C3%B1ol-F5F5F5?style=flat-square&labelColor=0A0A0A" alt="Docs: English | Español"></a>
</p>
<!-- /kaku:header -->

# Kaku 核

**The free core every plugin of the family runs on.** Kaku is a Paper/Folia plugin with no
gameplay of its own: it holds what the family's plugins share (storage, the network link,
languages, menus, the commands registry and the contracts they use to talk to each other),
so each plugin can be installed on its own, and they connect when they meet.

<!-- kaku:cards -->
<p align="center">
  <img src=".github/assets/cards.svg" alt="Kaku features" width="100%">
</p>
<!-- /kaku:cards -->

| Plugin | What it is |
|---|---|
| Chatalyst | Chat: formatting, channels, private messages, rules |
| Mamori | Staff moderation: mutes, warnings, bans, the /staff panel, reports and detection |
| Ichiba | Auction house, trading, item and rank store (Tebex), gift boxes, perk rentals, money ranking |
| Matsuri | Chat quiz, giveaways, scheduled events and live minigames |
| Kanban | Tab list, nametags, titles and tags, floating signs and colored signs |
| Mado | The staff web panel |
| Hashi | The Discord bot |
| Kazari | Free particle cosmetics: auras, trails and projectile trails |

Every one of them needs Kaku, and only Kaku. Kaku on its own does nothing and stays idle: it
opens its storage only when a plugin of the family is installed.

## Download

Get **`Kaku-<version>.jar`** from the [latest release](../../releases/latest). It is free.

## Install

1. Put `Kaku-<version>.jar` in `plugins/`, next to the plugins of the family you use.
2. Restart the server (not `/reload`).
3. Run `/kaku` to see which plugins are running on it.

Needs Paper or Purpur 1.21.1 or newer (Folia supported) and Java 21. Full guide:
[kazuo404.github.io/Chatalyst-source/kaku/en/install.html](https://kazuo404.github.io/Chatalyst-source/kaku/en/install.html).

## The source

This repository publishes Kaku's source code so you can read it, audit what it does on your
server and build plugins on its public API (`dev.kaku.core`, `dev.kaku.core.spi`).
It is a read-only copy: build files and tests are left out. See [LICENSE](LICENSE).

---

## Español

**El núcleo gratuito sobre el que corre toda la familia.** Kaku es un plugin de Paper/Folia sin
funciones de juego propias: guarda lo que comparten los plugins de la familia (almacenamiento,
enlace de red, idiomas, menús, registro de comandos y los contratos con los que se hablan),
para que cada plugin se instale por separado y se conecten cuando coinciden.

Chatalyst (chat: formato, canales, mensajes privados, reglas), Mamori (moderación del staff:
silencios, avisos, baneos, el panel /staff, reportes y detección), Ichiba (casa de subastas,
intercambios, tienda de objetos y rangos con Tebex, cajas de regalo, alquiler de ventajas y
ranking de dinero), Matsuri (preguntas del chat, sorteos, eventos programados y minijuegos en
vivo), Kanban (tab, nametags, títulos y etiquetas, carteles flotantes y carteles de colores),
Mado (panel web), Hashi (bot de Discord) y Kazari (cosméticos gratuitos de partículas: auras,
estelas y estelas de proyectiles) necesitan Kaku, y solo Kaku. Kaku por sí solo no hace nada y
se queda en reposo: solo abre su almacenamiento cuando hay un plugin de la familia instalado.

**Descarga:** `Kaku-<versión>.jar` en la [última versión](../../releases/latest). Es gratis.

**Instalación:** pon el jar en `plugins/` junto a los plugins de la familia que uses, reinicia
el servidor (no `/reload`) y escribe `/kaku`. Necesita Paper o Purpur 1.21.1 o superior (Folia
compatible) y Java 21. Guía completa:
[kazuo404.github.io/Chatalyst-source/kaku/es/install.html](https://kazuo404.github.io/Chatalyst-source/kaku/es/install.html).

**El código:** este repositorio publica el código de Kaku para leerlo, revisar lo que hace en
tu servidor y crear plugins sobre su API pública. Es una copia de solo lectura, sin archivos
de compilación ni tests. Mira [LICENSE](LICENSE).

<!-- kaku:family -->
---

<p align="center">
  <img src=".github/assets/family.svg" alt="The Kaku family: Kaku, the free core; Chatalyst, Ichiba, Matsuri and Mamori (paid); Kanban, Mado, Hashi and Kazari (free)" width="100%">
</p>

<p align="center"><a href="https://kazuo404.github.io/Chatalyst-source/en/index.html">Documentation of the whole family</a> · <a href="https://discord.gg/uWTNeBmMT3">Support on Discord</a></p>
<!-- /kaku:family -->
