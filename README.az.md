# Fuzzy Physics Engine

[English](README.md) · **Azərbaycanca**

[![Build](https://github.com/saidmammadovdev/fuzzy-physics-engine/actions/workflows/build.yml/badge.svg)](https://github.com/saidmammadovdev/fuzzy-physics-engine/actions/workflows/build.yml)
![Java 21](https://img.shields.io/badge/Java-21-orange)
![Paper 1.21.x](https://img.shields.io/badge/Paper-1.21.x-blue)
[![License: MIT](https://img.shields.io/badge/License-MIT-green)](LICENSE)

Server vaxtını oyunçuların baxdığı yerə xərcləyən Paper plugini. Hər entity ən yaxın oyunçuya olan məsafəyə görə 0 ilə 1
arasında `w` diqqət balı alır və bu bal ona nə qədər fizika hesablanacağını müəyyən edir.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/scaling-dark.svg">
  <img alt="4000 uzaq zombi ilə tick: plugin sönülü 19.0 ms, aktiv 2.4 ms" src="docs/scaling-light.svg" width="100%">
</picture>

## İlham mənbəyi: Lütfi Zadə

Layihə məşhur Azərbaycan alimi **Lütfi Zadənin** (1921–2017) qeyri-səlis məntiq nəzəriyyəsindən ilhamlanıb. Klassik məntiqdə
fikir ya doğrudur, ya yanlış. Zadə 1965-ci ildə mənsubiyyətin 0 ilə 1 arasında istənilən dərəcədə ola biləcəyini təklif etdi.

Minecraft serveri də klassik məntiqlə işləyir: entity ya hesablanır, ya yox. Burada isə "bu entity indi vacibdir" fikri
qeyri-səlisdir və `w` onun doğruluq dərəcəsidir.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/attention-dark.svg">
  <img alt="Məsafəyə görə w balı" src="docs/attention-light.svg" width="100%">
</picture>

## Necə işləyir

| Modul | Davranış |
|---|---|
| `attention/` | Ən yaxın oyunçuya məsafədən `w` balı: ≤32 → 1.0, 32–80 → 0.9…0.2 (smoothstep), ≥80 → 0.0 |
| `inertia/` | Fuzzy: mərmi `skipTicks`-dən bir tam hesablanır, qalanı proqnozdur. Dormant: tick tam dayanır |
| `catchup/` | Chunk bağlananda vaxt və mövqelər PDC-yə yazılır, açılanda məhsul düsturla hesablanır |
| `metrics/` | MSPT, atlanan tick sayı, A/B ölçülmüş qənaət, catch-up nəticələri |

```mermaid
flowchart LR
  E["Entity"] --> D["Ən yaxın oyunçuya<br/>məsafə"] --> W{"w"}
  W -->|"w = 1.0"| S["<b>Sharp</b><br/>tam vanilla fizikası,<br/>hər tick"]
  W -->|"0.2 – 0.9"| F["<b>Fuzzy</b><br/>mərminin yolu<br/>proqnozlaşdırılır"]
  W -->|"w = 0.0"| Z["<b>Dormant</b><br/>tick siyahısından<br/>çıxarılır"]
  F --> C["yol üzrə bir<br/>toqquşma yoxlaması"] --> S
  Z -->|"oyunçu yaxınlaşır"| S
```

## Benchmark

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/loads-dark.svg">
  <img alt="Yük növünə görə tick vaxtı" src="docs/loads-light.svg" width="100%">
</picture>

| Zombi sayı (100 blokda) | Sönülü, median ms | Aktiv, median ms | Azalma |
|---:|---:|---:|---:|
| 500 | 2.83 | 0.94 | 67% |
| 1000 | 5.43 | 1.40 | 74% |
| 2000 | 9.52 | 1.61 | 83% |
| 4000 | 19.01 | 2.43 | 87% |

Paper 1.21.11, düz dünya, 1 oyunçu, inkişaf kompüteri. Bunlar uzaq entity-lərdən ibarət sintetik yüklərdir, yəni pluginin
nəzərdə tutulduğu hal. Oyunçuya yaxın entity-lərdə qənaət yoxdur. Öz serverinizi `/fuzzy benchmark` ilə ölçün.

## Quraşdırma

`./gradlew build` → `build/libs/FuzzyPhysicsEngine-1.0.0.jar` faylını serverin `plugins/` qovluğuna köçürün. Java 21 lazımdır.

## Bilməli olduğunuz məhdudiyyətlər

- 80+ blokda mob farmları dayanır, hətta chunk yüklü olsa da. Lazım deyilsə: `modules.dormancy: false`.
- Dormant zonada (chunk yüklü ikən) toyuqların yumurta sayğacı da dayanır; catch-up yalnız chunk bağlı olan vaxtı sayır.
- Fuzzy zonada yalnız mərmilər atlanır. Mob və item-lər orada normal işləyir, əks halda yavaş hərəkət edərdilər.
- Ender pearl, fireball, firework və Loyalty trident proqnozlaşdırılmır.
- Tick-i dayandırmaq üçün Paper API-də metod yoxdur, ona görə `PaperTickGate` server daxili `entityTickList`-dən
  istifadə edir. Uyğunsuz versiyada bu modul söndürülür, catch-up işləməyə davam edir.
- Soba məhsulu yalnız öz chunk-ındakı hopper/sandığa yazılır (crash zamanı dublikat olmasın deyə).
- Catch-up `FurnaceSmeltEvent` kimi event-ləri çağırmır. Folia dəstəklənmir.
- Paper 1.21.11-də yoxlanılıb; digər 1.21.x versiyaları sınanmayıb.

## Stress-test ssenarisi

`./gradlew runServer` test serveri açır (`run/eula.txt`-də EULA-nı özünüz qəbul etməlisiniz). OP olun və açıq sahədə durun.
Simulation-distance ən azı 8 olmalıdır.

**1. Dormant**
```
/time set midnight
/fuzzy stress mobs 2000 100
/fuzzy stats          → demək olar hamısı Dormant
/fuzzy benchmark 10   → aktiv / sönülü MSPT müqayisəsi
/fuzzy stress clear
```

**2. Fuzzy (proqnoz)**
```
/fuzzy stress arrows 1000 60
/fuzzy stats          → dərhal: "proqnoz" sıfırdan böyükdür
```

Oxlar uçuşu bir neçə saniyəyə bitirdiyi üçün `/fuzzy benchmark` burada etibarlı nəticə vermir; o, sabit yük (mob, item) üçündür.

**3. Oyanma:** 100 blokda mob yaradın, `/tp` ilə yanına gedin; dərhal hərəkət etməlidirlər.

**4. Offline catch-up və dublikat**
1. Sobaya 64 xam dəmir və 2 kömür qoyun.
2. 1000 blok uzağa gedin, 3 dəqiqə gözləyin, qayıdın: təxminən 18 külçə (3 dəq = 3600 tick / 200).
3. `/fuzzy stats` son catch-up-ı göstərir.
4. Dərhal yenidən gedib-qayıdın: əlavə yalnız həmin qısa vaxta uyğun olmalıdır.
5. Serveri `stop` ilə dayandırıb açın: bağlı qalan vaxt da hesablanır.

## Lisenziya

[MIT](LICENSE)
