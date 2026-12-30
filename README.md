# Mahjong

Mahjong-pasianssi Androidille, kirjoitettu Javalla. Ei ulkoisia kirjastoja. Android 8.0 tai uudempi.

- `app/` on sovellus. Pelin säännöt ovat luokissa `Game`, `Layout` ja `Tiles`, vaikeustasot luokassa `Level`, laattojen piirto luokassa `TileArt` ja väriteemat luokassa `Theme`.
- `esikatselu/` kääntää samat Java-lähteet selaimessa toimivaksi puhelinnäkymäksi.

## Komennot

    gradlew assembleDebug             APK: app/build/outputs/apk/debug/app-debug.apk
    gradlew testDebugUnitTest         testit ja kuvat kansioon app/build/screens
    gradlew :esikatselu:esikatselu    esikatselu: esikatselu/build/Mahjong-esikatselu.html

## Uuden version julkaisu

1. Kasvata `versionCode` ja `versionName` tiedostossa `app/build.gradle`.
2. Kopioi allekirjoitusavain tiedostoksi `app/debug.keystore`, aja `gradlew assembleDebug` ja kopioi APK tiedostoksi `julkaisu/Mahjong.apk`. Avainta ei saa lisätä projektiin.
3. Vie muutokset päähaaraan. `.github/workflows/julkaisu.yml` ajaa testit, tarkistaa APK:n version ja allekirjoituksen ja tekee julkaisun, jonka tagi on versio, esim. `v1.1`.

Sovellus hakee uusimman julkaisun projektista, joka on tiedostossa `app/src/main/res/values/update.xml`.
Projektin pitää olla julkinen.
