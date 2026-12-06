# Bola DS v0.1 (sementara)

Sumber acuan desain app Jadwal Bola. Semua nilai masih provisional sampai arah desain dipilih.
Tier: **Primitive -> Semantic -> Component**. Komponen tidak boleh memakai primitive langsung.

## Primitive
| Token | Nilai |
|---|---|
| ink.900 | #0B1410 |
| ink.800 | #13211A |
| ink.700 | #17261D |
| ink.300 | #9DB4A3 |
| ink.50 | #EAF2EC |
| lime.400 | #C6F432 |
| pitch.500 | #1B8A3B |
| red.400 | #FF6B6B |
| gold.500 | #FFB300 |

## Semantic (gelap / terang)
| Token | Gelap | Terang |
|---|---|---|
| color.bg.page | #0B1410 | #F1F6F2 |
| color.bg.surface | #13211A | #FFFFFF |
| color.bg.raised | #17261D | #E3EAE4 |
| color.text.primary | #EAF2EC | #0B1410 |
| color.text.secondary | #9DB4A3 | #4B5B4F |
| color.accent.brand | #C6F432 | #1B8A3B |
| color.accent.on | #0B1410 | #FFFFFF |
| color.status.live | #FF6B6B | #C62828 |
| color.status.favorite | #FFB300 | #B77900 |
| color.border.subtle | #223329 | #D5DED7 |

## Tipografi
- Display: Space Grotesk 700. Body: Inter 400/600.
- type.countdown.xl 56-72 | type.title.l 24 | type.title.m 17 | type.body 15 | type.label 12 | type.caption 11

## Jarak dan radius
- space: 4, 8, 12, 16, 20, 24
- radius.sm 12 | radius.md 18 | radius.card 22 | radius.lg 28 | radius.pill 999
- Target sentuh minimum 44px.

## Komponen
| Komponen | Varian | Props utama |
|---|---|---|
| CountdownHero | upcoming, live | kickoff, league, home, away, progress |
| MatchRow | scheduled, live, finished | match, favorite, reminded, onBell, onStar |
| DatePill | default, selected | date, selected, onSelect |
| ReminderButton | off, on | reminded, onToggle |
| LeagueCard | league, favorites | header, matches |

## Catatan
- Warna live selalu diberi teks "LIVE", tidak hanya warna.
- Mockup: artifact "Jadwal Bola: 3 opsi desain (countdown)" di claude.ai.
