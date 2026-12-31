# Fuzzy Physics Engine

[English](README.md) · **Azərbaycanca**

![Java 21](https://img.shields.io/badge/Java-21-orange)
![Paper 1.21.x](https://img.shields.io/badge/Paper-1.21.x-blue)
[![Lisenziya: MIT](https://img.shields.io/badge/Lisenziya-MIT-green)](LICENSE)

Server vaxtını oyunçuların baxdığı yerə xərcləyən Paper plugini. Hər obyekt (mob, əşya, mərmi) ən yaxın oyunçuya olan məsafəyə görə 0 ilə 1
arasında `w` diqqət balı alır və bu bal ona nə qədər fizika hesablanacağını müəyyən edir.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/scaling-az-dark.svg">
  <img alt="4000 uzaq zombi ilə tick: plugin sönülü 19,0 ms, aktiv 2,4 ms" src="docs/scaling-az-light.svg" width="100%">
</picture>

## İlham mənbəyi: Lütfi Zadə

Layihə məşhur Azərbaycan alimi **Lütfi Zadənin** (1921–2017) qeyri-səlis məntiq nəzəriyyəsindən ilhamlanıb. Klassik məntiqdə
fikir ya doğrudur, ya yanlış. Zadə 1965-ci ildə mənsubiyyətin 0 ilə 1 arasında istənilən dərəcədə ola biləcəyini təklif etdi.

Minecraft serveri də klassik məntiqlə işləyir: obyekt ya hesablanır, ya yox. Burada isə "bu obyekt indi vacibdir" fikri
qeyri-səlisdir və `w` onun doğruluq dərəcəsidir.

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/attention-az-dark.svg">
  <img alt="Məsafəyə görə w balı" src="docs/attention-az-light.svg" width="100%">
</picture>

## Necə işləyir

| Zona | Məsafə | `w` | Nə baş verir |
|---|---|---|---|
| **Kəskin** (Sharp) | 0–32 blok | 1,0 | Hər tick tam fizika |
| **Qeyri-səlis** (Fuzzy) | 32–80 blok | 0,9 → 0,2 | Mərmilərin yolu proqnozlaşdırılır |
| **Yatmış** (Dormant) | 80+ blok | 0,0 | Hesablama dayanır |

Mötərizədəki adlar oyundakı `/fuzzy stats` komandasında görünür.

```mermaid
flowchart TB
  E["Obyekt"] --> D["Ən yaxın oyunçuya<br/>məsafə"] --> W{"w"}
  W -->|"w = 1,0"| S["<b>Kəskin</b><br/>tam fizika,<br/>hər tick"]
  W -->|"0,2 – 0,9"| F["<b>Qeyri-səlis</b><br/>mərminin yolu<br/>proqnozlaşdırılır"]
  W -->|"w = 0,0"| Z["<b>Yatmış</b><br/>hesablama<br/>dayanır"]
  F --> C["yol üzrə bir<br/>toqquşma yoxlaması"] --> S
  Z -->|"oyunçu yaxınlaşır"| S
```

| Modul | Vəzifəsi |
|---|---|
| `attention/` | Məsafəni `w` balına çevirir |
| `inertia/` | Qeyri-səlis zonada mərmi hər `max(1, round((1 - w) * 10))` tick-dən bir tam hesablanır, arada mövqeyi proqnozlaşdırılır. Şüa yoxlaması onun divardan və ya mobdan keçib getməsinin qarşısını alır. Yatmış zonada hesablama dayanır, amma əşyaların yaşı və mobların yox olması nəzərə alınır |
| `catchup/` | Chunk bağlananda vaxt və işlək blokların mövqeyi yadda saxlanılır. Açılanda soba, bitki, yumurta və heyvan yaşı keçən vaxta görə bir düsturla hesablanır |
| `metrics/` | Tick vaxtı, atlanan tick sayı və sistemi söndürüb-yandıraraq ölçülən qənaət |

**Dublikat yoxdur:** yadda saxlanılan vaxt məhsul yaranmazdan əvvəl istifadə olunmuş sayılır, ona görə eyni müddət iki dəfə
hesablanmır.

## Ölçmə nəticələri

<picture>
  <source media="(prefers-color-scheme: dark)" srcset="docs/loads-az-dark.svg">
  <img alt="Yük növünə görə tick vaxtı" src="docs/loads-az-light.svg" width="100%">
</picture>

| Zombi sayı (100 blokda) | Sönülü, median (ms) | Aktiv, median (ms) | Azalma |
|---:|---:|---:|---:|
| 500 | 2,83 | 0,94 | 67% |
| 1000 | 5,43 | 1,40 | 74% |
| 2000 | 9,52 | 1,61 | 83% |
| 4000 | 19,01 | 2,43 | 87% |

Paper 1.21.11, düz dünya, 1 oyunçu, inkişaf kompüteri. Bunlar uzaq obyektlərdən ibarət süni yüklərdir, yəni pluginin
nəzərdə tutulduğu hal. Oyunçuya yaxın obyektlərdə qənaət yoxdur. Öz serverinizi `/fuzzy benchmark` ilə ölçün.

**Dəqiqlik:** müqayisəli testdə proqnozlaşdırılan oxlar adi oxlardan ən çox 0,15 blok fərqlə yerə düşdü.

## Quraşdırma

```bash
git clone https://github.com/saidmammadovdev/fuzzy-physics-engine.git
cd fuzzy-physics-engine
./gradlew build
```

`build/libs/FuzzyPhysicsEngine-1.0.0.jar` faylını serverin `plugins/` qovluğuna köçürün. Java 21 lazımdır.

| Komanda | İcazə | |
|---|---|---|
| `/fuzzy stats` | `fuzzy.stats` | Zonalardakı obyekt sayı, tick vaxtı, son hesablama |
| `/fuzzy benchmark [saniyə]` | `fuzzy.admin` | Sistem aktiv və sönülü olanda tick vaxtını müqayisə edir |
| `/fuzzy stress <arrows\|items\|mobs\|clear> [say] [məsafə]` | `fuzzy.admin` | Test yükü yaradır |
| `/fuzzy reload` | `fuzzy.admin` | Konfiqurasiyanı yeniləyir |

Məsafələr, maksimum oflayn müddət və modulların açarları [`config.yml`](src/main/resources/config.yml) faylındadır.

## Bilməli olduğunuz məhdudiyyətlər

- Paper 1.21.11-də yoxlanılıb. Digər 1.21.x versiyaları işləməlidir, amma sınanmayıb. Folia dəstəklənmir.
- Bütün oyunçulardan 80 blokdan uzaqda olan mob farmları dayanır, chunk açıq olsa belə. İşləməsini istəyirsinizsə,
  `modules.dormancy: false` yazın.
- Yatmış zonada toyuqların yumurta sayğacı da dayanır. Sonradan hesablama yalnız chunk-ın bağlı olduğu vaxtı əhatə edir.
- Qeyri-səlis zonada yalnız mərmilər atlanır. Mob və əşyalar orada adi qaydada işləyir, əks halda yavaş hərəkət edərdilər.
- Ender mirvarisi, od kürəsi, fişəng və Sədaqət (Loyalty) ovsunlu üçdişli nizə proqnozlaşdırılmır.
- Paper API ayrıca obyektin tick-ini dayandırmağa imkan vermir, ona görə plugin serverin daxili siyahısından istifadə edir.
  Versiyada bu siyahı yoxdursa, zonalar sönür, oflayn hesablama isə işləməyə davam edir.
- Sobanın məhsulu yalnız eyni chunk-dakı qıfa (hopper) və sandığa yazılır ki, server çökəndə dublikat yaranmasın.
- Oflayn hesablama `FurnaceSmeltEvent` kimi hadisələri çağırmır.

## Stress-test ssenarisi

`./gradlew runServer` test serveri açır (`run/eula.txt` faylında EULA-nı özünüz qəbul etməlisiniz). Operator olun və açıq
sahədə durun. `simulation-distance` ən azı 8 olmalıdır.

**1. Yatmış zona**
```
/time set midnight
/fuzzy stress mobs 2000 100
/fuzzy stats          → demək olar hamısı Dormant
/fuzzy benchmark 10   → aktiv və sönülü tick vaxtının müqayisəsi
/fuzzy stress clear
```

**2. Qeyri-səlis zona**
```
/fuzzy stress arrows 1000 60
/fuzzy stats          → dərhal yazın: "proqnoz" sıfırdan böyükdür
```

Oxlar bir neçə saniyəyə yerə düşdüyü üçün `/fuzzy benchmark` burada etibarlı nəticə vermir. O, sabit yük (mob, əşya) üçündür.

**3. Oyanma:** 100 blok uzaqda mob yaradın və `/tp` ilə yanına gedin. Moblar dərhal hərəkət etməlidir.

**4. Oflayn hesablama və dublikat**
1. Sobaya 64 xam dəmir və 2 kömür qoyun.
2. 1000 blok uzağa gedin, 3 dəqiqə gözləyin və qayıdın: təxminən 18 külçə olmalıdır (3600 tick / 200).
3. `/fuzzy stats` son hesablamanı göstərir.
4. Dərhal yenidən gedib-qayıdın: əlavə məhsul yalnız həmin qısa vaxta uyğun olmalıdır.
5. Serveri `stop` ilə dayandırıb açın: bağlı qaldığı vaxt da hesablanır.

## Töhfə

Təklif və dəyişikliklərə açığıq. Pull request göndərməzdən əvvəl `./gradlew build` işə salın, o, testləri də yoxlayır.
Diaqramları [`docs/generate_charts.py`](docs/generate_charts.py) yaradır.

## Lisenziya

[MIT](LICENSE)

## İstinad

L. A. Zadeh, "Fuzzy sets", *Information and Control*, 8(3), 338–353, 1965.
